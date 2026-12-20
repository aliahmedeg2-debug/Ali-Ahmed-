package com.example.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatGroup
import com.example.data.RosChatConstants
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.RosAvatar
import com.example.ui.theme.AVATAR_GRADIENTS
import com.example.ui.theme.LocalRosChatPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewGroupSheet(
    onDismiss: () -> Unit,
    onCreate: (name: String, emoji: String) -> Unit
) {
    val palette = LocalRosChatPalette.current
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf(RosChatConstants.GROUP_EMOJIS.first()) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.panel) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("New group", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            SheetCard("Details") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 32) name = it },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_group_name_input")
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    RosChatConstants.GROUP_EMOJIS.forEach { e ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (emoji == e) palette.chip else Color.Transparent)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(e, fontSize = 22.sp)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.mineBrush)
                    .clickable {
                        if (name.trim().isNotEmpty()) {
                            onCreate(name.trim(), emoji)
                            onDismiss()
                        }
                    }
                    .testTag("confirm_create_group_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("Create group", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupInfoSheet(
    group: ChatGroup,
    currentUserId: String,
    profiles: List<UserProfile>,
    privateData: UserPrivateData?,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onViewProfile: (String) -> Unit,
    onToggleAdmin: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onToggleBlock: (String, String, Boolean) -> Unit,
    onLeaveGroup: () -> Unit,
    onDeleteGroup: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPublic = group.id == RosChatConstants.PUBLIC_GROUP_ID
    val isOwner = !isPublic && group.ownerId == currentUserId
    val isAdmin = !isPublic && (isOwner || currentUserId in group.adminUids)
    val isPinned = group.id in (privateData?.pinnedGroupIds ?: emptyList())
    val isMuted = group.id in (privateData?.mutedGroupIds ?: emptyList())
    val blockedMap = privateData?.blockedUsers ?: emptyMap()
    val profileMap = remember(profiles) { profiles.associateBy { it.userId } }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.panel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RosAvatar(name = group.name, emoji = group.emoji, size = 86.dp)
            Spacer(Modifier.height(10.dp))
            Text(group.name, style = MaterialTheme.typography.titleLarge, color = palette.ink)
            Text(
                text = if (isPublic) "Everyone can talk here" else "${group.memberUids.size} members",
                color = palette.muted,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.field)
                        .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                        .clickable(onClick = onTogglePin),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isPinned) "Unpin" else "Pin", fontWeight = FontWeight.ExtraBold, color = palette.ink)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.field)
                        .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                        .clickable(onClick = onToggleMute),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (isMuted) "Unmute" else "Mute", fontWeight = FontWeight.ExtraBold, color = palette.ink)
                }
            }

            Spacer(Modifier.height(18.dp))
            val memberIds = if (isPublic) {
                profiles.filter { it.userId !in blockedMap.keys }.map { it.userId }
            } else {
                group.memberUids.sortedBy { uid ->
                    when {
                        uid == group.ownerId -> 0
                        uid in group.adminUids -> 1
                        else -> 2
                    }
                }
            }

            SheetCard(if (isPublic) "People (${memberIds.size})" else "Members (${memberIds.size})") {
                memberIds.forEachIndexed { idx, uid ->
                    if (idx > 0) HorizontalDivider(color = palette.line, modifier = Modifier.padding(vertical = 4.dp))
                    val p = profileMap[uid]
                    val nm = p?.name ?: group.memberNames[uid] ?: "Member"
                    val role = when {
                        isPublic -> ""
                        uid == group.ownerId -> "Owner"
                        uid in group.adminUids -> "Admin"
                        else -> ""
                    }
                    var expanded by remember { mutableStateOf(false) }

                    Column(Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onViewProfile(uid) }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RosAvatar(name = nm, emoji = p?.emoji ?: "", colorIndex = p?.color ?: -1, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = nm + if (uid == currentUserId) " (you)" else "",
                                fontWeight = FontWeight.Bold,
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            if (role.isNotEmpty()) {
                                Box(Modifier.clip(RoundedCornerShape(8.dp)).background(palette.chip).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                    Text(role, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = palette.chipInk)
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            if (!isPublic && uid != currentUserId && uid != group.ownerId) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.panel)
                                        .border(1.dp, palette.line, RoundedCornerShape(10.dp))
                                        .clickable { expanded = !expanded }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("⋯", fontWeight = FontWeight.ExtraBold, color = palette.ink)
                                }
                            }
                        }

                        AnimatedVisibility(visible = expanded) {
                            FlowRow(
                                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isOwner) {
                                    ModButton(if (uid in group.adminUids) "Remove admin" else "Make admin", false) {
                                        onToggleAdmin(uid)
                                        expanded = false
                                    }
                                }
                                if (isAdmin && (uid !in group.adminUids || isOwner)) {
                                    ModButton("Remove", true) {
                                        onRemoveMember(uid)
                                        expanded = false
                                    }
                                }
                                val isBlocked = uid in blockedMap
                                ModButton(if (isBlocked) "Unblock" else "Block", false) {
                                    onToggleBlock(uid, nm, isBlocked)
                                    expanded = false
                                }
                            }
                        }
                    }
                }
            }

            if (!isPublic) {
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.field)
                        .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                        .clickable {
                            if (isOwner) {
                                if (!confirmDelete) confirmDelete = true
                                else {
                                    onDeleteGroup()
                                    onDismiss()
                                }
                            } else {
                                onLeaveGroup()
                                onDismiss()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isOwner && confirmDelete -> "Tap again to delete for everyone"
                            isOwner -> "Delete group"
                            else -> "Leave group"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.danger
                    )
                }
            }
        }
    }
}

@Composable
private fun ModButton(label: String, isDanger: Boolean, onClick: () -> Unit) {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panel)
            .border(1.dp, palette.line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isDanger) palette.danger else palette.ink)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewStatusSheet(
    onDismiss: () -> Unit,
    onShare: (text: String, colorIndex: Int) -> Unit
) {
    val palette = LocalRosChatPalette.current
    var text by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.panel) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("New status", style = MaterialTheme.typography.titleLarge, color = palette.ink)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(AVATAR_GRADIENTS[colorIdx]))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                if (text.isEmpty()) {
                    Text(
                        "What's on your mind?",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { if (it.length <= 160) text = it },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    ),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth().testTag("new_status_input")
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AVATAR_GRADIENTS.forEachIndexed { idx, g ->
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .let { if (colorIdx == idx) it.border(2.5.dp, palette.ink, CircleShape).padding(3.dp) else it }
                            .clip(CircleShape)
                            .background(Brush.linearGradient(g))
                            .clickable { colorIdx = idx }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.mineBrush)
                    .clickable {
                        if (text.trim().isNotEmpty()) {
                            onShare(text.trim(), colorIdx)
                            onDismiss()
                        }
                    }
                    .testTag("share_status_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("Share status", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
            }
        }
    }
}
