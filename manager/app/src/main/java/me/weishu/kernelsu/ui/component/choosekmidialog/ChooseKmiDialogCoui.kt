package me.weishu.kernelsu.ui.component.choosekmidialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.coui.SegmentedColumn
import me.weishu.kernelsu.ui.component.coui.SegmentedRadioItem
import me.weishu.kernelsu.ui.component.dialog.couiDialogPlacement
import me.weishu.kernelsu.ui.util.getCurrentKmi
import me.weishu.kernelsu.ui.util.getSupportedKmis

@Composable
fun ChooseKmiDialogCoui(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onSelected: (String?) -> Unit
) {
    val supportedKMIs by produceState(emptyList(), show) {
        if (show) value = getSupportedKmis()
    }

    val currentKmi by produceState("", show) {
        if (show) value = getCurrentKmi()
    }

    val selectedKmi = remember(currentKmi) { mutableStateOf(currentKmi) }
    val dismiss: () -> Unit = {
        onDismissRequest()
        selectedKmi.value = currentKmi
    }
    val confirm: () -> Unit = {
        onSelected(selectedKmi.value)
        onDismissRequest()
    }
    val canConfirm = supportedKMIs.contains(selectedKmi.value)
    val title = stringResource(R.string.select_kmi)
    val confirmText = stringResource(R.string.confirm)
    val cancelText = stringResource(android.R.string.cancel)
    val options: @Composable () -> Unit = {
        SegmentedColumn(
            content = supportedKMIs.map { kmi ->
                {
                    SegmentedRadioItem(
                        title = kmi,
                        summary = if (kmi == currentKmi) stringResource(R.string.current_device_kmi) else null,
                        selected = selectedKmi.value == kmi,
                        onClick = { selectedKmi.value = kmi }
                    )
                }
            }
        )
    }

    LaunchedEffect(show) {
        if (show) selectedKmi.value = currentKmi
    }
    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = show,
        onDismissRequest = dismiss,
        title = title,
        placement = couiDialogPlacement(),
        confirmAction = CouiDialogAction(confirmText, confirm, enabled = show && canConfirm),
        dismissAction = CouiDialogAction(cancelText, dismiss, enabled = show),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
    ) { options() }
}
