package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.StatusStory
import com.example.data.UiState
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.RosAvatar
import com.example.ui.components.TabHeader
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AVATAR_GRADIENTS
import com.example.ui.theme.LocalRosChatPalette

@Composable
fun StatusTab(
    currentUserId: String,
    myProfile: UserProfile?,
    profiles: List<UserProfile>,
    statusesState: UiState<List<StatusStory>>,
    privateData: UserPrivateData?,
    onNewStatus: () -> Unit,
    onViewStories: (List<StatusStory>) -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val blocked = privateData?.blockedUsers?.keys ?: emptySet()
    val seenMap = privateData?.seenStatusMap ?: emptyMap()
    val profileMap = remember(profiles) { profiles.associateBy { it.userId } }

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(
            title = "Status",
            trailing = { ThemeToggleButton(onToggle = onToggleTheme, testTag = "status_theme_toggle") }
        )

        when (statusesState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.ink)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(statusesState.message, color = palette.danger)
            }
            is UiState.Success -> {
                val grouped = statusesState.data.groupBy { it.userId }
                val myStories = grouped[currentUserId] ?: emptyList()
                val others = grouped.entries
                    .filter { it.key != currentUserId && it.key !in blocked }
                    .sortedByDescending { e -> e.value.maxOfOrNull { it.createdAt?.toDate()?.time ?: 0L } ?: 0L }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 128.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (myStories.isNotEmpty()) onViewStories(myStories) else onNewStatus()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                                .testTag("my_status_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(if (myStories.isNotEmpty()) palette.mineBrush else Brush.linearGradient(listOf(palette.chip, palette.chip)))
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RosAvatar(
                                        name = myProfile?.name ?: "You",
                                        emoji = myProfile?.emoji ?: "",
                                        colorIndex = myProfile?.color ?: 0,
                                        size = 54.dp,
                                        borderColor = palette.panel,
                                        borderWidth = 3.dp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(palette.mineBrush)
                                        .border(2.dp, palette.panel, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = palette.mineInk,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("My status", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.ink)
                                Text(
                                    if (myStories.isNotEmpty()) "Tap to view (${myStories.size})" else "Tap to add a status",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted
                                )
                            }
                            if (myStories.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.mineBrush)
                                        .clickable(onClick = onNewStatus)
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                        .testTag("add_status_button")
                                ) {
                                    Text("Add", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
                                }
                            }
                        }
                    }

                    if (others.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No updates yet", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.ink)
                                Spacer(Modifier.height(4.dp))
                                Text("Statuses disappear after 24 hours.", style = MaterialTheme.typography.bodyMedium, color = palette.muted, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        items(others, key = { it.key }) { (uid, list) ->
                            val latest = list.last()
                            val latestMs = latest.createdAt?.toDate()?.time ?: 0L
                            val seen = (seenMap[uid] ?: 0L) >= latestMs
                            val prof = profileMap[uid]
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onViewStories(list) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape)
                                        .background(if (seen) Brush.linearGradient(listOf(palette.chip, palette.chip)) else palette.mineBrush)
                                        .padding(3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    RosAvatar(
                                        name = prof?.name ?: latest.authorName,
                                        emoji = prof?.emoji ?: latest.authorEmoji,
                                        colorIndex = prof?.color ?: latest.authorColor,
                                        size = 54.dp,
                                        borderColor = palette.panel,
                                        borderWidth = 3.dp
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(prof?.name ?: latest.authorName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = palette.ink)
                                    Text(formatRelativeTime(latestMs), style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusViewerOverlay(
    stories: List<StatusStory>,
    currentUserId: String,
    seenMap: Map<String, Long>,
    onMarkSeen: (String, Long) -> Unit,
    onDelete: (String) -> Unit,
    onClose: () -> Unit
) {
    if (stories.isEmpty()) return
    val startIdx = remember(stories) {
        val lastSeen = seenMap[stories.first().userId] ?: 0L
        val idx = stories.indexOfFirst { (it.createdAt?.toDate()?.time ?: 0L) > lastSeen }
        if (idx >= 0) idx else 0
    }
    var index by remember(stories) { mutableIntStateOf(startIdx) }
    var paused by remember { mutableStateOf(false) }
    val current = stories.getOrNull(index) ?: run {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val progress = remember(index, stories) { Animatable(0f) }

    LaunchedEffect(index, current.id, paused) {
        val ms = current.createdAt?.toDate()?.time ?: System.currentTimeMillis()
        onMarkSeen(current.userId, ms)
        if (paused) return@LaunchedEffect
        val remaining = ((1f - progress.value) * 5000f).toInt().coerceAtLeast(100)
        progress.animateTo(1f, tween(remaining, easing = LinearEasing))
        if (index + 1 < stories.size) index++ else onClose()
    }

    val grad = AVATAR_GRADIENTS[current.colorIndex.coerceIn(0, AVATAR_GRADIENTS.lastIndex)]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(grad))
            .pointerInput(index, stories.size) {
                detectTapGestures(
                    onPress = {
                        paused = true
                        tryAwaitRelease()
                        paused = false
                    },
                    onTap = { offset ->
                        if (offset.x < size.width * 0.33f) {
                            if (index > 0) index--
                        } else {
                            if (index + 1 < stories.size) index++ else onClose()
                        }
                    }
                )
            }
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Progress bars
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                stories.forEachIndexed { i, _ ->
                    val frac = when {
                        i < index -> 1f
                        i == index -> progress.value
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.32f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .background(Color.White)
                        )
                    }
                }
            }

            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RosAvatar(
                    name = current.authorName,
                    emoji = current.authorEmoji,
                    colorIndex = current.authorColor,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = current.authorName,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = formatRelativeTime(current.createdAt?.toDate()?.time ?: 0L),
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                }
                if (current.userId == currentUserId) {
                    IconButton(onClick = {
                        onDelete(current.id)
                        if (stories.size <= 1) onClose()
                    }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete status", tint = Color.White)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_status_viewer")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close status", tint = Color.White)
                }
            }

            // Story Text
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = current.text,
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
