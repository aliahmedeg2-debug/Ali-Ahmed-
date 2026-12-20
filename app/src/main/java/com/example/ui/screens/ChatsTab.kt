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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatGroup
import com.example.data.RosChatConstants
import com.example.data.UiState
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.CircleIconButton
import com.example.ui.components.RosAvatar
import com.example.ui.components.TabHeader
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VectorCircleButton
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalRosChatPalette

@Composable
fun ChatsTab(
    currentUserId: String,
    myProfile: UserProfile?,
    groupsState: UiState<List<ChatGroup>>,
    privateData: UserPrivateData?,
    onOpenGroup: (ChatGroup) -> Unit,
    onNewGroup: () -> Unit,
    onOpenMe: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val pinned = privateData?.pinnedGroupIds ?: emptyList()
    val muted = privateData?.mutedGroupIds ?: emptyList()
    val lastRead = privateData?.lastReadMap ?: emptyMap()

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(
            title = "Chats",
            leading = {
                CircleIconButton(
                    onClick = onOpenMe,
                    contentDescription = "My profile",
                    testTag = "my_avatar_button"
                ) {
                    RosAvatar(
                        name = myProfile?.name ?: "You",
                        emoji = myProfile?.emoji ?: "",
                        colorIndex = myProfile?.color ?: 0,
                        size = 34.dp
                    )
                }
            },
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton(onToggle = onToggleTheme, testTag = "chats_theme_toggle")
                    Spacer(Modifier.width(2.dp))
                    VectorCircleButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New group",
                        onClick = onNewGroup,
                        testTag = "new_group_header_button"
                    )
                }
            }
        )

        when (groupsState) {
            is UiState.Loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = palette.ink)
            }
            is UiState.Error -> Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(groupsState.message, color = palette.danger, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                val myGroups = groupsState.data
                    .filter { it.id == RosChatConstants.PUBLIC_GROUP_ID || currentUserId in it.memberUids }
                    .sortedWith(
                        compareByDescending<ChatGroup> { it.id in pinned }
                            .thenByDescending { it.lastMessageAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                    )

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(myGroups, key = { it.id }) { group ->
                        val isPinned = group.id in pinned
                        val isMuted = group.id in muted
                        val lastMs = group.lastMessageAt?.toDate()?.time ?: 0L
                        val hasUnread = !isMuted &&
                            lastMs > (lastRead[group.id] ?: 0L) &&
                            group.lastMessageSenderId.isNotEmpty() &&
                            group.lastMessageSenderId != currentUserId

                        ChatListRow(
                            group = group,
                            isPinned = isPinned,
                            isMuted = isMuted,
                            hasUnread = hasUnread,
                            currentUserId = currentUserId,
                            onClick = { onOpenGroup(group) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatListRow(
    group: ChatGroup,
    isPinned: Boolean,
    isMuted: Boolean,
    hasUnread: Boolean,
    currentUserId: String,
    onClick: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val previewText = if (group.lastMessageText.isBlank()) {
        "No messages yet"
    } else {
        val who = if (group.lastMessageSenderId == currentUserId) "You" else group.lastMessageSender.ifBlank { "Someone" }
        "$who: ${group.lastMessageText}"
    }
    val timeText = formatRelativeTime(group.lastMessageAt?.toDate()?.time ?: 0L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("chat_item_${group.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RosAvatar(
            name = group.name,
            emoji = group.emoji,
            colorIndex = -1,
            size = 54.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = (if (isPinned) "📌 " else "") + group.name + (if (isMuted) " 🔕" else ""),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (timeText.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = timeText,
                        fontSize = 12.sp,
                        color = palette.muted
                    )
                }
            }
            Text(
                text = previewText,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasUnread) {
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(palette.mineBrush)
            )
        }
    }
}
