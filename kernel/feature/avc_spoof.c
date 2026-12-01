#include <linux/kprobes.h>
#include <linux/mutex.h>
#include <linux/printk.h>
#include <linux/ratelimit.h>
#include <linux/rcupdate.h>
#include <linux/security.h>
#include <linux/slab.h>
#include <linux/string.h>
#include <linux/types.h>
#include <linux/version.h>

#include "arch.h"
#include "feature/avc_spoof.h"
#include "klog.h" // IWYU pragma: keep
#include "policy/feature.h"
#include "selinux/selinux.h"

#define AVC_SPOOF_SU_CONTEXT "u:r:su:s0"
#define AVC_SPOOF_TARGET_CONTEXT "u:r:priv_app:s0:c512,c768"
#define AVC_SPOOF_TARGET_FALLBACK_CONTEXT "u:r:priv_app:s0"

static DEFINE_MUTEX(avc_spoof_mutex);
static bool ksu_avc_spoof_enabled __read_mostly = true;
static bool ksu_avc_spoof_running __read_mostly = false;

#ifdef CONFIG_KPROBES
static u32 avc_ksu_sid __read_mostly = 0;
static u32 avc_su_sid __read_mostly = 0;
static u32 avc_priv_app_sid __read_mostly = 0;
static struct kprobe *slow_avc_audit_kp;

static int avc_spoof_resolve_sids(void)
{
    u32 ksu_sid = 0;
    u32 su_sid = 0;
    u32 priv_app_sid = 0;
    int err;

    err = security_secctx_to_secid(KERNEL_SU_CONTEXT, strlen(KERNEL_SU_CONTEXT), &ksu_sid);
    if (err || !ksu_sid) {
        pr_info("avc_spoof: ksu sid not ready yet (%d)\n", err);
        return -EAGAIN;
    }

    err = security_secctx_to_secid(AVC_SPOOF_TARGET_CONTEXT, strlen(AVC_SPOOF_TARGET_CONTEXT), &priv_app_sid);
    if (err || !priv_app_sid) {
        err = security_secctx_to_secid(AVC_SPOOF_TARGET_FALLBACK_CONTEXT, strlen(AVC_SPOOF_TARGET_FALLBACK_CONTEXT),
                                       &priv_app_sid);
    }
    if (err || !priv_app_sid) {
        pr_info("avc_spoof: priv_app sid not ready yet (%d)\n", err);
        return -EAGAIN;
    }

    // u:r:su:s0 may not exist on user builds; treat it as optional.
    err = security_secctx_to_secid(AVC_SPOOF_SU_CONTEXT, strlen(AVC_SPOOF_SU_CONTEXT), &su_sid);
    if (err) {
        su_sid = 0;
    }

    WRITE_ONCE(avc_ksu_sid, ksu_sid);
    WRITE_ONCE(avc_su_sid, su_sid);
    WRITE_ONCE(avc_priv_app_sid, priv_app_sid);

    pr_info("avc_spoof: resolved sids ksu=%u su=%u priv_app=%u\n", ksu_sid, su_sid, priv_app_sid);
    return 0;
}

static int slow_avc_audit_pre_handler(struct kprobe *p, struct pt_regs *regs)
{
    u32 ksu_sid = READ_ONCE(avc_ksu_sid);
    u32 su_sid = READ_ONCE(avc_su_sid);
    u32 priv_app_sid = READ_ONCE(avc_priv_app_sid);
    u32 tsid;

    if (unlikely(!priv_app_sid)) {
        return 0;
    }

    // slow_avc_audit took (struct selinux_state *, u32 ssid, u32 tsid, ...)
    // on 4.17..6.3 and dropped selinux_state in 6.4+ (upstream e67b79850fcc).
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 4, 0) || LINUX_VERSION_CODE < KERNEL_VERSION(4, 17, 0)
    tsid = (u32)PT_REGS_PARM2(regs);
#else
    tsid = (u32)PT_REGS_PARM3(regs);
#endif

    if (unlikely((ksu_sid && tsid == ksu_sid) || (su_sid && tsid == su_sid))) {
        pr_info_ratelimited("avc_spoof: replacing tsid %u with priv_app_sid %u\n", tsid, priv_app_sid);
#if LINUX_VERSION_CODE >= KERNEL_VERSION(6, 4, 0) || LINUX_VERSION_CODE < KERNEL_VERSION(4, 17, 0)
        PT_REGS_PARM2(regs) = priv_app_sid;
#else
        PT_REGS_PARM3(regs) = priv_app_sid;
#endif
    }

    return 0;
}

static int avc_spoof_enable_locked(void)
{
    struct kprobe *kp;
    int ret;

    if (ksu_avc_spoof_running) {
        return 0;
    }

    ret = avc_spoof_resolve_sids();
    if (ret) {
        return ret;
    }

    kp = kzalloc(sizeof(*kp), GFP_KERNEL);
    if (!kp) {
        return -ENOMEM;
    }

    kp->symbol_name = "slow_avc_audit";
    kp->pre_handler = slow_avc_audit_pre_handler;

    ret = register_kprobe(kp);
    if (ret) {
        pr_err("avc_spoof: register slow_avc_audit kprobe failed: %d\n", ret);
        kfree(kp);
        return ret;
    }

    slow_avc_audit_kp = kp;
    ksu_avc_spoof_running = true;
    pr_info("avc_spoof: slow_avc_audit spoofing enabled\n");
    return 0;
}

static void avc_spoof_disable_locked(void)
{
    struct kprobe *kp;

    if (!ksu_avc_spoof_running) {
        return;
    }

    kp = slow_avc_audit_kp;
    slow_avc_audit_kp = NULL;
    ksu_avc_spoof_running = false;

    if (kp) {
        unregister_kprobe(kp);
        synchronize_rcu();
        kfree(kp);
    }

    pr_info("avc_spoof: slow_avc_audit spoofing disabled\n");
}
#else
static int avc_spoof_enable_locked(void)
{
    return -EOPNOTSUPP;
}

static void avc_spoof_disable_locked(void)
{
}
#endif

static int avc_spoof_feature_get(u64 *value)
{
    mutex_lock(&avc_spoof_mutex);
    *value = ksu_avc_spoof_running ? 1 : 0;
    mutex_unlock(&avc_spoof_mutex);
    return 0;
}

static int avc_spoof_feature_set(u64 value)
{
    bool enable = value != 0;
    int ret = 0;

    mutex_lock(&avc_spoof_mutex);
    if (enable) {
        ksu_avc_spoof_enabled = true;
        if (!ksu_avc_spoof_running) {
            ret = avc_spoof_enable_locked();
            if (ret && ret != -EAGAIN) {
                ksu_avc_spoof_enabled = false;
            }
        }
    } else {
        ksu_avc_spoof_enabled = false;
        avc_spoof_disable_locked();
    }
    mutex_unlock(&avc_spoof_mutex);

    pr_info("avc_spoof: set to %d (ret=%d)\n", enable, ret);
    return ret;
}

static const struct ksu_feature_handler avc_spoof_handler = {
    .feature_id = KSU_FEATURE_AVC_SPOOF,
    .name = "avc_spoof",
    .get_handler = avc_spoof_feature_get,
    .set_handler = avc_spoof_feature_set,
};

void ksu_avc_spoof_on_sepolicy_ready(void)
{
    int ret;

    mutex_lock(&avc_spoof_mutex);
    if (ksu_avc_spoof_enabled && !ksu_avc_spoof_running) {
        ret = avc_spoof_enable_locked();
        if (ret && ret != -EAGAIN) {
            ksu_avc_spoof_enabled = false;
        }
    }
    mutex_unlock(&avc_spoof_mutex);
}

void __init ksu_avc_spoof_init(void)
{
    if (ksu_register_feature_handler(&avc_spoof_handler)) {
        pr_err("Failed to register avc_spoof feature handler\n");
    }
}

void __exit ksu_avc_spoof_exit(void)
{
    ksu_unregister_feature_handler(KSU_FEATURE_AVC_SPOOF);

    mutex_lock(&avc_spoof_mutex);
    avc_spoof_disable_locked();
    mutex_unlock(&avc_spoof_mutex);
}
