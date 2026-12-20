package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalChatSettings
import com.example.ui.theme.LocalRosChatPalette
import kotlin.math.abs
import kotlin.math.roundToInt

data class TabSpec(
    val index: Int,
    val label: String,
    val testTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val ROSCHAT_TABS = listOf(
    TabSpec(0, "Chats", "tab_chats", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    TabSpec(1, "Groups", "tab_groups", Icons.Rounded.Groups, Icons.Outlined.Groups),
    TabSpec(2, "Status", "tab_status", Icons.Rounded.RadioButtonChecked, Icons.Outlined.RadioButtonChecked),
    TabSpec(3, "Me", "tab_me", Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

@Composable
fun LiquidGlassTabBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalRosChatPalette.current
    val settings = LocalChatSettings.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val springSpec = when {
        settings.motion == "off" -> spring<Float>(stiffness = 10000f, dampingRatio = 1f)
        settings.motion == "lite" || settings.tabphys == "soft" -> spring(dampingRatio = 0.78f, stiffness = 260f)
        settings.tabphys == "firm" -> spring(dampingRatio = 0.85f, stiffness = 580f)
        else -> spring(dampingRatio = 0.56f, stiffness = 320f) // bouncy water-drop!
    }

    val translateY by animateFloatAsState(
        targetValue = if (visible) 0f else 180f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 300f),
        label = "barSlide"
    )

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var pressScale by remember { mutableStateOf(false) }

    val targetPos = if (isDragging) dragFraction else selectedIndex.toFloat()
    val lensPos by animateFloatAsState(
        targetValue = targetPos,
        animationSpec = springSpec,
        label = "lensPos"
    )
    val lensStretch by animateFloatAsState(
        targetValue = if (pressScale || isDragging) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 380f),
        label = "lensStretch"
    )
    val barScale by animateFloatAsState(
        targetValue = if (pressScale || isDragging) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 340f),
        label = "barScale"
    )

    val isSolid = settings.glass == "solid" || settings.perf
    val barBgBrush = if (isSolid) {
        Brush.verticalGradient(listOf(palette.panel, palette.panel))
    } else {
        Brush.verticalGradient(listOf(palette.glassBgTop, palette.glassBgBottom))
    }
    val barBorderColor = if (isSolid) palette.line else palette.glassBorder
    val pillShape = RoundedCornerShape(34.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .graphicsLayer {
                translationY = with(density) { translateY.dp.toPx() }
            },
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 396.dp)
                .fillMaxWidth()
                .height(68.dp)
                .scale(barScale)
                .shadow(
                    elevation = if (isSolid) 10.dp else 20.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.35f),
                    spotColor = Color.Black.copy(alpha = 0.3f)
                )
                .clip(pillShape)
                .background(barBgBrush)
                .border(1.dp, barBorderColor, pillShape)
                .padding(6.dp)
                .pointerInput(selectedIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            pressScale = true
                            val tabW = size.width / ROSCHAT_TABS.size.toFloat()
                            dragFraction = (offset.x / tabW - 0.5f).coerceIn(-0.15f, 3.15f)
                            if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragEnd = {
                            val nextIdx = dragFraction.roundToInt().coerceIn(0, ROSCHAT_TABS.lastIndex)
                            isDragging = false
                            pressScale = false
                            onSelect(nextIdx)
                            if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        onDragCancel = {
                            isDragging = false
                            pressScale = false
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val tabW = size.width / ROSCHAT_TABS.size.toFloat()
                            dragFraction = (change.position.x / tabW - 0.5f).coerceIn(-0.15f, 3.15f)
                        }
                    )
                }
        ) {
            val tabWidth = maxWidth / ROSCHAT_TABS.size
            val tabWidthPx = with(density) { tabWidth.toPx() }

            // Floating liquid-glass lens pill
            Box(
                modifier = Modifier
                    .offset { IntOffset((lensPos * tabWidthPx).roundToInt(), 0) }
                    .width(tabWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = lensStretch
                        scaleY = if (pressScale || isDragging) 1.08f else 1f
                    }
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(palette.lensBgTop, palette.lensBgMid, palette.lensBgBottom)
                        )
                    )
                    .border(1.dp, palette.lensBorder, RoundedCornerShape(30.dp))
            )

            // Tab buttons
            Row(modifier = Modifier.fillMaxSize()) {
                ROSCHAT_TABS.forEach { tab ->
                    val dist = abs(tab.index - lensPos)
                    val focus = (1f - dist).coerceIn(0f, 1f)
                    val active = dist < 0.5f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(30.dp))
                            .semantics {
                                role = Role.Tab
                                selected = tab.index == selectedIndex
                                contentDescription = tab.label
                            }
                            .testTag(tab.testTag)
                            .pointerInput(tab.index) {
                                detectTapGestures(
                                    onPress = {
                                        pressScale = true
                                        tryAwaitRelease()
                                        pressScale = false
                                    },
                                    onTap = {
                                        onSelect(tab.index)
                                        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer {
                                translationY = -2.dp.toPx() * focus
                                val s = 1f + 0.14f * focus
                                scaleX = s
                                scaleY = s
                            }
                        ) {
                            Icon(
                                imageVector = if (active) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = if (active) palette.ink else palette.tabInactive,
                                modifier = Modifier.size(23.dp)
                            )
                            if (settings.labels) {
                                Text(
                                    text = tab.label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) palette.ink else palette.tabInactive,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
