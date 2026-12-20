package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatSettings
import com.example.data.UserPrivateData
import com.example.ui.theme.ACCENT_OPTIONS
import com.example.ui.theme.LocalRosChatPalette
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: ChatSettings,
    displayName: String,
    privateData: UserPrivateData?,
    onDismiss: () -> Unit,
    onUpdateSettings: ((ChatSettings) -> ChatSettings) -> Unit,
    onRequestThemeSwitch: (String) -> Unit,
    onUpdateName: (String) -> Unit,
    onUnblock: (String) -> Unit,
    onForgetSeen: () -> Unit,
    onClearChatPrefs: () -> Unit,
    onResetSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val palette = LocalRosChatPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var nameInput by remember(displayName) { mutableStateOf(displayName) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = palette.panel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Settings", style = MaterialTheme.typography.titleLarge, color = palette.ink)

            // Appearance
            SheetCard("Appearance") {
                SegmentedRow("Theme", settings.theme, listOf("auto" to "Auto", "light" to "Light", "dark" to "Dark")) {
                    onRequestThemeSwitch(it)
                }
                SettingDivider()
                Text("Bubble color", fontWeight = FontWeight.Bold, color = palette.ink, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ACCENT_OPTIONS.forEach { acc ->
                        val active = settings.accent == acc.key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .let { if (active) it.border(2.5.dp, palette.ink, CircleShape).padding(3.dp) else it }
                                .clip(CircleShape)
                                .background(acc.swatchBrush())
                                .clickable { onUpdateSettings { it.copy(accent = acc.key) } }
                        )
                    }
                }
                SettingDivider()
                SegmentedRow("Chat background", settings.bg, listOf("plain" to "Plain", "dots" to "Dots", "grid" to "Grid")) { v ->
                    onUpdateSettings { it.copy(bg = v) }
                }
                SettingDivider()
                SegmentedRow("Tab bar style", settings.glass, listOf("full" to "Liquid", "simple" to "Glass", "solid" to "Solid"), "Liquid uses layered glass styling.") { v ->
                    onUpdateSettings { it.copy(glass = v) }
                }
                SettingDivider()
                SwitchRow("Tab bar labels", null, settings.labels) { v -> onUpdateSettings { it.copy(labels = v) } }
                SettingDivider()
                SegmentedRow("Tab bar bounce", settings.tabphys, listOf("bouncy" to "Bouncy", "soft" to "Soft", "firm" to "Firm"), "How springy the water-drop highlight feels when you drag it.") { v ->
                    onUpdateSettings { it.copy(tabphys = v) }
                }
                SettingDivider()
                SliderRow("Bubble roundness", settings.radius, 8..28, "px") { v -> onUpdateSettings { it.copy(radius = v) } }
                SettingDivider()
                SegmentedRow("Spacing", settings.density, listOf("cozy" to "Cozy", "compact" to "Compact")) { v ->
                    onUpdateSettings { it.copy(density = v) }
                }
            }

            // Text
            SheetCard("Text") {
                SegmentedRow("Font", settings.font, listOf("soft" to "Soft", "sys" to "System", "serif" to "Serif")) { v ->
                    onUpdateSettings { it.copy(font = v) }
                }
                SettingDivider()
                SegmentedRow("Text weight", settings.weight.toString(), listOf("400" to "Regular", "600" to "Bold", "700" to "Extra")) { v ->
                    onUpdateSettings { it.copy(weight = v.toInt()) }
                }
                SettingDivider()
                SliderRow("Text size", settings.fs, 14..22, "px") { v -> onUpdateSettings { it.copy(fs = v) } }
            }

            // Chat
            SheetCard("Chat") {
                SwitchRow("Show avatars", null, settings.avatars) { v -> onUpdateSettings { it.copy(avatars = v) } }
                SettingDivider()
                SwitchRow("Show sender names", null, settings.names) { v -> onUpdateSettings { it.copy(names = v) } }
                SettingDivider()
                SwitchRow("Show message time", null, settings.time) { v -> onUpdateSettings { it.copy(time = v) } }
                SettingDivider()
                SwitchRow("Enter sends message", null, settings.enter) { v -> onUpdateSettings { it.copy(enter = v) } }
                SettingDivider()
                SwitchRow("Share typing status", "Let others see when you are typing.", settings.typing) { v -> onUpdateSettings { it.copy(typing = v) } }
                SettingDivider()
                SliderRow("Bubble max width", settings.mw, 60..96, "%") { v -> onUpdateSettings { it.copy(mw = v) } }
                SettingDivider()
                SegmentedRow("Clock", settings.clock, listOf("auto" to "Auto", "12" to "12h", "24" to "24h")) { v ->
                    onUpdateSettings { it.copy(clock = v) }
                }
                SettingDivider()
                SwitchRow("Group consecutive messages", null, settings.grp) { v -> onUpdateSettings { it.copy(grp = v) } }
                SettingDivider()
                SwitchRow("Date separators", null, settings.dsep) { v -> onUpdateSettings { it.copy(dsep = v) } }
                SettingDivider()
                SwitchRow("Show reactions", null, settings.rxs) { v -> onUpdateSettings { it.copy(rxs = v) } }
                SettingDivider()
                SwitchRow("Double-tap to ❤️", null, settings.dbl) { v -> onUpdateSettings { it.copy(dbl = v) } }
                SettingDivider()
                SwitchRow("Auto-scroll to new messages", "Only when you are already at the bottom.", settings.autoscroll) { v -> onUpdateSettings { it.copy(autoscroll = v) } }
            }

            // Motion & feedback
            SheetCard("Motion and feedback") {
                SegmentedRow("Animations", settings.motion, listOf("full" to "Full", "lite" to "Light", "off" to "Off"), "Light is gentler on slower phones.") { v ->
                    onUpdateSettings { it.copy(motion = v) }
                }
                SettingDivider()
                SwitchRow("Cosmic theme transition", "The galaxy animation when switching light and dark.", settings.cosmic) { v -> onUpdateSettings { it.copy(cosmic = v) } }
                SettingDivider()
                SwitchRow("Floating background bubbles", null, settings.ambient) { v -> onUpdateSettings { it.copy(ambient = v) } }
                SettingDivider()
                SwitchRow("Smooth mode", "Turns off blur and heavy effects for slower phones.", settings.perf) { v -> onUpdateSettings { it.copy(perf = v) } }
                SettingDivider()
                SwitchRow("Sounds", "A soft pop when you send a message.", settings.sound) { v -> onUpdateSettings { it.copy(sound = v) } }
                SettingDivider()
                SliderRow("Sound volume", settings.volume, 10..100, "%") { v -> onUpdateSettings { it.copy(volume = v) } }
                SettingDivider()
                SwitchRow("Vibration", "A light tap on send and reactions.", settings.haptics) { v -> onUpdateSettings { it.copy(haptics = v) } }
            }

            // AI friends
            SheetCard("AI friends") {
                SwitchRow(
                    "AI friends reply in groups",
                    "Fictional characters powered by Gemini answer your messages. Their messages are labelled AI.",
                    settings.ai
                ) { v -> onUpdateSettings { it.copy(ai = v) } }
                SettingDivider()
                SegmentedRow("Reply speed", settings.aispeed, listOf("fast" to "Fast", "normal" to "Normal", "slow" to "Relaxed")) { v ->
                    onUpdateSettings { it.copy(aispeed = v) }
                }
            }

            // Profile
            SheetCard("Profile") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 24) nameInput = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.mineBrush)
                            .clickable { onUpdateName(nameInput) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.ExtraBold, color = palette.mineInk)
                    }
                }
            }

            // Blocked users
            val blocked = privateData?.blockedUsers ?: emptyMap()
            SheetCard("Blocked users") {
                if (blocked.isEmpty()) {
                    Text("Nobody is blocked.", color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                } else {
                    blocked.entries.forEachIndexed { idx, (uid, bName) ->
                        if (idx > 0) SettingDivider()
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(bName, color = palette.ink, fontWeight = FontWeight.Bold)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.panel)
                                    .border(1.dp, palette.line, RoundedCornerShape(12.dp))
                                    .clickable { onUnblock(uid) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text("Unblock", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.ink)
                            }
                        }
                    }
                }
            }

            // Data
            SheetCard("Data") {
                GhostActionButton("Forget seen statuses", onForgetSeen)
                Spacer(Modifier.height(8.dp))
                GhostActionButton("Unmute and unpin all chats", onClearChatPrefs)
            }

            GhostActionButton("Reset all settings", onResetSettings)
            GhostActionButton("Sign out", onSignOut, isDanger = true, testTag = "sign_out_button")
        }
    }
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(color = LocalRosChatPalette.current.line, modifier = Modifier.padding(vertical = 10.dp))
}

@Composable
private fun SwitchRow(title: String, desc: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalRosChatPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = palette.ink, style = MaterialTheme.typography.bodyMedium)
            if (desc != null) {
                Text(desc, fontSize = 12.sp, color = palette.muted)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SegmentedRow(
    title: String,
    value: String,
    options: List<Pair<String, String>>,
    desc: String? = null,
    onSelect: (String) -> Unit
) {
    val palette = LocalRosChatPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, color = palette.ink, style = MaterialTheme.typography.bodyMedium)
        if (desc != null) Text(desc, fontSize = 12.sp, color = palette.muted)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.panel)
                .border(1.dp, palette.line, RoundedCornerShape(14.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            options.forEach { (key, label) ->
                val active = value == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (active) palette.ink else palette.panel)
                        .clickable { onSelect(key) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) palette.panel else palette.muted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderRow(title: String, value: Int, range: IntRange, unit: String, onValueChange: (Int) -> Unit) {
    val palette = LocalRosChatPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontWeight = FontWeight.Bold, color = palette.ink, style = MaterialTheme.typography.bodyMedium)
            Text("$value$unit", fontSize = 12.5.sp, color = palette.muted, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat()
        )
    }
}

@Composable
private fun GhostActionButton(label: String, onClick: () -> Unit, isDanger: Boolean = false, testTag: String = "") {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(palette.panel)
            .border(1.dp, palette.line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontWeight = FontWeight.ExtraBold, color = if (isDanger) palette.danger else palette.ink)
    }
}
