package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StatusStory
import com.example.data.UiState
import com.example.ui.auth.signOutUser
import com.example.ui.components.AmbientFloatingBubbles
import com.example.ui.components.CosmicThemeOverlay
import com.example.ui.components.LiquidGlassTabBar
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ChatsTab
import com.example.ui.screens.GroupsTab
import com.example.ui.screens.MeTab
import com.example.ui.screens.StatusTab
import com.example.ui.screens.StatusViewerOverlay
import com.example.ui.sheets.EditProfileSheet
import com.example.ui.sheets.GroupInfoSheet
import com.example.ui.sheets.NewGroupSheet
import com.example.ui.sheets.NewStatusSheet
import com.example.ui.sheets.SettingsSheet
import com.example.ui.sheets.ViewProfileSheet
import com.example.ui.theme.LocalChatSettings
import com.example.ui.theme.LocalRosChatPalette

@Composable
fun RosChatApp(
    viewModel: ChatViewModel,
    onSignedOut: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val settings = LocalChatSettings.current
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val privateData by viewModel.privateData.collectAsStateWithLifecycle()
    val profilesState by viewModel.profilesState.collectAsStateWithLifecycle()
    val groupsState by viewModel.groupsState.collectAsStateWithLifecycle()
    val statusesState by viewModel.statusesState.collectAsStateWithLifecycle()
    val activeGroupId by viewModel.activeGroupId.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val replyTarget by viewModel.replyTarget.collectAsStateWithLifecycle()
    val typingBot by viewModel.typingBot.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val profiles = (profilesState as? UiState.Success)?.data ?: emptyList()
    val groups = (groupsState as? UiState.Success)?.data ?: emptyList()
    val myProfile = remember(profiles, viewModel.currentUserId) {
        profiles.firstOrNull { it.userId == viewModel.currentUserId }
    }
    val activeGroup = remember(groups, activeGroupId) {
        activeGroupId?.let { id -> groups.firstOrNull { it.id == id } }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewGroupSheet by remember { mutableStateOf(false) }
    var showGroupInfoSheet by remember { mutableStateOf(false) }
    var showNewStatusSheet by remember { mutableStateOf(false) }
    var showEditProfileSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var viewedProfileUserId by remember { mutableStateOf<String?>(null) }
    var viewerStories by remember { mutableStateOf<List<StatusStory>?>(null) }
    var pendingCosmicDark by remember { mutableStateOf<Boolean?>(null) }
    var pendingThemeMode by remember { mutableStateOf<String?>(null) }

    val triggerThemeToggle: () -> Unit = {
        val nextDark = !palette.isDark
        pendingThemeMode = if (nextDark) "dark" else "light"
        pendingCosmicDark = nextDark
    }

    val requestThemeMode: (String) -> Unit = { mode ->
        val currentDark = palette.isDark
        val nextDark = when (mode) {
            "dark" -> true
            "light" -> false
            else -> systemDark
        }
        if (nextDark != currentDark) {
            pendingThemeMode = mode
            pendingCosmicDark = nextDark
        } else {
            viewModel.updateSettings { it.copy(theme = mode) }
        }
    }

    // Back handler for story viewer and non-home tabs when chat screen isn't active
    if (viewerStories != null) {
        BackHandler { viewerStories = null }
    } else if (activeGroup == null && selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
    ) {
        AmbientFloatingBubbles(enabled = settings.ambient && settings.motion != "off")

        // Adaptive max-width centered frame on tablets/foldables, edge-to-edge on phones
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.Center)
                .statusBarsPadding()
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (settings.motion == "off") {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val dir = if (targetState > initialState) 1 else -1
                        (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 10 * dir }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { -it / 10 * dir })
                    }
                },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> ChatsTab(
                        currentUserId = viewModel.currentUserId,
                        myProfile = myProfile,
                        groupsState = groupsState,
                        privateData = privateData,
                        onOpenGroup = { viewModel.openGroup(it) },
                        onNewGroup = { showNewGroupSheet = true },
                        onOpenMe = { selectedTab = 3 },
                        onToggleTheme = triggerThemeToggle
                    )
                    1 -> GroupsTab(
                        currentUserId = viewModel.currentUserId,
                        groupsState = groupsState,
                        onOpenGroup = { viewModel.openGroup(it) },
                        onNewGroup = { showNewGroupSheet = true },
                        onToggleTheme = triggerThemeToggle
                    )
                    2 -> StatusTab(
                        currentUserId = viewModel.currentUserId,
                        myProfile = myProfile,
                        profiles = profiles,
                        statusesState = statusesState,
                        privateData = privateData,
                        onNewStatus = { showNewStatusSheet = true },
                        onViewStories = { viewerStories = it },
                        onToggleTheme = triggerThemeToggle
                    )
                    else -> MeTab(
                        currentUserId = viewModel.currentUserId,
                        profile = myProfile,
                        privateData = privateData,
                        groups = groups,
                        onEditProfile = { showEditProfileSheet = true },
                        onOpenSettings = { showSettingsSheet = true },
                        onToggleTheme = triggerThemeToggle
                    )
                }
            }
        }

        // Floating liquid-glass bottom tab bar (hidden when inside a chat or story viewer)
        LiquidGlassTabBar(
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            visible = activeGroup == null && viewerStories == null,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Slide-in active chat conversation
        AnimatedVisibility(
            visible = activeGroup != null,
            enter = slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 360f)) { it } + fadeIn(tween(180)),
            exit = slideOutHorizontally(tween(240)) { it } + fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            activeGroup?.let { group ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.bg),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        ChatScreen(
                        group = group,
                        currentUserId = viewModel.currentUserId,
                        profiles = profiles,
                        privateData = privateData,
                        messagesState = messagesState,
                        replyTarget = replyTarget,
                        typingBot = typingBot,
                        onBack = { viewModel.closeGroup() },
                        onOpenGroupInfo = { showGroupInfoSheet = true },
                        onOpenProfile = { viewedProfileUserId = it },
                        onSendMessage = { viewModel.sendMessage(it) },
                        onTypingChanged = { viewModel.onComposerTyping(it) },
                        onSetReply = { viewModel.setReplyTarget(it) },
                        onToggleReaction = { msg, emoji -> viewModel.toggleReaction(msg, emoji) },
                        onDeleteMessage = { viewModel.deleteMessage(it) },
                        onBlockUser = { uid, name -> viewModel.blockUser(uid, name) },
                        onToggleTheme = triggerThemeToggle,
                        onToast = { viewModel.showToast(it) }
                    )
                    }
                }
            }
        }

        // Full-screen 24h status viewer
        viewerStories?.let { stories ->
            StatusViewerOverlay(
                stories = stories,
                currentUserId = viewModel.currentUserId,
                seenMap = privateData?.seenStatusMap ?: emptyMap(),
                onMarkSeen = { authorUid, createdMs -> viewModel.markStatusSeen(authorUid, createdMs) },
                onDelete = { statusId ->
                    viewModel.deleteStatus(statusId)
                    viewerStories = stories.filterNot { it.id == statusId }.takeIf { it.isNotEmpty() }
                },
                onClose = { viewerStories = null }
            )
        }

        // Floating toast notification pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically(spring(dampingRatio = 0.7f, stiffness = 360f)) { -it } + fadeIn(tween(150)),
            exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .shadow(14.dp, RoundedCornerShape(99.dp))
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.ink)
                    .border(1.dp, palette.panel.copy(alpha = 0.14f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = toastMessage.orEmpty(),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.panel
                )
            }
        }

        // Cosmic light/dark theme transition overlay
        CosmicThemeOverlay(
            targetDark = pendingCosmicDark,
            motion = settings.motion,
            perf = settings.perf,
            cosmicEnabled = settings.cosmic,
            onSwapTheme = { isDark ->
                val mode = pendingThemeMode ?: if (isDark) "dark" else "light"
                viewModel.updateSettings { it.copy(theme = mode) }
            },
            onFinished = {
                pendingCosmicDark = null
                pendingThemeMode = null
            }
        )
    }

    // Bottom sheets
    if (showNewGroupSheet) {
        NewGroupSheet(
            onDismiss = { showNewGroupSheet = false },
            onCreate = { name, emoji ->
                viewModel.createGroup(name, emoji) { created ->
                    showNewGroupSheet = false
                    viewModel.openGroup(created)
                }
            }
        )
    }

    if (showGroupInfoSheet && activeGroup != null) {
        GroupInfoSheet(
            group = activeGroup,
            currentUserId = viewModel.currentUserId,
            profiles = profiles,
            privateData = privateData,
            onDismiss = { showGroupInfoSheet = false },
            onTogglePin = { viewModel.togglePin(activeGroup.id) },
            onToggleMute = { viewModel.toggleMute(activeGroup.id) },
            onViewProfile = { uid ->
                showGroupInfoSheet = false
                viewedProfileUserId = uid
            },
            onToggleAdmin = { uid -> viewModel.toggleAdmin(activeGroup, uid) },
            onRemoveMember = { uid -> viewModel.removeMember(activeGroup, uid) },
            onToggleBlock = { uid, name, isBlocked ->
                if (isBlocked) viewModel.unblockUser(uid) else viewModel.blockUser(uid, name)
            },
            onLeaveGroup = {
                showGroupInfoSheet = false
                viewModel.leaveGroup(activeGroup)
            },
            onDeleteGroup = {
                showGroupInfoSheet = false
                viewModel.deleteGroup(activeGroup)
            }
        )
    }

    if (showNewStatusSheet) {
        NewStatusSheet(
            onDismiss = { showNewStatusSheet = false },
            onShare = { text, colorIndex ->
                viewModel.createStatus(text, colorIndex) {
                    showNewStatusSheet = false
                }
            }
        )
    }

    if (showEditProfileSheet) {
        EditProfileSheet(
            profile = myProfile,
            privateData = privateData,
            onDismiss = { showEditProfileSheet = false },
            onToast = { viewModel.showToast(it) },
            onSave = { name, bio, city, job, site, bd, emoji, color, banner, tags, mood, phone, email, sharePhone, shareEmail ->
                viewModel.saveProfile(
                    name, bio, city, job, site, bd, emoji, color, banner, tags, mood,
                    phone, email, sharePhone, shareEmail
                ) {
                    showEditProfileSheet = false
                }
            }
        )
    }

    viewedProfileUserId?.let { targetUid ->
        ViewProfileSheet(
            userId = targetUid,
            profiles = profiles,
            currentUserId = viewModel.currentUserId,
            onDismiss = { viewedProfileUserId = null },
            onEditOwnProfile = {
                viewedProfileUserId = null
                showEditProfileSheet = true
            }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            displayName = viewModel.displayName(),
            privateData = privateData,
            onDismiss = { showSettingsSheet = false },
            onUpdateSettings = { viewModel.updateSettings(it) },
            onRequestThemeSwitch = requestThemeMode,
            onUpdateName = { viewModel.updateDisplayName(it) },
            onUnblock = { viewModel.unblockUser(it) },
            onForgetSeen = { viewModel.forgetSeenStatuses() },
            onClearChatPrefs = { viewModel.clearChatPrefs() },
            onResetSettings = { viewModel.resetSettings() },
            onSignOut = {
                showSettingsSheet = false
                signOutUser(context, scope) {
                    onSignedOut()
                }
            }
        )
    }
}
