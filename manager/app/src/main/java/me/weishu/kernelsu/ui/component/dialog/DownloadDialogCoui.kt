package me.weishu.kernelsu.ui.component.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R

@Composable
fun DownloadDialogCoui(
    show: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by remember { mutableStateOf("") }
    LaunchedEffect(show) {
        if (show) url = ""
    }
    val valid = isValidUrl(url.trim())
    val title = stringResource(R.string.download_dialog_title)
    val confirmText = stringResource(android.R.string.ok)
    val dismissText = stringResource(android.R.string.cancel)
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = show,
        onDismissRequest = { if (show) onDismiss() },
        title = title,
        placement = couiDialogPlacement(),
        confirmAction = CouiDialogAction(confirmText, { onConfirm(url.trim()) }, enabled = show && valid),
        dismissAction = CouiDialogAction(dismissText, onDismiss, enabled = show),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
    ) {
        Column(Modifier.padding(horizontal = CouiDialogDefaults.contentPadding)) {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                placeholder = { Text(stringResource(R.string.download_dialog_msg)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                enabled = show,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun isValidUrl(url: String): Boolean {
    if (url.isEmpty()) return false
    val uri = url.toUri()
    return uri.scheme.equals("https", ignoreCase = true) &&
        !uri.host.isNullOrEmpty() &&
        !uri.path.isNullOrEmpty()
}
