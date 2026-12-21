package me.weishu.kernelsu.ui.webui

import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.CouiDialogPlacement
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.dialog.couiDialogPlacement

@Composable
fun HandleWebUIEventCoui(
    webUIState: WebUIState,
    fileLauncher: ActivityResultLauncher<Intent>
) {
    when (val event = webUIState.uiEvent) {
        is WebUIEvent.ShowAlert -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            val complete: () -> Unit = {
                webUIState.onAlertResult()
                showDialog.value = false
            }
            if (showDialog.value) {
                WebUICouiDialog(
                    message = event.message,
                    onConfirm = complete,
                )
            }
        }

        is WebUIEvent.ShowConfirm -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            val accept: () -> Unit = {
                webUIState.onConfirmResult(true)
                showDialog.value = false
            }
            val cancel: () -> Unit = {
                webUIState.onConfirmResult(false)
                showDialog.value = false
            }
            if (showDialog.value) {
                WebUICouiDialog(
                    message = event.message,
                    onConfirm = accept,
                    onCancel = cancel,
                )
            }
        }

        is WebUIEvent.ShowPrompt -> {
            val showDialog = remember(event) { mutableStateOf(true) }
            val state = remember(event) { mutableStateOf(event.defaultValue) }
            val accept: () -> Unit = {
                webUIState.onPromptResult(state.value)
                showDialog.value = false
            }
            val cancel: () -> Unit = {
                webUIState.onPromptResult(null)
                showDialog.value = false
            }
            val input: @Composable (Modifier) -> Unit = { modifier ->
                OutlinedTextField(
                    label = { Text(event.message) },
                    value = state.value,
                    onValueChange = { state.value = it },
                    modifier = modifier.fillMaxWidth(),
                )
            }
            if (showDialog.value) {
                WebUICouiDialog(
                    onConfirm = accept,
                    onCancel = cancel,
                    placement = CouiDialogPlacement.Center,
                ) {
                    // InputDialog is single-line. JavaScript prompts can return multiline strings.
                    input(Modifier.padding(horizontal = CouiDialogDefaults.contentPadding, vertical = 12.dp))
                }
            }
        }

        is WebUIEvent.ShowFileChooser -> {
            LaunchedEffect(event) {
                try {
                    fileLauncher.launch(event.intent)
                } catch (_: Exception) {
                    webUIState.onFileChooserResult(null)
                }
            }
        }

        else -> {}
    }
}

@Composable
private fun WebUICouiDialog(
    onConfirm: () -> Unit,
    message: String? = null,
    onCancel: (() -> Unit)? = null,
    placement: CouiDialogPlacement = couiDialogPlacement(),
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val cancelText = stringResource(android.R.string.cancel)
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        onDismissRequest = onCancel ?: onConfirm,
        message = message,
        confirmAction = CouiDialogAction(stringResource(R.string.confirm), onConfirm),
        dismissAction = onCancel?.let { CouiDialogAction(cancelText, it) },
        placement = placement,
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
        content = content,
    )
}
