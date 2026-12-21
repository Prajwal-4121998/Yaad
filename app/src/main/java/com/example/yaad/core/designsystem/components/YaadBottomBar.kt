package com.example.yaad.core.designsystem.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assistant
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Assistant
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.yaad.R
import com.example.yaad.core.designsystem.theme.Dimens
import com.example.yaad.core.designsystem.theme.YaadTheme

enum class YaadTab {
    NOTES,
    SEARCH,
    ASK,
    ASSISTANT,
    TALK
}

@Composable
fun YaadBottomBar(
    selectedTab: YaadTab,
    onTabSelected: (YaadTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = Dimens.contentMaxWidth),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = Dimens.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = Dimens.sm, vertical = 6.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            YaadTabItem(
                isSelected = selectedTab == YaadTab.NOTES,
                onClick = { onTabSelected(YaadTab.NOTES) },
                label = stringResource(R.string.tab_notes),
                selectedIcon = Icons.Filled.Description,
                unselectedIcon = Icons.Outlined.Description,
                modifier = Modifier.weight(1f)
            )
            YaadTabItem(
                isSelected = selectedTab == YaadTab.SEARCH,
                onClick = { onTabSelected(YaadTab.SEARCH) },
                label = stringResource(R.string.tab_search),
                selectedIcon = Icons.Filled.Search,
                unselectedIcon = Icons.Outlined.Search,
                modifier = Modifier.weight(1f)
            )
            YaadTabItem(
                isSelected = selectedTab == YaadTab.ASK,
                onClick = { onTabSelected(YaadTab.ASK) },
                label = stringResource(R.string.tab_ask),
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                modifier = Modifier.weight(1f)
            )
            YaadTabItem(
                isSelected = selectedTab == YaadTab.ASSISTANT,
                onClick = { onTabSelected(YaadTab.ASSISTANT) },
                label = stringResource(R.string.tab_assistant),
                selectedIcon = Icons.Filled.Assistant,
                unselectedIcon = Icons.Outlined.Assistant,
                modifier = Modifier.weight(1f)
            )
            YaadTabItem(
                isSelected = selectedTab == YaadTab.TALK,
                onClick = { onTabSelected(YaadTab.TALK) },
                label = stringResource(R.string.tab_talk),
                selectedIcon = Icons.Filled.Mic,
                unselectedIcon = Icons.Outlined.Mic,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun YaadTabItem(
    isSelected: Boolean,
    onClick: () -> Unit,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = Dimens.minTouchTarget)
            .clip(CircleShape)
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.xs, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(32.dp)
                .clip(CircleShape)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(Dimens.iconSizeMd)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(device = "spec:width=390dp,height=915dp", name = "Notes Light")
@Preview(device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Notes Dark")
@Composable
private fun YaadBottomBarNotesPreview() {
    YaadTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            YaadBottomBar(
                selectedTab = YaadTab.NOTES,
                onTabSelected = {}
            )
        }
    }
}

@Preview(device = "spec:width=390dp,height=915dp", name = "Search Light")
@Preview(device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Search Dark")
@Composable
private fun YaadBottomBarSearchPreview() {
    YaadTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            YaadBottomBar(
                selectedTab = YaadTab.SEARCH,
                onTabSelected = {}
            )
        }
    }
}

@Preview(device = "spec:width=390dp,height=915dp", name = "Ask Light")
@Preview(device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Ask Dark")
@Composable
private fun YaadBottomBarAskPreview() {
    YaadTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            YaadBottomBar(
                selectedTab = YaadTab.ASK,
                onTabSelected = {}
            )
        }
    }
}

@Preview(device = "spec:width=390dp,height=915dp", name = "Assistant Light")
@Preview(device = "spec:width=390dp,height=915dp", uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Assistant Dark")
@Composable
private fun YaadBottomBarAssistantPreview() {
    YaadTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            YaadBottomBar(
                selectedTab = YaadTab.ASSISTANT,
                onTabSelected = {}
            )
        }
    }
}
