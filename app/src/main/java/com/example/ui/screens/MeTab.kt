package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatGroup
import com.example.data.RosChatConstants
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.RosAvatar
import com.example.ui.components.TabHeader
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.VectorCircleButton
import com.example.ui.theme.BANNER_GRADIENTS
import com.example.ui.theme.LocalRosChatPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeTab(
    currentUserId: String,
    profile: UserProfile?,
    privateData: UserPrivateData?,
    groups: List<ChatGroup>,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTheme: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val name = profile?.name?.ifBlank { "Guest" } ?: "Guest"
    val bio = profile?.bio?.ifBlank { "Add a short bio" } ?: "Add a short bio"
    val bannerIdx = (profile?.banner ?: 0).coerceIn(0, BANNER_GRADIENTS.lastIndex)
    val myGroupsCount = groups.count { it.id != RosChatConstants.PUBLIC_GROUP_ID && currentUserId in it.memberUids }

    val phone = privateData?.phone ?: ""
    val email = privateData?.email ?: ""
    val sharePhone = privateData?.sharePhone ?: false
    val shareEmail = privateData?.shareEmail ?: false
    val city = profile?.city ?: ""
    val job = profile?.job ?: ""

    val completionItems = listOf(
        profile?.bio?.isNotBlank() == true,
        phone.isNotBlank(),
        email.isNotBlank(),
        city.isNotBlank(),
        job.isNotBlank(),
        profile?.site?.isNotBlank() == true,
        profile?.bd?.isNotBlank() == true,
        profile?.emoji?.isNotBlank() == true,
        profile?.mood?.isNotBlank() == true,
        profile?.tags?.isNotEmpty() == true
    )
    val completionPct = completionItems.count { it } / completionItems.size.toFloat()
    val animatedPct by animateFloatAsState(
        targetValue = completionPct,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "meter"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TabHeader(
            title = "Me",
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeToggleButton(onToggle = onToggleTheme, testTag = "me_theme_toggle")
                    Spacer(Modifier.width(2.dp))
                    VectorCircleButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        testTag = "settings_gear_button"
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 128.dp)
        ) {
            item {
                // Banner + overlapping avatar
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(108.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Brush.linearGradient(BANNER_GRADIENTS[bannerIdx]))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color.White.copy(alpha = 0.28f), Color.Transparent)
                                    )
                                )
                        )
                    }
                    RosAvatar(
                        name = name,
                        emoji = profile?.emoji ?: "",
                        colorIndex = profile?.color ?: 0,
                        size = 92.dp,
                        borderColor = palette.panel,
                        borderWidth = 4.dp,
                        modifier = Modifier
                            .padding(top = 62.dp)
                            .shadow(14.dp, RoundedCornerShape(46.dp))
                    )
                }

                Spacer(Modifier.height(10.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(name, style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp), color = palette.ink)
                    if (!profile?.mood.isNullOrBlank()) {
                        Text(profile!!.mood, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(bio, style = MaterialTheme.typography.bodyMedium, color = palette.muted, textAlign = TextAlign.Center)

                    if (!profile?.tags.isNullOrEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profile!!.tags.forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.field)
                                        .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(tag, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.ink)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "${if (myGroupsCount == 1) "1 group" else "$myGroupsCount groups"} · Profile ${(completionPct * 100).toInt()}% complete",
                        fontSize = 12.5.sp,
                        color = palette.muted,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.chip)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedPct)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.mineBrush)
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.widthIn(max = 320.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.mineBrush)
                                .clickable(onClick = onEditProfile)
                                .testTag("edit_profile_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Edit profile", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.field)
                                .border(1.dp, palette.line, RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenSettings)
                                .testTag("open_settings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Settings", fontWeight = FontWeight.ExtraBold, color = palette.ink)
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Text(
                    text = "My details",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.muted,
                    modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.field)
                        .border(1.dp, palette.line, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    val rows = buildList {
                        if (phone.isNotBlank()) add(Triple("📞", "Phone" + if (!sharePhone) " (private)" else "", phone))
                        if (email.isNotBlank()) add(Triple("✉️", "Email" + if (!shareEmail) " (private)" else "", email))
                        if (city.isNotBlank()) add(Triple("📍", "City", city))
                        if (job.isNotBlank()) add(Triple("💼", "Work", job))
                    }
                    if (rows.isEmpty()) {
                        Text(
                            text = "Tap Edit profile to add your phone, email and more.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        rows.forEachIndexed { idx, (icon, label, value) ->
                            if (idx > 0) HorizontalDivider(color = palette.line)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(icon, fontSize = 18.sp, modifier = Modifier.width(30.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, fontSize = 11.5.sp, color = palette.muted, fontWeight = FontWeight.Bold)
                                    Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
