package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatGroup
import com.example.data.RosChatConstants
import com.example.data.UiState
import com.example.ui.components.RosAvatar
import com.example.ui.components.TabHeader
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalRosChatPalette

@Composable
fun GroupsTab(
    currentUserId: String,
    groupsState: UiState<List<ChatGroup>>,
    onOpenGroup: (ChatGroup) -> Unit,
    onNewGroup: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalRosChatPalette.current

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(
            title = "Groups",
            trailing = { ThemeToggleButton(onToggle = onToggleTheme, testTag = "groups_theme_toggle") }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.mineBrush)
                        .clickable(onClick = onNewGroup)
                        .testTag("create_group_cta_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "New group",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.mineInk
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            when (groupsState) {
                is UiState.Loading -> item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.ink)
                    }
                }
                is UiState.Error -> item {
                    Text(groupsState.message, color = palette.danger, modifier = Modifier.padding(16.dp))
                }
                is UiState.Success -> {
                    val customGroups = groupsState.data
                        .filter { it.id != RosChatConstants.PUBLIC_GROUP_ID }
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }

                    if (customGroups.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No groups yet",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Create the first group and invite people to join.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(customGroups, key = { it.id }) { group ->
                            val joined = currentUserId in group.memberUids
                            val count = group.memberUids.size
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenGroup(group) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                                    .testTag("group_row_${group.id}"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RosAvatar(name = group.name, emoji = group.emoji, size = 54.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (count == 1) "1 member" else "$count members",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.muted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.chip)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (joined) "Joined" else "Join",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.chipInk
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
