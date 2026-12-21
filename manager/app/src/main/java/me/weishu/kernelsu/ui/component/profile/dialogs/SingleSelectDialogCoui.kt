package me.weishu.kernelsu.ui.component.profile.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiSingleChoiceItem
import com.itos.coui.dialog.SingleChoiceDialog
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.dialog.couiDialogPlacement
import androidx.compose.ui.res.stringResource

@Composable
fun <T : Any> SingleSelectDialogCoui(
    title: String,
    items: List<T>,
    selectedItem: T,
    itemTitle: (T) -> String,
    onConfirm: (T) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean,
    confirmActionStyle: CouiDialogActionStyle = CouiDialogActionStyle.Secondary,
) {
    var selected by remember { mutableStateOf(selectedItem) }
    LaunchedEffect(visible) {
        if (visible) selected = selectedItem
    }
    val accept: () -> Unit = {
        onConfirm(selected)
        onDismiss()
    }
    SingleChoiceDialog(
        visible = visible,
        title = title,
        placement = couiDialogPlacement(),
        items = items.map { CouiSingleChoiceItem(value = it, text = itemTitle(it)) },
        selectedValue = selected,
        onItemSelected = { selected = it },
        onDismissRequest = onDismiss,
        actionRows = listOf(
            listOf(
                CouiDialogAction(stringResource(android.R.string.cancel), onDismiss),
                CouiDialogAction(
                    stringResource(R.string.confirm),
                    accept,
                    style = confirmActionStyle,
                ),
            ),
        ),
    )
}
