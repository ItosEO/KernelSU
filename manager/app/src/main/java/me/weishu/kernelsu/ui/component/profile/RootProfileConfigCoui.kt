package me.weishu.kernelsu.ui.component.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogActionStyle
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.textfield.CouiTextFieldDefaults
import com.itos.coui.textfield.UnderlinedTextField
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.Natives
import me.weishu.kernelsu.R
import me.weishu.kernelsu.profile.Capabilities
import me.weishu.kernelsu.profile.Groups
import me.weishu.kernelsu.toRawFlags
import me.weishu.kernelsu.toRootProfileFlags
import me.weishu.kernelsu.ui.component.coui.SegmentedColumn
import me.weishu.kernelsu.ui.component.coui.SegmentedListItem
import me.weishu.kernelsu.ui.component.coui.SegmentedTextField
import me.weishu.kernelsu.ui.component.dialog.couiDialogPlacement
import me.weishu.kernelsu.ui.component.profile.dialogs.MultiSelectDialog
import me.weishu.kernelsu.ui.component.profile.dialogs.SingleSelectDialog

@Composable
fun RootProfileConfigCoui(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    profile: Natives.Profile,
    onProfileChange: (Natives.Profile) -> Unit
) {
    Column(
        modifier = modifier.padding(bottom = 13.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        UidGidPanel(
            enabled = enabled,
            uid = profile.uid,
            gid = profile.gid,
            onUidChange = { onProfileChange(profile.copy(uid = it, rootUseDefault = false)) },
            onGidChange = { onProfileChange(profile.copy(gid = it, rootUseDefault = false)) }
        )

        GroupsPanel(
            enabled = enabled,
            selected = profile.groups.mapNotNull { gid ->
                Groups.entries.find { it.gid == gid }
            },
            onSelectionChange = { selection ->
                onProfileChange(
                    profile.copy(
                        groups = selection.map { it.gid },
                        rootUseDefault = false
                    )
                )
            }
        )

        CapsPanel(
            enabled = enabled,
            selected = profile.capabilities,
            onSelectionChange = { selection ->
                onProfileChange(
                    profile.copy(
                        capabilities = selection.map { it.cap },
                        rootUseDefault = false
                    )
                )
            }
        )

        MountNameSpacePanel(
            enabled = enabled,
            namespace = profile.namespace,
            onNamespaceChange = { onProfileChange(profile.copy(namespace = it, rootUseDefault = false)) }
        )

        RootProfileFlagPanel(
            enabled = enabled,
            selected = profile.flags.toRootProfileFlags(),
            onSelectionChange = {
                onProfileChange(
                    profile.copy(
                        flags = it.toRawFlags(),
                    )
                )
            }
        )

        SELinuxPanel(
            enabled = enabled,
            context = profile.context,
            rules = profile.rules,
            onContextChange = { domain ->
                onProfileChange(profile.copy(context = domain, rootUseDefault = false))
            },
            onRulesChange = { rules ->
                onProfileChange(profile.copy(rules = rules, rootUseDefault = false))
            }
        )
    }
}

@Composable
private fun UidGidPanel(
    enabled: Boolean,
    uid: Int,
    gid: Int,
    onUidChange: (Int) -> Unit,
    onGidChange: (Int) -> Unit
) {
    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf(
            {
                SegmentedTextField(
                    enabled = enabled,
                    value = uid.toString(),
                    onValueChange = { onUidChange(it.toIntOrNull() ?: 0) },
                    label = "UID",
                    singleLine = true
                )
            },
            {
                SegmentedTextField(
                    enabled = enabled,
                    value = gid.toString(),
                    onValueChange = { onGidChange(it.toIntOrNull() ?: 0) },
                    label = "GID",
                    singleLine = true
                )
            }
        )
    )
}

@Composable
private fun GroupsPanel(
    enabled: Boolean,
    selected: List<Groups>,
    onSelectionChange: (Set<Groups>) -> Unit
) {
    val showDialog = remember { mutableStateOf(false) }

    val groups = remember {
        Groups.entries.sortedWith(
            compareBy<Groups> {
                when (it) {
                    Groups.ROOT -> 0
                    Groups.SYSTEM -> 1
                    Groups.SHELL -> 2
                    else -> Int.MAX_VALUE
                }
            }
                .then(compareBy { it.name })
        )
    }

    MultiSelectDialog(
        title = "Groups",
        subtitle = "${selected.size} / 32",
        items = groups,
        selectedItems = selected.toSet(),
        itemTitle = { it.display },
        itemSubtitle = { it.desc },
        maxSelection = 32,
        onSelectionChange = onSelectionChange,
        onDismiss = { showDialog.value = false },
        visible = showDialog,
    )

    val tag = if (selected.isEmpty()) {
        "None"
    } else {
        selected.joinToString(", ") { it.display }
    }

    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf {
            SegmentedListItem(
                headlineContent = { Text(stringResource(R.string.profile_groups)) },
                supportingContent = { Text(tag) },
                onClick = if (enabled) {
                    { showDialog.value = true }
                } else null
            )
        }
    )
}

@Composable
private fun MountNameSpacePanel(
    enabled: Boolean,
    namespace: Int,
    onNamespaceChange: (Int) -> Unit
) {
    data class NamespaceOption(
        val value: Int,
        val label: String
    )

    val showDialog = remember { mutableStateOf(false) }

    val inheritedLabel = stringResource(R.string.profile_namespace_inherited)
    val globalLabel = stringResource(R.string.profile_namespace_global)
    val individualLabel = stringResource(R.string.profile_namespace_individual)

    val options = remember(inheritedLabel, globalLabel, individualLabel) {
        listOf(
            NamespaceOption(0, inheritedLabel),
            NamespaceOption(1, globalLabel),
            NamespaceOption(2, individualLabel)
        )
    }

    val selectedOption = options.find { it.value == namespace } ?: options[0]

    SingleSelectDialog(
        title = stringResource(R.string.profile_namespace),
        items = options,
        selectedItem = selectedOption,
        itemTitle = { it.label },
        onConfirm = {
            onNamespaceChange(it.value)
            showDialog.value = false
        },
        onDismiss = { showDialog.value = false },
        visible = showDialog.value,
        confirmActionStyle = CouiDialogActionStyle.Primary,
    )

    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf {
            SegmentedListItem(
                headlineContent = { Text(stringResource(R.string.profile_namespace)) },
                supportingContent = { Text(selectedOption.label) },
                onClick = if (enabled) {
                    { showDialog.value = true }
                } else null
            )
        }
    )
}

@Composable
private fun RootProfileFlagPanel(
    enabled: Boolean,
    selected: List<Natives.Profile.RootProfileFlag>,
    onSelectionChange: (flags: List<Natives.Profile.RootProfileFlag>) -> Unit
) {
    val showDialog = remember { mutableStateOf(false) }

    val selectedFlags = remember(selected) {
        selected.mapNotNull { flag ->
            Natives.Profile.RootProfileFlag.entries.find { it.ordinal == flag.ordinal }
        }
    }

    val flags = remember {
        Natives.Profile.RootProfileFlag.entries.sortedBy { it.display }
    }

    MultiSelectDialog(
        title = stringResource(R.string.profile_flags),
        subtitle = "${selectedFlags.size} / ${Natives.Profile.RootProfileFlag.entries.size}",
        items = flags,
        selectedItems = selectedFlags.toSet(),
        itemTitle = { it.display },
        itemSubtitle = { null },
        onSelectionChange = { onSelectionChange(it.toList()) },
        onDismiss = { showDialog.value = false },
        visible = showDialog,
    )

    val tag = if (selectedFlags.isEmpty()) {
        "None"
    } else {
        selectedFlags.joinToString(", ") { it.display }
    }

    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf {
            SegmentedListItem(
                headlineContent = { Text(stringResource(R.string.profile_flags)) },
                supportingContent = { Text(tag) },
                onClick = if (enabled) {
                    { showDialog.value = true }
                } else null
            )
        }
    )
}

@Composable
private fun CapsPanel(
    enabled: Boolean,
    selected: List<Int>,
    onSelectionChange: (Set<Capabilities>) -> Unit
) {
    val showDialog = remember { mutableStateOf(false) }

    val selectedCaps = remember(selected) {
        selected.mapNotNull { cap ->
            Capabilities.entries.find { it.cap == cap }
        }
    }

    val capabilities = remember {
        Capabilities.entries.sortedBy { it.display }
    }

    MultiSelectDialog(
        title = "Capabilities",
        subtitle = "${selectedCaps.size} / ${Capabilities.entries.size}",
        items = capabilities,
        selectedItems = selectedCaps.toSet(),
        itemTitle = { it.display },
        itemSubtitle = { null },
        onSelectionChange = onSelectionChange,
        onDismiss = { showDialog.value = false },
        visible = showDialog,
    )

    val tag = if (selectedCaps.isEmpty()) {
        "None"
    } else {
        selectedCaps.joinToString(", ") { it.display }
    }

    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf {
            SegmentedListItem(
                headlineContent = { Text(stringResource(R.string.profile_capabilities)) },
                supportingContent = { Text(tag) },
                onClick = if (enabled) {
                    { showDialog.value = true }
                } else null
            )
        }
    )
}

@Composable
private fun SELinuxPanel(
    enabled: Boolean,
    context: String,
    rules: String,
    onContextChange: (String) -> Unit,
    onRulesChange: (String) -> Unit
) {
    val showDialog = remember { mutableStateOf(false) }

    SELinuxDialog(
        show = showDialog.value,
        domain = context,
        rules = rules,
        onConfirm = { domain, r ->
            onContextChange(domain)
            onRulesChange(r)
            showDialog.value = false
        },
        onDismiss = { showDialog.value = false },
    )

    SegmentedColumn(
        modifier = Modifier.padding(horizontal = 16.dp),
        content = listOf {
            SegmentedListItem(
                headlineContent = { Text(stringResource(R.string.profile_selinux_context)) },
                supportingContent = { Text(context.ifEmpty { "—" }) },
                onClick = if (enabled) {
                    { showDialog.value = true }
                } else null
            )
        }
    )
}

@Composable
private fun SELinuxDialog(
    show: Boolean,
    domain: String,
    rules: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentDomain by remember { mutableStateOf(domain) }
    var currentRules by remember { mutableStateOf(rules) }
    LaunchedEffect(show) {
        if (show) {
            currentDomain = domain
            currentRules = rules
        }
    }

    val draftDomain = currentDomain
    val draftRules = currentRules
    val isDomainValid = draftDomain.matches(SELinuxDomainRegex)
    val rulesValidity = rememberSepolicyValidity(draftRules, active = show)
    val accept = {
        if (draftDomain == currentDomain && draftRules == currentRules) {
            onConfirm(draftDomain, draftRules)
        }
    }
    val title = stringResource(R.string.profile_selinux_context)
    val confirmText = stringResource(R.string.confirm)
    val dismissText = stringResource(android.R.string.cancel)
    val fieldColors = CouiTextFieldDefaults.underlinedColors()
    val errorColors = fieldColors.copy(
        cursor = fieldColors.errorCounter,
        indicator = fieldColors.errorCounter,
        focusedIndicator = fieldColors.errorCounter,
    )
    val content: @Composable () -> Unit = {
        Column {
            UnderlinedTextField(
                value = currentDomain,
                onValueChange = { currentDomain = it },
                title = stringResource(R.string.profile_selinux_domain),
                colors = if (isDomainValid) fieldColors else errorColors,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next
                ),
                clearable = false,
                enabled = show,
            )
            Spacer(Modifier.height(8.dp))
            UnderlinedTextField(
                value = currentRules,
                onValueChange = { currentRules = it },
                title = stringResource(R.string.profile_selinux_rules),
                colors = if (rulesValidity == false) errorColors else fieldColors,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii
                ),
                minLines = 3,
                maxLines = 10,
                clearable = false,
                enabled = show,
            )
        }
    }

    val backdrop = rememberCouiWindowBackdrop()
    CouiDialog(
        visible = show,
        onDismissRequest = { if (show) onDismiss() },
        title = title,
        placement = couiDialogPlacement(),
        confirmAction = CouiDialogAction(
            confirmText,
            accept,
            enabled = show && isDomainValid && rulesValidity == true,
            style = CouiDialogActionStyle.Primary,
        ),
        dismissAction = CouiDialogAction(dismissText, onDismiss, enabled = show),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else null,
    ) {
        Column(
            Modifier
                .padding(horizontal = CouiDialogDefaults.contentPadding - CouiPageDefaults.rowPadding)
                .padding(bottom = 18.dp),
        ) {
            content()
        }
    }
}
