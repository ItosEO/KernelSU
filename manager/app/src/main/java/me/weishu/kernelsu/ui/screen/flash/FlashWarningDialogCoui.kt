package me.weishu.kernelsu.ui.screen.flash

import androidx.compose.runtime.Composable
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.ui.component.dialog.couiDialogPlacement

@Composable
internal fun JailbreakFlashWarningDialogCoui(
    title: String,
    message: String,
    confirmText: String,
    cancelText: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        onDismissRequest = onDismiss,
        title = title,
        message = message,
        placement = couiDialogPlacement(),
        confirmAction = CouiDialogAction(confirmText, onConfirm, enabled = confirmEnabled),
        dismissAction = CouiDialogAction(cancelText, onDismiss),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
    )
}
