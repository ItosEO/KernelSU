#include "policy/feature.h"
#include "klog.h" // IWYU pragma: keep

#include <linux/kernel.h>
#include <linux/moduleparam.h>
#include <linux/mutex.h>
#include <linux/string.h>

// Features forced by boot config write forced_value/forced/forced_pending while
// parsing module params (before kernelsu_init), read/updated under feature_mutex
// afterwards. Keeping a compact descriptor table avoids sparse KSU_FEATURE_MAX
// arrays when non-contiguous downstream feature IDs (e.g. 10003) are present.
struct ksu_feature_entry {
    u32 id;
    const char *name;
    const struct ksu_feature_handler *handler;
    u64 forced_value;
    bool forced;
    bool forced_pending;
};

static DEFINE_MUTEX(feature_mutex);

static struct ksu_feature_entry feature_entries[] = {
    { .id = KSU_FEATURE_SU_COMPAT, .name = "su_compat" },
    { .id = KSU_FEATURE_KERNEL_UMOUNT, .name = "kernel_umount" },
    { .id = KSU_FEATURE_SULOG, .name = "sulog" },
    { .id = KSU_FEATURE_ADB_ROOT, .name = "adb_root" },
    { .id = KSU_FEATURE_SELINUX_HIDE, .name = "selinux_hide" },
    { .id = KSU_FEATURE_SHELL_SU_ADB_ONLY, .name = "shell_su_adb_only" },
    { .id = KSU_FEATURE_AVC_SPOOF, .name = "avc_spoof" },
};

static struct ksu_feature_entry *find_feature_entry(u32 id)
{
    size_t i;

    for (i = 0; i < ARRAY_SIZE(feature_entries); i++) {
        if (feature_entries[i].id == id) {
            return &feature_entries[i];
        }
    }

    return NULL;
}

static struct ksu_feature_entry *parse_feature_entry(const char *name)
{
    u32 id;
    size_t i;

    if (!kstrtou32(name, 10, &id)) {
        return find_feature_entry(id);
    }

    for (i = 0; i < ARRAY_SIZE(feature_entries); i++) {
        if (feature_entries[i].name && !strcmp(name, feature_entries[i].name)) {
            return &feature_entries[i];
        }
    }

    return NULL;
}

// force_feature=<name|id>:<value>[,<name|id>:<value>...]
// May be specified multiple times. Invalid entries are skipped instead of
// failing, as a param error would prevent KernelSU from loading at all.
// This may run before the slab allocator is up (built-in), so don't allocate.
static int force_feature_param_set(const char *val, const struct kernel_param *kp)
{
    char name[32], num[24];
    const char *p = val, *end, *sep;
    size_t name_len, num_len;
    struct ksu_feature_entry *entry;
    u64 value;

    if (!val) {
        return 0;
    }

    for (; *p; p = *end ? end + 1 : end) {
        end = strchrnul(p, ',');
        if (end == p) {
            continue;
        }

        sep = memchr(p, ':', end - p);
        name_len = sep ? sep - p : 0;
        num_len = sep ? end - sep - 1 : 0;
        if (!name_len || name_len >= sizeof(name) || !num_len || num_len >= sizeof(num)) {
            pr_err("feature: invalid force_feature entry '%.*s'\n", (int)(end - p), p);
            continue;
        }

        memcpy(name, p, name_len);
        name[name_len] = '\0';
        memcpy(num, sep + 1, num_len);
        num[num_len] = '\0';

        entry = parse_feature_entry(name);
        if (!entry || kstrtou64(num, 0, &value)) {
            pr_err("feature: invalid force_feature entry '%s:%s'\n", name, num);
            continue;
        }

        entry->forced_value = value;
        entry->forced = true;
        entry->forced_pending = true;
        pr_info("feature: %s (id=%u) forced to %llu\n", entry->name, entry->id, value);
    }

    return 0;
}

static const struct kernel_param_ops force_feature_param_ops = {
    // A bare `force_feature` would otherwise fail parse_args() and the whole module load
    .flags = KERNEL_PARAM_OPS_FL_NOARG,
    .set = force_feature_param_set,
};
module_param_cb(force_feature, &force_feature_param_ops, NULL, 0);

int __init ksu_register_feature_handler(const struct ksu_feature_handler *handler)
{
    struct ksu_feature_entry *entry;

    if (!handler) {
        pr_err("feature: register handler is NULL\n");
        return -EINVAL;
    }

    entry = find_feature_entry(handler->feature_id);
    if (!entry) {
        pr_err("feature: invalid feature_id %u\n", handler->feature_id);
        return -EINVAL;
    }

    if (!handler->get_handler && !handler->set_handler) {
        pr_err("feature: no handler provided for feature %u\n", handler->feature_id);
        return -EINVAL;
    }

    mutex_lock(&feature_mutex);

    if (entry->handler) {
        pr_warn("feature: handler for %u already registered, overwriting\n", handler->feature_id);
    }

    entry->handler = handler;

    pr_info("feature: registered handler for %s (id=%u)\n", handler->name ? handler->name : "unknown",
            handler->feature_id);

    mutex_unlock(&feature_mutex);
    return 0;
}

int ksu_unregister_feature_handler(u32 feature_id)
{
    struct ksu_feature_entry *entry = find_feature_entry(feature_id);
    int ret = 0;

    if (!entry) {
        pr_err("feature: invalid feature_id %u\n", feature_id);
        return -EINVAL;
    }

    mutex_lock(&feature_mutex);

    if (!entry->handler) {
        pr_warn("feature: no handler registered for %u\n", feature_id);
        ret = -ENOENT;
        goto out;
    }

    entry->handler = NULL;

    pr_info("feature: unregistered handler for id=%u\n", feature_id);

out:
    mutex_unlock(&feature_mutex);
    return ret;
}

int ksu_get_feature(u32 feature_id, u64 *value, bool *supported)
{
    struct ksu_feature_entry *entry;
    const struct ksu_feature_handler *handler;
    int ret = 0;

    if (!value || !supported) {
        pr_err("feature: invalid parameters\n");
        return -EINVAL;
    }

    entry = find_feature_entry(feature_id);
    if (!entry) {
        *supported = false;
        *value = 0;
        pr_err("feature: invalid feature_id %u\n", feature_id);
        return -EINVAL;
    }

    mutex_lock(&feature_mutex);

    handler = entry->handler;

    if (!handler) {
        *supported = false;
        *value = 0;
        pr_debug("feature: feature %u not supported\n", feature_id);
        goto out;
    }

    *supported = true;

    if (!handler->get_handler) {
        pr_warn("feature: no get_handler for feature %u\n", feature_id);
        ret = -EOPNOTSUPP;
        goto out;
    }

    ret = handler->get_handler(value);
    if (ret) {
        pr_err("feature: get_handler for %u failed: %d\n", feature_id, ret);
    }

out:
    mutex_unlock(&feature_mutex);
    return ret;
}

int ksu_set_feature(u32 feature_id, u64 value)
{
    struct ksu_feature_entry *entry = find_feature_entry(feature_id);
    const struct ksu_feature_handler *handler;
    int ret = 0;

    if (!entry) {
        pr_err("feature: invalid feature_id %u\n", feature_id);
        return -EINVAL;
    }

    if (entry->forced) {
        pr_warn("feature: feature %u is forced by boot config\n", feature_id);
        return -EPERM;
    }

    mutex_lock(&feature_mutex);

    handler = entry->handler;

    if (!handler) {
        pr_err("feature: feature %u not registered\n", feature_id);
        ret = -EOPNOTSUPP;
        goto out;
    }

    if (!handler->set_handler) {
        pr_warn("feature: no set_handler for feature %u\n", feature_id);
        ret = -EOPNOTSUPP;
        goto out;
    }

    ret = handler->set_handler(value);
    if (ret) {
        pr_err("feature: set_handler for %u failed: %d\n", feature_id, ret);
    }

out:
    mutex_unlock(&feature_mutex);
    return ret;
}

bool ksu_feature_is_forced(u32 feature_id)
{
    const struct ksu_feature_entry *entry = find_feature_entry(feature_id);

    return entry && entry->forced;
}

void ksu_feature_apply_forced(void)
{
    size_t i;
    int ret;

    mutex_lock(&feature_mutex);

    for (i = 0; i < ARRAY_SIZE(feature_entries); i++) {
        struct ksu_feature_entry *entry = &feature_entries[i];
        const struct ksu_feature_handler *handler = entry->handler;

        if (!entry->forced_pending || !handler || !handler->set_handler) {
            continue;
        }

        ret = handler->set_handler(entry->forced_value);
        if (ret) {
            pr_warn("feature: apply forced %s=%llu failed: %d\n", entry->name, entry->forced_value, ret);
            continue;
        }

        entry->forced_pending = false;
        pr_info("feature: applied forced %s=%llu\n", entry->name, entry->forced_value);
    }

    mutex_unlock(&feature_mutex);
}

void __init ksu_feature_init(void)
{
    size_t i;

    for (i = 0; i < ARRAY_SIZE(feature_entries); i++) {
        feature_entries[i].handler = NULL;
    }

    pr_info("feature: feature management initialized\n");
}

void __exit ksu_feature_exit(void)
{
    size_t i;

    mutex_lock(&feature_mutex);

    for (i = 0; i < ARRAY_SIZE(feature_entries); i++) {
        feature_entries[i].handler = NULL;
    }

    mutex_unlock(&feature_mutex);

    pr_info("feature: feature management cleaned up\n");
}
