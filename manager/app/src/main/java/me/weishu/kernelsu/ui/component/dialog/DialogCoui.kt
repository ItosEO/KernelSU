package me.weishu.kernelsu.ui.component.dialog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionColors
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.LoadingDialog as CouiLoadingDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.registry.RegistryUrls
import me.weishu.kernelsu.ui.component.markdown.MarkdownContent

@Composable
internal fun couiDialogPlacement(): CouiDialogPlacement =
    if (LocalConfiguration.current.smallestScreenWidthDp >= 600) {
        CouiDialogPlacement.Center
    } else {
        CouiDialogPlacement.Bottom
    }

@Composable
fun LoadingDialogCoui(showDialog: MutableState<Boolean>) {
    val backdrop = rememberCouiWindowBackdrop()
    CouiLoadingDialog(
        visible = showDialog.value,
        message = stringResource(R.string.processing),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
    )
}

@Composable
fun ConfirmDialogCoui(
    visuals: ConfirmDialogVisuals,
    confirm: () -> Unit,
    dismiss: () -> Unit,
    showDialog: MutableState<Boolean>,
) {
    val close: () -> Unit = {
        dismiss()
        showDialog.value = false
    }
    val accept: () -> Unit = {
        confirm()
        showDialog.value = false
    }
    val confirmText = visuals.confirm ?: stringResource(android.R.string.ok)
    val dismissText = visuals.dismiss ?: stringResource(android.R.string.cancel)
    val backdrop = rememberCouiWindowBackdrop()
    val dark = CouiTheme.isDark
    val material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(dark)
    } else null
    val destructiveColors = if (visuals.isDestructive) {
        val colors = CouiDialogDefaults.colors(dark)
        val tint = CouiTheme.materialTintFor(dark)
        val neutral = if (dark) Color(0x1AFFFFFF) else Color(0x14000000)
        val surface = when {
            material == null || (tint.isSpecified && tint.alpha > 0f) -> neutral
            dark -> Color(0x33FFFFFF)
            else -> Color(0xA6FFFFFF)
        }
        CouiDialogActionColors(surface, colors.destructive, neutral, colors.disabledAction)
    } else null
    val useMarkdown = visuals.isRestricted || visuals.isHtml || visuals.isMarkdown
    CouiDialog(
        visible = showDialog.value,
        onDismissRequest = { if (showDialog.value) close() },
        title = visuals.title,
        message = visuals.content.takeUnless { useMarkdown },
        placement = couiDialogPlacement(),
        confirmAction = CouiDialogAction(confirmText, accept, enabled = showDialog.value, colors = destructiveColors),
        dismissAction = CouiDialogAction(dismissText, close, enabled = showDialog.value),
        backdrop = backdrop,
        material = material,
    ) {
        if (useMarkdown) visuals.content?.let { ConfirmMarkdown(visuals, it) }
    }
}

@Composable
private fun ConfirmMarkdown(visuals: ConfirmDialogVisuals, content: String) {
    Box(
        Modifier.padding(
            start = CouiDialogDefaults.contentPadding,
            end = CouiDialogDefaults.contentPadding,
            bottom = CouiDialogDefaults.messageBottom,
        )
    ) {
        MarkdownContent(
            content = content,
            isMarkdown = !visuals.isHtml,
            restrictedBaseUrl = RegistryUrls.DEFAULT_BASE_URL.takeIf { visuals.isRestricted || visuals.isHtml },
            scrollable = false,
        )
    }
}
