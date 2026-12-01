package me.weishu.kernelsu.ui.component.profile.dialogs

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.layout.Group as CouiGroup
import com.itos.coui.layout.Item as CouiItem
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.search.SearchBar as CouiSearchBar
import com.itos.coui.search.rememberCouiSearchBarState
import com.itos.coui.sheet.BottomSheet as CouiBottomSheet
import com.itos.coui.sheet.CouiSheetButton
import com.itos.coui.sheet.rememberCouiSheetSurfaceBackdrop
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text as CouiText
import com.itos.coui.theme.CouiTheme
import me.weishu.kernelsu.R
import me.weishu.kernelsu.ui.component.coui.CouiItemEdges
import me.weishu.kernelsu.ui.component.coui.couiGroupItemEdges

@Composable
fun <T> MultiSelectDialogCoui(
    title: String,
    subtitle: String?,
    items: List<T>,
    selectedItems: Set<T>,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String?,
    maxSelection: Int = Int.MAX_VALUE,
    onSelectionChange: (Set<T>) -> Unit,
    onDismiss: () -> Unit,
    visible: MutableState<Boolean>,
) {
    CouiBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        nestedScrollEnabled = true,
        scrollableContent = false,
        titleContent = { CouiText(text = title, kind = CouiTextKind.SheetTitle) },
        leadingButton = CouiSheetButton(
            onClick = onDismiss,
            label = stringResource(R.string.close),
            enabled = visible.value,
        ),
    ) {
        MultiSelectContent(
            subtitle = subtitle,
            items = items,
            selectedItems = selectedItems,
            itemTitle = itemTitle,
            itemSubtitle = itemSubtitle,
            maxSelection = maxSelection,
            onSelectionChange = onSelectionChange,
            onDismiss = onDismiss,
            visible = visible.value,
        )
    }
}

@Composable
private fun <T> MultiSelectContent(
    subtitle: String?,
    items: List<T>,
    selectedItems: Set<T>,
    itemTitle: (T) -> String,
    itemSubtitle: (T) -> String?,
    maxSelection: Int,
    onSelectionChange: (Set<T>) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredItems = remember(items, searchQuery) {
        if (searchQuery.isBlank()) {
            items
        } else {
            items.filter { item ->
                itemTitle(item).contains(searchQuery, ignoreCase = true) ||
                    itemSubtitle(item)?.contains(searchQuery, ignoreCase = true) == true
            }
        }
    }
    val updateSelection: (T, Boolean) -> Unit = { item, isChecked ->
        val newSelection = selectedItems.toMutableSet()
        if (isChecked && newSelection.size < maxSelection) {
            newSelection.add(item)
        } else if (!isChecked) {
            newSelection.remove(item)
        }
        onSelectionChange(newSelection)
    }

    var searchExpanded by remember { mutableStateOf(false) }
    val dark = CouiTheme.isDark
    val scroll = rememberScrollState()
    Column(modifier = Modifier.fillMaxWidth()) {
        if (subtitle != null) {
            CouiText(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                text = subtitle,
                kind = CouiTextKind.ItemSummary,
                color = CouiTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        CouiSearchBar(
            state = rememberCouiSearchBarState(searchExpanded),
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onExpandedChange = { expanded ->
                searchExpanded = expanded
                if (!expanded) searchQuery = ""
            },
            placeholder = stringResource(android.R.string.search_go),
            cancelText = stringResource(android.R.string.cancel),
            clearDescription = stringResource(R.string.close),
            backdrop = rememberCouiSheetSurfaceBackdrop(),
            enabled = visible,
        )
        CouiGroup(
            modifier = Modifier
                .weight(1f, fill = false)
                .couiVerticalScroll(scroll, enabled = visible)
                .padding(bottom = 24.dp),
        ) {
            filteredItems.forEachIndexed { index, item ->
                key(item) {
                    if (index > 0) CouiDivider()
                    val checked = item in selectedItems
                    val interaction = remember { MutableInteractionSource() }
                    val summary = itemSubtitle(item)
                    val edges: CouiItemEdges = couiGroupItemEdges(index == 0, index == filteredItems.lastIndex)
                    CouiItem(
                        modifier = edges.applyMinHeight(Modifier)
                            .couiButtonFeedback(dark, interaction, visible, list = true)
                            .toggleable(checked, interaction, null, visible, Role.Checkbox) {
                                updateSelection(item, it)
                            },
                        contentPadding = edges.contentPadding,
                        title = { CouiText(text = itemTitle(item), kind = CouiTextKind.ItemTitle) },
                        summary = summary?.let { { CouiText(text = it, kind = CouiTextKind.ItemSummary) } },
                        trailing = { CouiCheckbox(checked = checked, enabled = visible) },
                    )
                }
            }
        }
    }
}
