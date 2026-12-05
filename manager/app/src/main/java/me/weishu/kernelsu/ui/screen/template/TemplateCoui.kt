package me.weishu.kernelsu.ui.screen.template

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.menu.CouiMenuItem
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.model.TemplateInfo
import me.weishu.kernelsu.ui.component.coui.ManagerAddIcon
import me.weishu.kernelsu.ui.component.coui.ManagerTextButtonMinWidth
import me.weishu.kernelsu.ui.component.coui.ManagerTopBarMenu
import me.weishu.kernelsu.ui.component.coui.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.coui.ManagerFloatingActionButton
import me.weishu.kernelsu.ui.component.coui.ManagerTopAppBar
import me.weishu.kernelsu.ui.component.material.SnackBarHost
import me.weishu.kernelsu.ui.component.coui.TopBarBackButton
import me.weishu.kernelsu.ui.component.coui.TonalCard
import me.weishu.kernelsu.ui.component.coui.TonalCardDivider
import me.weishu.kernelsu.ui.component.coui.rememberManagerOverscrollEffect
import me.weishu.kernelsu.ui.component.coui.withoutTopPadding
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Copy

/**
 * @author weishu
 * @date 2023/10/20.
 */

@Composable
fun AppProfileTemplateScreenCoui(
    state: TemplateUiState,
    actions: TemplateActions,
    snackBarHost: SnackbarHostState,
) {
    val haptic = LocalHapticFeedback.current
    val systemBars = WindowInsets.systemBars
    val displayCutout = WindowInsets.displayCutout
    val safeInsets = systemBars.union(displayCutout)
    val fabBottomInset = safeInsets.asPaddingValues().calculateBottomPadding()
    val fabSize = 56.dp
    val fabMargin = 24.dp
    val extraFabMargin = fabMargin - 16.dp
    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val threshold = with(LocalDensity.current) { 100.dp.toPx() }
    val fabExpanded by remember {
        var lastIndex = 0
        var lastOffset = 0
        var scrollDelta = 0f
        var expanded = true
        derivedStateOf {
            val currentIndex = listState.firstVisibleItemIndex
            val currentOffset = listState.firstVisibleItemScrollOffset
            val delta = if (currentIndex == lastIndex) {
                (currentOffset - lastOffset).toFloat()
            } else if (currentIndex > lastIndex) {
                100f
            } else {
                -100f
            }
            scrollDelta = (scrollDelta + delta).coerceIn(-threshold, threshold)
            lastIndex = currentIndex
            lastOffset = currentOffset
            if (currentIndex == 0) {
                expanded = true
                scrollDelta = 0f
            } else if (expanded && scrollDelta >= threshold) {
                expanded = false
                scrollDelta = 0f
            } else if (!expanded && scrollDelta <= -threshold) {
                expanded = true
                scrollDelta = 0f
            }
            expanded
        }
    }

    ExpressiveScaffold(
        topBar = {
            TopBar(
                onBack = actions.onBack,
                onImport = actions.onImport,
                onExport = actions.onExport,
            )
        },
        snackbarHost = { SnackBarHost(hostState = snackBarHost) },
        floatingActionButton = {
            ManagerFloatingActionButton(
                expanded = fabExpanded,
                size = fabSize,
                showLabelInCoui = false,
                onClick = actions.onCreateTemplate,
                icon = { ManagerAddIcon(contentDescription = null) },
                label = stringResource(R.string.app_profile_template_create),
                modifier = Modifier.padding(
                    end = extraFabMargin,
                    bottom = fabBottomInset + extraFabMargin,
                ),
            )
        },
        contentWindowInsets = safeInsets.only(WindowInsetsSides.Horizontal)
    ) { innerPadding ->
        val listTopPadding = innerPadding.calculateTopPadding()
        PullToRefreshBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding.withoutTopPadding()),
            isRefreshing = state.isRefreshing,
            onRefresh = {
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                actions.onRefresh(true)
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = listTopPadding),
                    isRefreshing = state.isRefreshing,
                    state = pullToRefreshState,
                )
            },
        ) {
            val isLoading = state.templateList.isEmpty()

            if (isLoading && !state.isRefreshing) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(top = listTopPadding),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.offline) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = stringResource(R.string.network_offline), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            Button(
                                modifier = Modifier.widthIn(min = ManagerTextButtonMinWidth),
                                text = stringResource(R.string.network_retry),
                                onClick = { actions.onRefresh(false) },
                                style = CouiButtonStyle.Primary,
                            )
                        }
                    } else {
                        LoadingIndicator()
                    }
                }
            } else {
                val templateList = state.templateList
                val cardSpacing = 12.dp
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    overscrollEffect = rememberManagerOverscrollEffect(),
                    verticalArrangement = Arrangement.spacedBy(cardSpacing),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = listTopPadding + cardSpacing,
                        bottom = fabBottomInset + fabMargin + fabSize + 16.dp,
                    ),
                ) {
                    itemsIndexed(templateList) { _, template ->
                        CouiTemplateCard(
                            template = template,
                            onClick = { actions.onOpenTemplate(template) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CouiTemplateCard(template: TemplateInfo, onClick: () -> Unit) {
    val colors = CouiTheme.colorScheme
    TonalCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(template.name, Modifier.weight(1f), fontWeight = FontWeight.Medium, color = colors.onSurface)
                Text(
                    text = if (template.local) "LOCAL" else "REMOTE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (template.local) colors.accent else colors.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = template.id + if (template.author.isEmpty()) "" else " by @${template.author}",
                modifier = Modifier.padding(top = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Box(Modifier.padding(vertical = 8.dp)) { TonalCardDivider() }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val metadata = listOf(
                    Icons.Outlined.Fingerprint to "UID: ${template.uid}",
                    Icons.Outlined.Group to "GID: ${template.gid}",
                    Icons.Outlined.Shield to template.context,
                )
                metadata.forEach { (icon, text) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.onSurfaceVariant)
                        Text(text, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(
    onBack: () -> Unit,
    onImport: () -> Unit = {},
    onExport: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    val title: @Composable () -> Unit = { Text(stringResource(R.string.settings_profile_template)) }
    val navigationIcon: @Composable () -> Unit = { TopBarBackButton(onClick = onBack) }
    val actions: @Composable RowScope.() -> Unit = {
        var showDropdown by remember { mutableStateOf(false) }
        val menuItems = listOf(
            R.string.app_profile_import_from_clipboard to onImport,
            R.string.app_profile_export_to_clipboard to onExport,
        )
        ManagerTopBarMenu(
            expanded = showDropdown,
            onExpandedChange = { showDropdown = it },
            items = menuItems.map { (resId, action) ->
                CouiMenuItem(value = action, text = stringResource(resId))
            },
            onItemClick = { action ->
                haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
                action()
                showDropdown = false
            },
        ) {
            Icon(
                imageVector = MiuixIcons.Copy,
                contentDescription = stringResource(id = R.string.app_profile_import_export)
            )
        }
    }
    ManagerTopAppBar(title = title, navigationIcon = navigationIcon, actions = actions)
}
