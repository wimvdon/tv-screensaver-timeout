package to.wim.screensavertimeout.ui.theme

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import to.wim.screensavertimeout.logic.TilePosition

/** Tones and shapes of this app's look (docs/design.md). */
object Look {
    /** The tone of tiles and the header card, one step above the background. */
    val Tile = Color(0xFF211F26)

    /** The outer corners of a group of tiles; also a tile that has the remote's focus. */
    val GroupCorner = 20.dp

    /** The corners between two tiles of the same group. */
    val InnerCorner = 4.dp

    /** The gap between two tiles of the same group. */
    val TileGap = 2.dp

    val Card = RoundedCornerShape(28.dp)
    val Pill = RoundedCornerShape(36.dp)

    /** How much an item grows when the remote's focus is on it. */
    const val FOCUS_SCALE = 1.03f
}

private fun tileShape(position: TilePosition): Shape {
    val top = if (position == TilePosition.Only || position == TilePosition.First) Look.GroupCorner else Look.InnerCorner
    val bottom = if (position == TilePosition.Only || position == TilePosition.Last) Look.GroupCorner else Look.InnerCorner
    return RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)
}

/**
 * One tile of a group. The remote's focus is the one accent: the focused tile takes the primary
 * colour, becomes fully round and grows a little. [trailing] is told whether the tile has the
 * focus, so a radio button can follow the tile's colours.
 */
@Composable
fun GroupTile(
    position: TilePosition,
    onClick: () -> Unit,
    headline: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    supporting: (@Composable () -> Unit)? = null,
    leading: (@Composable BoxScope.() -> Unit)? = null,
    trailing: (@Composable (focused: Boolean) -> Unit)? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    val round = RoundedCornerShape(Look.GroupCorner)
    val shape = tileShape(position)
    ListItem(
        selected = selected,
        onClick = onClick,
        headlineContent = headline,
        supportingContent = supporting,
        leadingContent = leading,
        trailingContent = trailing?.let { content -> { content(focused) } },
        modifier = modifier,
        interactionSource = interactions,
        shape =
            ListItemDefaults.shape(
                shape = shape,
                focusedShape = round,
                pressedShape = round,
                selectedShape = shape,
                focusedSelectedShape = round,
                pressedSelectedShape = round,
            ),
        colors =
            ListItemDefaults.colors(
                containerColor = Look.Tile,
                contentColor = scheme.onSurface,
                focusedContainerColor = scheme.primary,
                focusedContentColor = scheme.onPrimary,
                pressedContainerColor = scheme.primary,
                pressedContentColor = scheme.onPrimary,
                selectedContainerColor = Look.Tile,
                selectedContentColor = scheme.onSurface,
                focusedSelectedContainerColor = scheme.primary,
                focusedSelectedContentColor = scheme.onPrimary,
                pressedSelectedContainerColor = scheme.primary,
                pressedSelectedContentColor = scheme.onPrimary,
            ),
        scale =
            ListItemDefaults.scale(
                focusedScale = Look.FOCUS_SCALE,
                focusedSelectedScale = Look.FOCUS_SCALE,
            ),
    )
}
