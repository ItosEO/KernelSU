package me.weishu.kernelsu.ui.component.coui

import androidx.compose.foundation.background
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itos.coui.layout.Item
import com.itos.coui.shape.CouiShape

private val couiListItemShape = CouiShape(12.dp)

@Composable
fun ManagerPlainListItem(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = ListItemDefaults.colors(),
    content: @Composable () -> Unit,
) {
    val edges = LocalCouiItemEdges.current
    Item(
        modifier = edges.applyMinHeight(modifier.clip(couiListItemShape).background(colors.containerColor)),
        contentPadding = edges.contentPadding,
        icon = leadingContent?.let { icon ->
            { CompositionLocalProvider(LocalContentColor provides colors.leadingContentColor, content = icon) }
        },
        iconSize = Dp.Unspecified,
        summary = supportingContent?.let { summary ->
            {
                CompositionLocalProvider(LocalContentColor provides colors.supportingContentColor) {
                    ProvideTextStyle(MaterialTheme.typography.bodyMedium, content = summary)
                }
            }
        },
        trailing = {
            CompositionLocalProvider(LocalContentColor provides colors.trailingContentColor) {
                trailingContent?.invoke()
            }
        },
        onClick = onClick,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge, content = content)
        }
    }
}
