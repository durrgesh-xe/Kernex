package ai.antigem.ui.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.antigem.R
import ai.antigem.design.M3GroupedColumn
import ai.antigem.design.M3IconBadge
import ai.antigem.design.M3Segment
import ai.antigem.ui.components.bouncyVerticalScroll

/**
 * One row of a settings list: an Expressive icon badge, the title, an optional short value on the right
 * (with a status dot when [valueColor] is set) and a chevron.
 */
class SettingsRowItem(
    val icon: Int,
    val tint: Color,
    val title: String,
    val value: String? = null,
    val valueColor: Color? = null,
    val onClick: () -> Unit
)

/** A page of settings rows: Material 3 Expressive segmented groups; empty groups are skipped. */
@Composable
fun SettingsRowList(
    groups: List<List<SettingsRowItem>>,
    cardBg: Color,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    header: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxSize()
            .bouncyVerticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        header?.invoke()
        groups.filter { it.isNotEmpty() }.forEach { SettingsRowGroup(it, cardBg) }
    }
}

/** Rows in one Material 3 Expressive segmented group (2dp spacing, 24dp outer / 6dp inner corners). */
@Composable
fun SettingsRowGroup(items: List<SettingsRowItem>, cardBg: Color) {
    M3GroupedColumn(itemSpacing = 2.dp) {
        items.forEach { item ->
            segment { pos ->
                M3Segment(
                    position = pos,
                    offFill = cardBg,
                    onClick = item.onClick,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    SettingsRowContent(item)
                }
            }
        }
    }
}

@Composable
private fun SettingsRowContent(item: SettingsRowItem) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        M3IconBadge(
            iconRes = item.icon,
            size = 38.dp,
            iconSize = 19.dp,
            tint = item.tint,
            containerColor = item.tint.copy(alpha = 0.14f)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            item.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = onSurface,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        if (!item.value.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            if (item.valueColor != null) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(item.valueColor))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                item.value, fontSize = 12.5.sp, color = onSurface.copy(alpha = 0.55f),
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 150.dp)
            )
        }
        Icon(
            painterResource(R.drawable.sicon_chevron_right), null,
            tint = onSurface.copy(alpha = 0.35f), modifier = Modifier.padding(start = 4.dp).size(20.dp)
        )
    }
}
