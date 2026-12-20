package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalRosChatPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun CircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    testTag: String = "",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = LocalRosChatPalette.current
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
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
            content()
        }
    }
}

@Composable
fun VectorCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String = "",
    rotationDegrees: Float = 0f
) {
    val palette = LocalRosChatPalette.current
    CircleIconButton(onClick = onClick, contentDescription = contentDescription, testTag = testTag) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.ink,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rotationDegrees }
        )
    }
}

@Composable
fun ThemeToggleButton(onToggle: () -> Unit, testTag: String = "theme_toggle_button") {
    val palette = LocalRosChatPalette.current
    val rotation by animateFloatAsState(
        targetValue = if (palette.isDark) 360f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 240f),
        label = "themeRot"
    )
    CircleIconButton(
        onClick = onToggle,
        contentDescription = "Switch light or dark theme",
        testTag = testTag
    ) {
        Icon(
            imageVector = if (palette.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = null,
            tint = palette.ink,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
fun TabHeader(
    title: String,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val palette = LocalRosChatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
        trailing()
    }
}

fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = epochMs }
    return if (now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    ) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
    } else {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(epochMs))
    }
}

fun formatMessageTime(epochMs: Long, clockSetting: String, is24HourSystem: Boolean = true): String {
    if (epochMs <= 0L) return ""
    val pattern = when (clockSetting) {
        "12" -> "h:mm a"
        "24" -> "HH:mm"
        else -> if (is24HourSystem) "HH:mm" else "h:mm a"
    }
    return try {
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(epochMs))
    } catch (_: Exception) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
    }
}

fun formatDaySeparator(epochMs: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = epochMs }
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    if (sameYear && now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) return "Today"
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
    ) return "Yesterday"
    return SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(epochMs))
}

fun dayKey(epochMs: Long): String {
    val c = Calendar.getInstance().apply { timeInMillis = epochMs }
    return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
}
