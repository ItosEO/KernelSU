package me.weishu.kernelsu.ui.component.rebootlistpopup

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.itos.coui.menu.CouiMenuItem
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.KsuIsValid
import me.weishu.kernelsu.ui.component.coui.ManagerTopBarMenu

@Composable
fun RebootListPopupCoui() {
    var expanded by remember { mutableStateOf(false) }

    KsuIsValid {
        val onReboot = rememberRebootAction()

        ManagerTopBarMenu(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            items = getRebootListOption().map { option ->
                CouiMenuItem(value = option.reason, text = stringResource(option.labelRes))
            },
            onItemClick = { reason ->
                expanded = false
                onReboot(reason)
            },
            iconSize = 24.dp,
        ) {
            Icon(
                imageVector = Icons.Filled.PowerSettingsNew,
                contentDescription = stringResource(id = R.string.reboot)
            )
        }
    }
}
