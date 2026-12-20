package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AiFriend
import com.example.data.ChatGroup
import com.example.data.ChatMessage
import com.example.data.ReplyTarget
import com.example.data.RosChatConstants
import com.example.data.UiState
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.RosAvatar
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VectorCircleButton
import com.example.ui.components.dayKey
import com.example.ui.components.formatDaySeparator
import com.example.ui.components.formatMessageTime
import com.example.ui.theme.LocalChatSettings
import com.example.ui.theme.LocalRosChatPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatScreen(
    group: ChatGroup,
    currentUserId: String,
    profiles: List<UserProfile>,
    privateData: UserPrivateData?,
    messagesState: UiState<List<ChatMessage>>,
    replyTarget: ReplyTarget?,
    typingBot: AiFriend?,
    onBack: () -> Unit,
    onOpenGroupInfo: () -> Unit,
    onOpenProfile: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onTypingChanged: (Boolean) -> Unit,
    onSetReply: (ReplyTarget?) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onDeleteMessage: (ChatMessage) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onToggleTheme: () -> Unit,
    onToast: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val palette = LocalRosChatPalette.current
    val settings = LocalChatSettings.current
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val blocked = privateData?.blockedUsers?.keys ?: emptySet()
    val profileMap = remember(profiles) { profiles.associateBy { it.userId } }
    val isGroupAdmin = group.id != RosChatConstants.PUBLIC_GROUP_ID &&
        (group.ownerId == currentUserId || currentUserId in group.adminUids)

    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var composerText by remember { mutableStateOf("") }
    var emojiTrayOpen by remember { mutableStateOf(false) }
    var menuMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val listState = rememberLazyListState()
    val rawMessages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val visibleMessages = remember(rawMessages, blocked, searchQuery) {
        val q = searchQuery.trim().lowercase()
        rawMessages.filter { m ->
            m.senderId !in blocked &&
                (q.isEmpty() || m.text.lowercase().contains(q) || m.senderName.lowercase().contains(q))
        }
    }

    val nearBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible >= info.totalItemsCount - 3
        }
    }

    // Typing human peers
    val typingPeers = remember(profiles, group.id, currentUserId, blocked) {
        val now = System.currentTimeMillis()
        profiles.filter {
            it.userId != currentUserId &&
                it.userId !in blocked &&
                it.typingGroupId == group.id &&
                (now - (it.typingAt?.toDate()?.time ?: 0L)) < 6000L
        }
    }
    val onlineCount = remember(profiles, group.id) {
        profiles.count { it.activeGroupId == group.id }.coerceAtLeast(1)
    }

    LaunchedEffect(visibleMessages.size, typingBot) {
        if (visibleMessages.isNotEmpty() && (nearBottom && settings.autoscroll || visibleMessages.last().senderId == currentUserId)) {
            listState.animateScrollToItem(visibleMessages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.panel)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VectorCircleButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack,
                testTag = "chat_back_button"
            )
            Spacer(Modifier.width(4.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenGroupInfo)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("chat_group_title_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RosAvatar(name = group.name, emoji = group.emoji, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(palette.ink.copy(alpha = 0.7f))
                        )
                        Spacer(Modifier.width(6.dp))
                        val statusText = when {
                            typingBot != null -> "${typingBot.name} is typing…"
                            typingPeers.isNotEmpty() -> {
                                val first = typingPeers.first().name
                                if (typingPeers.size > 1) "$first and others are typing…" else "$first is typing…"
                            }
                            else -> {
                                val memberCount = group.memberUids.size
                                (if (memberCount > 0) "$memberCount members · " else "") + "$onlineCount online"
                            }
                        }
                        Text(
                            text = statusText,
                            fontSize = 11.5.sp,
                            color = palette.muted,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            VectorCircleButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search messages",
                onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) searchQuery = ""
                },
                testTag = "chat_search_toggle"
            )
            ThemeToggleButton(onToggle = onToggleTheme, testTag = "chat_theme_toggle")
        }

        HorizontalDivider(color = palette.line)

        // Collapsible search bar
        AnimatedVisibility(visible = searchOpen, enter = expandVertically(), exit = shrinkVertically()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.field)
                    .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (searchQuery.isEmpty()) {
                    Text("Search messages", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                    singleLine = true,
                    cursorBrush = SolidColor(palette.ink),
                    modifier = Modifier.fillMaxWidth().testTag("chat_search_input")
                )
            }
        }

        // Message list + optional dots/grid background
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (settings.bg == "dots" || settings.bg == "grid") {
                val dotColor = palette.line
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = if (settings.bg == "dots") 22.dp.toPx() else 28.dp.toPx()
                    if (settings.bg == "dots") {
                        var y = step / 2
                        while (y < size.height) {
                            var x = step / 2
                            while (x < size.width) {
                                drawCircle(dotColor, 1.6.dp.toPx(), Offset(x, y))
                                x += step
                            }
                            y += step
                        }
                    } else {
                        var x = 0f
                        while (x < size.width) {
                            drawLine(dotColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < size.height) {
                            drawLine(dotColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                            y += step
                        }
                    }
                }
            }

            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.ink)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                    Text(messagesState.message, color = palette.danger, textAlign = TextAlign.Center)
                }
                is UiState.Success -> {
                    if (visibleMessages.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(palette.mineBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = palette.mineInk,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching messages"
                                else "No messages yet. Say hello to start chatting!",
                                color = palette.muted,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(if (settings.density == "compact") 4.dp else 10.dp)
                        ) {
                            itemsIndexed(visibleMessages, key = { _, m -> m.id }) { idx, msg ->
                                val prev = visibleMessages.getOrNull(idx - 1)
                                val next = visibleMessages.getOrNull(idx + 1)
                                val msgMs = msg.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                                val prevMs = prev?.createdAt?.toDate()?.time ?: 0L
                                val nextMs = next?.createdAt?.toDate()?.time ?: 0L

                                val showDay = settings.dsep && searchQuery.isBlank() &&
                                    (prev == null || dayKey(msgMs) != dayKey(prevMs))
                                val isGroupedWithPrev = settings.grp && prev != null &&
                                    prev.senderId == msg.senderId && !showDay &&
                                    abs(msgMs - prevMs) < 120_000L
                                val isGroupedWithNext = settings.grp && next != null &&
                                    next.senderId == msg.senderId &&
                                    dayKey(msgMs) == dayKey(nextMs) &&
                                    abs(nextMs - msgMs) < 120_000L

                                Column {
                                    if (showDay) {
                                        Text(
                                            text = formatDaySeparator(msgMs),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.muted,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp)
                                        )
                                    }
                                    MessageBubbleRow(
                                        message = msg,
                                        mine = msg.senderId == currentUserId,
                                        isFirstInGroup = !isGroupedWithPrev,
                                        isTailInGroup = !isGroupedWithNext,
                                        isLatestMine = msg.senderId == currentUserId && idx == visibleMessages.indexOfLast { it.senderId == currentUserId },
                                        senderProfile = profileMap[msg.senderId],
                                        currentUserId = currentUserId,
                                        onAvatarClick = {
                                            if (msg.senderId != currentUserId) onOpenProfile(msg.senderId)
                                        },
                                        onDoubleTapHeart = {
                                            if (settings.dbl) {
                                                if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onToggleReaction(msg, "❤️")
                                            }
                                        },
                                        onLongPress = {
                                            if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuMessage = msg
                                        },
                                        onReactionChipClick = { emoji ->
                                            if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleReaction(msg, emoji)
                                        },
                                        onReplyQuoteClick = { replyId ->
                                            val targetIdx = visibleMessages.indexOfFirst { it.id == replyId }
                                            if (targetIdx >= 0) {
                                                scope.launch { listState.animateScrollToItem(targetIdx) }
                                            }
                                        }
                                    )
                                }
                            }

                            if (typingBot != null || typingPeers.isNotEmpty()) {
                                item(key = "typing_indicator") {
                                    TypingIndicatorRow(
                                        botFriend = typingBot,
                                        peerProfile = if (typingBot == null) typingPeers.firstOrNull() else null
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating scroll-to-bottom button
            androidx.compose.animation.AnimatedVisibility(
                visible = !nearBottom && visibleMessages.size > 6,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
                modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .shadow(10.dp, CircleShape)
                        .clip(CircleShape)
                        .background(palette.panel)
                        .border(1.dp, palette.line, CircleShape)
                        .clickable {
                            scope.launch {
                                if (visibleMessages.isNotEmpty()) listState.animateScrollToItem(visibleMessages.lastIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Scroll to latest", tint = palette.ink, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Emoji tray
        AnimatedVisibility(visible = emojiTrayOpen, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(palette.field)
                    .border(1.dp, palette.line, RoundedCornerShape(22.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RosChatConstants.TRAY_EMOJIS.forEach { emoji ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                composerText += emoji
                                onTypingChanged(true)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(emoji, fontSize = 22.sp)
                    }
                }
            }
        }

        // Reply bar
        AnimatedVisibility(visible = replyTarget != null) {
            if (replyTarget != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.field)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.width(3.dp).height(30.dp).background(palette.ink, RoundedCornerShape(2.dp)))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(replyTarget.senderName, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.ink)
                        Text(replyTarget.text, fontSize = 12.5.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onSetReply(null) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel reply", tint = palette.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { emojiTrayOpen = !emojiTrayOpen }
                    .testTag("emoji_tray_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(palette.field)
                        .border(1.dp, palette.line, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("😊", fontSize = 20.sp)
                }
            }

            Spacer(Modifier.width(6.dp))

            val hasText = composerText.isNotBlank()
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.field)
                    .border(1.dp, palette.line, RoundedCornerShape(24.dp))
                    .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 38.dp, max = 120.dp)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (composerText.isEmpty()) {
                        Text("Write a message", color = palette.muted, style = MaterialTheme.typography.bodyLarge)
                    }
                    BasicTextField(
                        value = composerText,
                        onValueChange = {
                            if (it.length <= 1000) {
                                composerText = it
                                onTypingChanged(it.isNotBlank())
                            }
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
                        cursorBrush = SolidColor(palette.ink),
                        keyboardOptions = KeyboardOptions(imeAction = if (settings.enter) ImeAction.Send else ImeAction.Default),
                        keyboardActions = KeyboardActions(onSend = {
                            if (composerText.isNotBlank()) {
                                val msg = composerText
                                composerText = ""
                                emojiTrayOpen = false
                                onSendMessage(msg)
                            }
                        }),
                        modifier = Modifier.fillMaxWidth().testTag("message_composer_input")
                    )
                }

                AnimatedVisibility(
                    visible = hasText,
                    enter = scaleIn(spring(dampingRatio = 0.55f, stiffness = 400f)) + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                val msg = composerText
                                composerText = ""
                                emojiTrayOpen = false
                                if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSendMessage(msg)
                            }
                            .testTag("send_message_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.mineBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Send",
                                tint = palette.mineInk,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Message context menu dialog
    val activeMenuMsg = menuMessage
    if (activeMenuMsg != null) {
        val isMine = activeMenuMsg.senderId == currentUserId
        val canDelete = isMine || activeMenuMsg.authorOwnerId == currentUserId || isGroupAdmin
        Dialog(onDismissRequest = { menuMessage = null }) {
            Column(
                modifier = Modifier.widthIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Quick reactions pill
                Row(
                    modifier = Modifier
                        .shadow(16.dp, RoundedCornerShape(28.dp))
                        .clip(RoundedCornerShape(28.dp))
                        .background(palette.panel)
                        .border(1.dp, palette.line, RoundedCornerShape(28.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RosChatConstants.QUICK_REACTIONS.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onToggleReaction(activeMenuMsg, emoji)
                                    menuMessage = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 23.sp)
                        }
                    }
                }

                // Actions sheet card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(16.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.panel)
                        .border(1.dp, palette.line, RoundedCornerShape(20.dp))
                ) {
                    MenuActionItem("Reply") {
                        onSetReply(ReplyTarget(activeMenuMsg.id, activeMenuMsg.senderName, activeMenuMsg.text.take(80)))
                        menuMessage = null
                    }
                    HorizontalDivider(color = palette.line)
                    MenuActionItem("Copy") {
                        clipboard.setText(AnnotatedString(activeMenuMsg.text))
                        onToast("Copied")
                        menuMessage = null
                    }
                    if (!isMine && !activeMenuMsg.senderIsBot) {
                        HorizontalDivider(color = palette.line)
                        MenuActionItem("Block user") {
                            onBlockUser(activeMenuMsg.senderId, activeMenuMsg.senderName)
                            menuMessage = null
                        }
                    }
                    if (canDelete) {
                        HorizontalDivider(color = palette.line)
                        MenuActionItem(if (isMine) "Unsend" else "Delete message", isDanger = true) {
                            onDeleteMessage(activeMenuMsg)
                            menuMessage = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuActionItem(label: String, isDanger: Boolean = false, onClick: () -> Unit) {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = if (isDanger) palette.danger else palette.ink,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun MessageBubbleRow(
    message: ChatMessage,
    mine: Boolean,
    isFirstInGroup: Boolean,
    isTailInGroup: Boolean,
    isLatestMine: Boolean,
    senderProfile: UserProfile?,
    currentUserId: String,
    onAvatarClick: () -> Unit,
    onDoubleTapHeart: () -> Unit,
    onLongPress: () -> Unit,
    onReactionChipClick: (String) -> Unit,
    onReplyQuoteClick: (String) -> Unit
) {
    val palette = LocalRosChatPalette.current
    val settings = LocalChatSettings.current
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val is24HourSystem = remember(context) { android.text.format.DateFormat.is24HourFormat(context) }
    val botFriend = if (message.senderIsBot) RosChatConstants.AI_BY_ID[message.senderId] else null

    var heartBurstTrigger by remember { mutableStateOf(0) }
    val heartScale = remember { Animatable(0f) }
    LaunchedEffect(heartBurstTrigger) {
        if (heartBurstTrigger > 0 && settings.motion == "full") {
            heartScale.snapTo(0.2f)
            heartScale.animateTo(1.4f, spring(dampingRatio = 0.45f, stiffness = 420f))
            delay(180L)
            heartScale.animateTo(0f, tween(260))
        }
    }

    val radius = settings.radius.dp
    val tailCorner = 6.dp
    val bubbleShape = RoundedCornerShape(
        topStart = radius,
        topEnd = radius,
        bottomStart = if (!mine && isTailInGroup) tailCorner else radius,
        bottomEnd = if (mine && isTailInGroup) tailCorner else radius
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!mine && settings.avatars) {
            if (isTailInGroup) {
                RosAvatar(
                    name = senderProfile?.name ?: message.senderName,
                    emoji = senderProfile?.emoji ?: "",
                    colorIndex = senderProfile?.color ?: -1,
                    botFriend = botFriend,
                    size = 30.dp,
                    modifier = Modifier.clickable(onClick = onAvatarClick)
                )
            } else {
                Spacer(Modifier.width(30.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier.widthIn(max = (settings.mw * 3.4f).dp),
            horizontalAlignment = if (mine) Alignment.End else Alignment.Start
        ) {
            if (!mine && settings.names && isFirstInGroup) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = senderProfile?.name ?: message.senderName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.muted
                    )
                    if (message.senderIsBot) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(palette.chip)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text("AI", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = palette.chipInk)
                        }
                    }
                }
            }

            Box {
                Column(
                    modifier = Modifier
                        .clip(bubbleShape)
                        .let { mod ->
                            if (mine) mod.background(palette.mineBrush)
                            else mod.background(palette.theirs)
                        }
                        .combinedClickable(
                            onClick = {},
                            onDoubleClick = {
                                heartBurstTrigger++
                                onDoubleTapHeart()
                            },
                            onLongClick = onLongPress
                        )
                        .padding(
                            horizontal = if (settings.density == "compact") 13.dp else 15.dp,
                            vertical = if (settings.density == "compact") 6.dp else 9.dp
                        )
                ) {
                    if (message.replyId.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .padding(bottom = 5.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onReplyQuoteClick(message.replyId) }
                                .padding(end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background((if (mine) palette.mineInk else palette.theirsInk).copy(alpha = 0.7f))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    message.replyName,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = (if (mine) palette.mineInk else palette.theirsInk).copy(alpha = 0.85f)
                                )
                                Text(
                                    message.replyText,
                                    fontSize = 11.5.sp,
                                    color = (if (mine) palette.mineInk else palette.theirsInk).copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    val inkColor = if (mine) palette.mineInk else palette.theirsInk
                    val linkAnnotated = remember(message.text, inkColor) {
                        val regex = Regex("https?://[^\\s<]+")
                        buildAnnotatedString {
                            var last = 0
                            for (match in regex.findAll(message.text)) {
                                append(message.text.substring(last, match.range.first))
                                val start = length
                                append(match.value)
                                addStyle(SpanStyle(textDecoration = TextDecoration.Underline, color = inkColor), start, length)
                                addStringAnnotation("URL", match.value, start, length)
                                last = match.range.last + 1
                            }
                            if (last < message.text.length) append(message.text.substring(last))
                        }
                    }

                    val hasLink = linkAnnotated.getStringAnnotations("URL", 0, linkAnnotated.length).isNotEmpty()
                    Text(
                        text = linkAnnotated,
                        color = inkColor,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = if (hasLink) {
                            Modifier.clickable {
                                val firstUrl = linkAnnotated.getStringAnnotations("URL", 0, linkAnnotated.length).firstOrNull()?.item
                                if (firstUrl != null) {
                                    try { uriHandler.openUri(firstUrl) } catch (_: Exception) {}
                                }
                            }
                        } else Modifier
                    )
                }

                if (heartScale.value > 0.01f) {
                    Text(
                        text = "❤️",
                        fontSize = 28.sp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-14).dp)
                            .scale(heartScale.value)
                    )
                }
            }

            // Reaction chips
            if (settings.rxs && message.reactions.isNotEmpty()) {
                val counts = message.reactions.values.groupingBy { it }.eachCount()
                val myEmoji = message.reactions[currentUserId]
                FlowRow(
                    modifier = Modifier.offset(y = (-6).dp).padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    counts.forEach { (emoji, count) ->
                        val isMe = myEmoji == emoji
                        Box(
                            modifier = Modifier
                                .shadow(2.dp, RoundedCornerShape(13.dp))
                                .clip(RoundedCornerShape(13.dp))
                                .background(palette.panel)
                                .border(1.dp, if (isMe) palette.ink else palette.line, RoundedCornerShape(13.dp))
                                .clickable { onReactionChipClick(emoji) }
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (count > 1) "$emoji $count" else emoji,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.ink
                            )
                        }
                    }
                }
            }

            if (isTailInGroup && (settings.time || isLatestMine)) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (settings.time) {
                        Text(
                            text = formatMessageTime(
                                epochMs = message.createdAt?.toDate()?.time ?: 0L,
                                clockSetting = settings.clock,
                                is24HourSystem = is24HourSystem
                            ),
                            fontSize = 11.sp,
                            color = palette.muted
                        )
                    }
                    if (isLatestMine) {
                        Text("Delivered", fontSize = 11.sp, color = palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun TypingIndicatorRow(botFriend: AiFriend?, peerProfile: UserProfile?) {
    val palette = LocalRosChatPalette.current
    val inf = rememberInfiniteTransition(label = "typing")
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
        RosAvatar(
            name = botFriend?.name ?: peerProfile?.name ?: "?",
            emoji = peerProfile?.emoji ?: "",
            colorIndex = peerProfile?.color ?: -1,
            botFriend = botFriend,
            size = 30.dp
        )
        Spacer(Modifier.width(8.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 6.dp))
                .background(palette.theirs)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            repeat(3) { i ->
                val yOff by inf.animateFloat(
                    initialValue = 0f,
                    targetValue = -4f,
                    animationSpec = infiniteRepeatable(
                        tween(550, delayMillis = i * 150),
                        RepeatMode.Reverse
                    ),
                    label = "dot$i"
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer { translationY = yOff.dp.toPx() }
                        .clip(CircleShape)
                        .background(palette.muted)
                )
            }
        }
    }
}
