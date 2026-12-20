package com.example.ui.sheets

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RosChatConstants
import com.example.data.UserPrivateData
import com.example.data.UserProfile
import com.example.ui.components.RosAvatar
import com.example.ui.theme.AVATAR_GRADIENTS
import com.example.ui.theme.BANNER_GRADIENTS
import com.example.ui.theme.LocalRosChatPalette
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileSheet(
    profile: UserProfile?,
    privateData: UserPrivateData?,
    onDismiss: () -> Unit,
    onToast: (String) -> Unit,
    onSave: (
        name: String, bio: String, city: String, job: String, site: String, bd: String,
        emoji: String, color: Int, banner: Int, tags: List<String>, mood: String,
        phone: String, email: String, sharePhone: Boolean, shareEmail: Boolean
    ) -> Unit
) {
    val palette = LocalRosChatPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(profile?.name ?: "") }
    var bio by remember { mutableStateOf(profile?.bio ?: "") }
    var city by remember { mutableStateOf(profile?.city ?: "") }
    var job by remember { mutableStateOf(profile?.job ?: "") }
    var site by remember { mutableStateOf(profile?.site ?: "") }
    var bd by remember { mutableStateOf(profile?.bd ?: "") }
    var emoji by remember { mutableStateOf(profile?.emoji ?: "") }
    var color by remember { mutableIntStateOf(profile?.color ?: 0) }
    var banner by remember { mutableIntStateOf(profile?.banner ?: 0) }
    var tags by remember { mutableStateOf(profile?.tags ?: emptyList()) }
    var mood by remember { mutableStateOf(profile?.mood ?: "") }
    var phone by remember { mutableStateOf(privateData?.phone ?: "") }
    var email by remember { mutableStateOf(privateData?.email ?: "") }
    var sharePhone by remember { mutableStateOf(privateData?.sharePhone ?: false) }
    var shareEmail by remember { mutableStateOf(privateData?.shareEmail ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.panel
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Edit profile", style = MaterialTheme.typography.titleLarge, color = palette.ink)

            // Live preview
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(BANNER_GRADIENTS[banner.coerceIn(0, 5)]))
                )
                RosAvatar(
                    name = name.ifBlank { "?" },
                    emoji = emoji,
                    colorIndex = color,
                    size = 82.dp,
                    borderColor = palette.panel,
                    borderWidth = 4.dp,
                    modifier = Modifier.padding(top = 50.dp)
                )
            }
            Text(
                text = (name.ifBlank { "Guest" }) + (if (mood.isNotBlank()) " ${mood.split(" ").first()}" else ""),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Look card
            SheetCard("Look") {
                FieldLabel("Avatar")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("Aa") + RosChatConstants.AVATAR_EMOJIS).forEachIndexed { idx, v ->
                        val active = if (idx == 0) emoji.isEmpty() else emoji == v
                        ChipButton(v, active) { emoji = if (idx == 0) "" else v }
                    }
                }
                FieldLabel("Avatar color")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AVATAR_GRADIENTS.forEachIndexed { idx, g ->
                        ColorSwatch(Brush.linearGradient(g), color == idx) { color = idx }
                    }
                }
                FieldLabel("Cover")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BANNER_GRADIENTS.forEachIndexed { idx, g ->
                        ColorSwatch(Brush.linearGradient(g), banner == idx) { banner = idx }
                    }
                }
            }

            // About card
            SheetCard("About you") {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Display name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bio,
                    onValueChange = { if (it.length <= 120) bio = it },
                    label = { Text("Bio") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                FieldLabel("Mood")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RosChatConstants.MOODS.forEach { m ->
                        ChipButton(m, mood == m) { mood = if (mood == m) "" else m }
                    }
                }
                FieldLabel("Interests (up to 6)")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    RosChatConstants.TAGS.forEach { t ->
                        val selected = t in tags
                        ChipButton(t, selected) {
                            tags = if (selected) tags - t
                            else if (tags.size < 6) tags + t
                            else {
                                onToast("Pick up to 6")
                                tags
                            }
                        }
                    }
                }
            }

            // Contact card
            SheetCard("Contact") {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 24) phone = it },
                    label = { Text("Phone") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show phone to group members", style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.weight(1f))
                    Switch(checked = sharePhone, onCheckedChange = { sharePhone = it })
                }
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 80) email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Show email to group members", style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.weight(1f))
                    Switch(checked = shareEmail, onCheckedChange = { shareEmail = it })
                }
            }

            // More card
            SheetCard("More") {
                OutlinedTextField(value = city, onValueChange = { if (it.length <= 30) city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = job, onValueChange = { if (it.length <= 40) job = it }, label = { Text("Work or study") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = site, onValueChange = { if (it.length <= 80) site = it }, label = { Text("Website") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = bd, onValueChange = { if (it.length <= 10) bd = it }, label = { Text("Birthday (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.mineBrush)
                    .clickable {
                        onSave(name, bio, city, job, site, bd, emoji, color, banner, tags, mood, phone, email, sharePhone, shareEmail)
                    }
                    .testTag("save_profile_button"),
                contentAlignment = Alignment.Center
            ) {
                Text("Save profile", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ViewProfileSheet(
    userId: String,
    profiles: List<UserProfile>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onEditOwnProfile: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val uriHandler = LocalUriHandler.current
    val bot = RosChatConstants.AI_BY_ID[userId]
    val profile = profiles.firstOrNull { it.userId == userId }
    val displayName = bot?.name ?: profile?.name?.ifBlank { "Member" } ?: "Member"
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.panel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val bannerBrush = if (bot != null) {
                Brush.linearGradient(
                    listOf(Color.hsl(bot.hue, 0.70f, 0.60f), Color.hsl((bot.hue + 50f) % 360f, 0.70f, 0.40f))
                )
            } else {
                Brush.linearGradient(BANNER_GRADIENTS[(profile?.banner ?: 0).coerceIn(0, 5)])
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(22.dp)).background(bannerBrush))
                RosAvatar(
                    name = displayName,
                    emoji = profile?.emoji ?: "",
                    colorIndex = profile?.color ?: 0,
                    botFriend = bot,
                    size = 90.dp,
                    borderColor = palette.panel,
                    borderWidth = 4.dp,
                    modifier = Modifier.padding(top = 54.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(displayName, style = MaterialTheme.typography.titleLarge, color = palette.ink)
                if (bot != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(palette.chip).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("AI", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = palette.chipInk)
                    }
                }
            }
            if (!profile?.mood.isNullOrBlank()) {
                Text(profile!!.mood, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (bot != null) "Fictional AI friend. ${bot.vibe}" else profile?.bio?.ifBlank { "No bio yet" } ?: "No bio yet",
                color = palette.muted,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )

            if (!profile?.tags.isNullOrEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    profile!!.tags.forEach { tag ->
                        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(palette.field).border(1.dp, palette.line, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(tag, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.ink)
                        }
                    }
                }
            }

            if (bot == null && profile != null) {
                Spacer(Modifier.height(18.dp))
                SheetCard("Contact") {
                    if (profile.sharedPhone.isBlank() && profile.sharedEmail.isBlank()) {
                        Text("No contact details shared", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        if (profile.sharedPhone.isNotBlank()) {
                            InfoLine("📞", "Phone", profile.sharedPhone) {
                                try { uriHandler.openUri("tel:${profile.sharedPhone.replace(Regex("[^\\d+]"), "")}") } catch (_: Exception) {}
                            }
                        }
                        if (profile.sharedEmail.isNotBlank()) {
                            if (profile.sharedPhone.isNotBlank()) HorizontalDivider(color = palette.line)
                            InfoLine("✉️", "Email", profile.sharedEmail) {
                                try { uriHandler.openUri("mailto:${profile.sharedEmail}") } catch (_: Exception) {}
                            }
                        }
                    }
                }
                val aboutItems = buildList {
                    if (profile.city.isNotBlank()) add(Triple("📍", "City", profile.city))
                    if (profile.job.isNotBlank()) add(Triple("💼", "Work", profile.job))
                    if (profile.site.isNotBlank()) add(Triple("🌐", "Website", profile.site))
                    if (RosChatConstants.DATE_REGEX.matches(profile.bd)) {
                        val parsed = try {
                            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(profile.bd)
                            if (d != null) SimpleDateFormat("MMMM d", Locale.getDefault()).format(d) else profile.bd
                        } catch (_: Exception) { profile.bd }
                        add(Triple("🎂", "Birthday", parsed))
                    }
                }
                if (aboutItems.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    SheetCard("About") {
                        aboutItems.forEachIndexed { idx, (ic, lb, v) ->
                            if (idx > 0) HorizontalDivider(color = palette.line)
                            InfoLine(ic, lb, v, if (lb == "Website") ({ try { uriHandler.openUri(v) } catch (_: Exception) {} }) else null)
                        }
                    }
                }
            }

            if (userId == currentUserId) {
                Spacer(Modifier.height(18.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.mineBrush)
                        .clickable {
                            onDismiss()
                            onEditOwnProfile()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Edit profile", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
                }
            }
        }
    }
}

@Composable
internal fun SheetCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalRosChatPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.muted,
            modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.field)
                .border(1.dp, palette.line, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            content = { content() }
        )
    }
}

@Composable
internal fun FieldLabel(text: String) {
    val palette = LocalRosChatPalette.current
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.ExtraBold,
        color = palette.muted,
        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
    )
}

@Composable
private fun ChipButton(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.ink else palette.panel)
            .border(1.dp, palette.line, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = if (selected) palette.panel else palette.ink)
    }
}

@Composable
private fun ColorSwatch(brush: Brush, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .let { if (selected) it.border(2.5.dp, palette.ink, CircleShape).padding(3.dp) else it }
            .clip(CircleShape)
            .background(brush)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun InfoLine(icon: String, label: String, value: String, onClick: (() -> Unit)? = null) {
    val palette = LocalRosChatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, fontSize = 18.sp, modifier = Modifier.width(30.dp))
        Column {
            Text(label, fontSize = 11.5.sp, color = palette.muted, fontWeight = FontWeight.Bold)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        }
    }
}
