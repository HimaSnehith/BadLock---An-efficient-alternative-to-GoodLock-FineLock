package com.dark.badlock.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dark.badlock.data.InstalledModule
import com.dark.badlock.logic.LaunchHelper
import com.dark.badlock.logic.UpdateChecker
import com.dark.badlock.ui.theme.BadlockThemeTokens
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt

private val DockSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 320f)
private const val PILL_STRETCH = 0.14f
private const val PILL_SQUASH = 0.45f

private val CardShape22 = ContinuousCornerShape(22.dp)
private val BadgeShape7 = ContinuousCornerShape(7.dp)
private val SharedPillShape = SquirclePillShape()
private val IconContainerShape = ContinuousCornerShape(15.dp)

/**
 * Floating liquid glass bottom navigation bar modeled directly after BitChord's
 * FloatingBottomBar + GlassNavBar: real-time backdrop blur/refraction, momentum-
 * stretched sliding indicator pill, drag-to-scrub tabs, and subtle haptic feedback.
 */
@Composable
fun GlassFloatingDock(
    tabs: List<String>,
    currentPage: Int,
    updatableCount: Int,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BadlockThemeTokens.colors
    val haptics = LocalHapticFeedback.current
    val pillShape = remember { SquirclePillShape() }
    val contentColor = glassContentColor()
    val indicatorColor = glassIndicatorColor()

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var lastHapticTab by remember { mutableIntStateOf(currentPage) }
    var innerSize by remember { mutableStateOf(IntSize.Zero) }
    val currentTabStepPx by rememberUpdatedState(
        if (innerSize.width > 0 && tabs.isNotEmpty()) innerSize.width.toFloat() / tabs.size else 0f,
    )
    val currentSelected by rememberUpdatedState(currentPage)
    val currentOnTabClick by rememberUpdatedState(onTabClick)
    val lastIndex by rememberUpdatedState(tabs.lastIndex)

    LaunchedEffect(currentPage) {
        dragOffset = 0f
        lastHapticTab = currentPage
    }

    val targetPx = if (currentTabStepPx > 0f) {
        (currentPage * currentTabStepPx + dragOffset).coerceIn(0f, currentTabStepPx * tabs.lastIndex.coerceAtLeast(0))
    } else 0f

    val animatedOffsetPx by animateFloatAsState(
        targetValue = targetPx,
        animationSpec = DockSpring,
        label = "dockPillOffset",
    )

    val lag = if (currentTabStepPx > 0f) {
        (abs(targetPx - animatedOffsetPx) / currentTabStepPx).coerceIn(0f, 1f)
    } else 0f

    Box(
        modifier = modifier
            .widthIn(max = 392.dp)
            .fillMaxWidth()
            .height(64.dp)
            .liquidGlass(shape = pillShape)
            .pointerInput(tabs.size) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragOffset = 0f
                        lastHapticTab = currentSelected
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        val step = currentTabStepPx
                        if (step <= 0f) return@detectHorizontalDragGestures
                        change.consume()
                        dragOffset += dragAmount
                        val hovered = ((currentSelected * step + dragOffset) / step)
                            .roundToInt()
                            .coerceIn(0, lastIndex)
                        if (hovered != lastHapticTab) {
                            lastHapticTab = hovered
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        val step = currentTabStepPx
                        if (step > 0f) {
                            val target = ((currentSelected * step + dragOffset) / step)
                                .roundToInt()
                                .coerceIn(0, lastIndex)
                            currentOnTabClick(target)
                        }
                        dragOffset = 0f
                    },
                    onDragCancel = { dragOffset = 0f },
                )
            }
            .padding(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { innerSize = it },
        ) {
            // Sliding liquid indicator pill (read in layout + graphicsLayer so motion avoids recomposition)
            if (currentTabStepPx > 0f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .layout { measurable, constraints ->
                            val w = currentTabStepPx.roundToInt().coerceAtLeast(1)
                            val placeable = measurable.measure(Constraints.fixed(w, constraints.maxHeight))
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.place(IntOffset(animatedOffsetPx.roundToInt(), 0))
                            }
                        }
                        .graphicsLayer {
                            scaleX = 1f + lag * PILL_STRETCH
                            scaleY = 1f - lag * PILL_STRETCH * PILL_SQUASH
                        }
                        .clip(pillShape)
                        .background(indicatorColor)
                        .border(
                            GLASS_EDGE_WIDTH,
                            if (colors.isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.05f),
                            pillShape,
                        ),
                )
            }

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { index, title ->
                    val isSelected = index == currentPage
                    val iconTint by animateColorAsState(
                        targetValue = when {
                            isSelected && title == "Updates" && updatableCount > 0 -> colors.warning
                            isSelected -> contentColor
                            else -> contentColor.copy(alpha = 0.58f)
                        },
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "dockTint",
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.1f else 1f,
                        animationSpec = DockSpring,
                        label = "dockIconScale",
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                            ) {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTabClick(index)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                        ) {
                            val icon = when (title) {
                                "Updates" -> Icons.Rounded.SystemUpdate
                                "Make up" -> Icons.Rounded.Palette
                                else -> Icons.Rounded.Widgets
                            }
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = title,
                                    tint = iconTint,
                                    modifier = Modifier.size(21.dp),
                                )
                                if (title == "Updates" && updatableCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .padding(start = 14.dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(colors.warning)
                                            .border(1.5.dp, if (colors.isDark) Color(0xFF14161D) else Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (updatableCount > 9) "9+" else "$updatableCount",
                                            fontSize = 8.5.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.Black,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    letterSpacing = 0.35.sp,
                                ),
                                color = iconTint,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ModuleCard(
    module: InstalledModule,
    onModuleClick: () -> Unit,
    onModuleLongClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BadlockThemeTokens.colors
    val cardShape = CardShape22
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "cardPressScale",
    )

    val borderColor = if (module.isUpdateAvailable) {
        colors.warning.copy(alpha = if (colors.isDark) 0.34f else 0.45f)
    } else {
        colors.border
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .lightweightGlassCard(
                shape = cardShape,
                containerColor = if (colors.isDark) colors.card.copy(alpha = 0.92f) else colors.card,
                borderColor = borderColor,
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onModuleClick,
                onLongClick = onModuleLongClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModuleIcon(
                module = module,
                size = 52.dp,
                cornerRadius = 15.dp,
            )

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = module.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (module.isInstalled) colors.textPrimary else colors.textPrimary.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (module.isUpdateAvailable) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.warning),
                        )
                    }
                }

                if (module.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = module.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Spacer(Modifier.height(5.dp))
                VersionBadge(module = module)
            }

            Spacer(Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val pillShape = SharedPillShape
                when {
                    !module.isInstalled -> {
                        Surface(
                            onClick = onWebsiteClick,
                            shape = pillShape,
                            color = colors.successContainer,
                            border = BorderStroke(GLASS_EDGE_WIDTH, colors.success.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = colors.success,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Get",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.success,
                                )
                            }
                        }
                    }
                    module.isUpdateAvailable -> {
                        Surface(
                            onClick = onUpdateClick,
                            shape = pillShape,
                            color = colors.warning,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Update",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                )
                            }
                        }
                    }
                    else -> {
                        Surface(
                            onClick = onModuleClick,
                            shape = pillShape,
                            color = colors.accentContainer,
                            border = BorderStroke(GLASS_EDGE_WIDTH, colors.accent.copy(alpha = 0.3f)),
                        ) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.accentSoft,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onModuleLongClick,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Module details",
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionBadge(module: InstalledModule) {
    val colors = BadlockThemeTokens.colors
    val badgeShape = BadgeShape7

    when {
        module.isInstalled && module.isUpdateAvailable && module.latestVersion != null -> {
            Box(
                modifier = Modifier
                    .clip(badgeShape)
                    .background(colors.warningContainer)
                    .border(GLASS_EDGE_WIDTH, colors.warning.copy(alpha = 0.35f), badgeShape)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "v${module.versionName ?: "?"} → v${module.latestVersion}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.warning,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        module.isInstalled -> {
            Text(
                text = "v${module.versionName ?: "Installed"}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        else -> {
            Text(
                text = "Not installed",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Rounded.TaskAlt,
    tint: Color = BadlockThemeTokens.colors.accent,
    modifier: Modifier = Modifier,
) {
    val colors = BadlockThemeTokens.colors
    val iconShape = remember { ContinuousCornerShape(26.dp) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .lightweightGlassCard(
                    shape = iconShape,
                    containerColor = colors.card,
                    borderColor = colors.border,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ErrorScreen(
    errorMessage: String,
    onRetry: () -> Unit,
) {
    val colors = BadlockThemeTokens.colors
    val iconShape = remember { ContinuousCornerShape(28.dp) }
    val pillShape = remember { SquirclePillShape() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .lightweightGlassCard(shape = iconShape, containerColor = colors.card),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(42.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Connection Issue",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onRetry,
            shape = pillShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.accent,
                contentColor = Color.White,
            ),
            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Try Again", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ShimmerModuleList(
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
) {
    val colors = BadlockThemeTokens.colors
    val cardShape = CardShape22
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(8) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .lightweightGlassCard(shape = cardShape, containerColor = colors.card),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(IconContainerShape)
                            .shimmerEffect(),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.45f)
                                .height(15.dp)
                                .clip(ContinuousCornerShape(6.dp))
                                .shimmerEffect(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(11.dp)
                                .clip(ContinuousCornerShape(5.dp))
                                .shimmerEffect(),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .width(62.dp)
                            .height(30.dp)
                            .clip(SquirclePillShape())
                            .shimmerEffect(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleDetailsSheet(
    module: InstalledModule,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onWebsite: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val context = LocalContext.current
    val colors = BadlockThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetShape = remember { ContinuousCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomEnd = 0.dp, bottomStart = 0.dp) }
    val pillShape = remember { SquirclePillShape() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = if (colors.isDark) Color(0xFF101218) else colors.surface,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.35f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colors.textMuted.copy(alpha = 0.5f),
                width = 40.dp,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp, top = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ModuleIcon(
                    module = module,
                    size = 64.dp,
                    cornerRadius = 18.dp,
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = module.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(SquirclePillShape())
                                .background(colors.cardElevated)
                                .border(GLASS_EDGE_WIDTH, colors.border, SquirclePillShape())
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = module.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(ContinuousCornerShape(8.dp))
                            .clickable { copyToClipboard(context, module.packageName) }
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = module.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy package name",
                            tint = colors.textMuted,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            if (module.description.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lightweightGlassCard(
                            shape = ContinuousCornerShape(16.dp),
                            containerColor = colors.card,
                        )
                        .padding(14.dp),
                ) {
                    Text(
                        text = module.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile(
                    label = "Installed",
                    value = module.versionName?.let { "v$it" } ?: "Not installed",
                    icon = Icons.Rounded.Smartphone,
                    modifier = Modifier.weight(1f),
                )
                InfoTile(
                    label = "Latest",
                    value = module.latestVersion?.let { "v$it" } ?: "Unknown",
                    icon = if (module.isUpdateAvailable) Icons.Rounded.CloudQueue else Icons.Rounded.CloudDone,
                    highlight = module.isUpdateAvailable,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile(
                    label = "Architecture",
                    value = UpdateChecker.getDeviceArchitecture(),
                    icon = Icons.Rounded.Memory,
                    modifier = Modifier.weight(1f),
                )
                if (module.minAndroidVersion != null) {
                    InfoTile(
                        label = "Min Android",
                        value = "Android ${module.minAndroidVersion}+",
                        icon = Icons.Rounded.Android,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    val checkedLabel = if (module.lastChecked > 0L) {
                        DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(module.lastChecked))
                    } else {
                        "Not yet"
                    }
                    InfoTile(
                        label = "Last Checked",
                        value = checkedLabel,
                        icon = Icons.Rounded.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (module.isUpdateAvailable) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousCornerShape(14.dp))
                        .background(colors.warningContainer)
                        .border(GLASS_EDGE_WIDTH, colors.warning.copy(alpha = 0.3f), ContinuousCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Pick the '${UpdateChecker.getDeviceArchitecture()}' APK variant on APKMirror for best compatibility.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary,
                    )
                }
            }

            Spacer(Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    module.isUpdateAvailable -> {
                        Button(
                            onClick = {
                                val url = module.latestVariantUrl ?: module.latestVersionUrl ?: module.apkMirrorMainPage
                                LaunchHelper.openUrl(context, url)
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.8f)
                                .height(50.dp),
                            shape = pillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.warning,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Get Update", fontWeight = FontWeight.Bold)
                        }
                    }
                    module.isInstalled -> {
                        Button(
                            onClick = onLaunch,
                            modifier = Modifier
                                .weight(1.8f)
                                .height(50.dp),
                            shape = pillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Launch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open App", fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Button(
                            onClick = {
                                module.latestVariantUrl?.let { LaunchHelper.openUrl(context, it) } ?: onWebsite()
                                onDismiss()
                            },
                            modifier = Modifier
                                .weight(1.8f)
                                .height(50.dp),
                            shape = pillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.success,
                                contentColor = Color.Black,
                            ),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (module.latestVariantUrl != null) "Fast Install" else "Install", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (module.isInstalled) {
                    OutlinedButton(
                        onClick = onAppInfo,
                        modifier = Modifier
                            .weight(0.7f)
                            .height(50.dp),
                        shape = pillShape,
                        border = BorderStroke(GLASS_EDGE_WIDTH, colors.border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "App info", modifier = Modifier.size(20.dp))
                    }
                }

                OutlinedButton(
                    onClick = {
                        val url = if (module.isUpdateAvailable) {
                            module.latestVariantUrl ?: module.latestVersionUrl ?: module.apkMirrorMainPage
                        } else {
                            module.apkMirrorMainPage
                        }
                        LaunchHelper.openUrl(context, url)
                    },
                    modifier = Modifier
                        .weight(0.7f)
                        .height(50.dp),
                    shape = pillShape,
                    border = BorderStroke(GLASS_EDGE_WIDTH, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = "Open APKMirror", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun InfoTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val colors = BadlockThemeTokens.colors
    Box(
        modifier = modifier
            .lightweightGlassCard(
                shape = ContinuousCornerShape(16.dp),
                containerColor = if (highlight) colors.warningContainer.copy(alpha = 0.6f) else colors.card,
                borderColor = if (highlight) colors.warning.copy(alpha = 0.45f) else colors.border,
            )
            .padding(13.dp),
    ) {
        Column {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) colors.warning else colors.accentSoft,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) colors.warning else colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ClockfaceInstructionsDialog(
    onOpenWallpaperSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = BadlockThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = ContinuousCornerShape(26.dp),
        containerColor = if (colors.isDark) Color(0xFF14161D) else colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text("How to open Clockface", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "One UI hosts Clockface styles inside the Lock screen editor:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("1. Open Settings → Wallpaper and style.", style = MaterialTheme.typography.bodySmall)
                Text("2. Tap the Lock screen preview.", style = MaterialTheme.typography.bodySmall)
                Text("3. Tap the clock → Styles to pick a Clockface.", style = MaterialTheme.typography.bodySmall)
                Text(
                    "Tip: Opening LockStar and tapping the clock is even faster.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentSoft,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onOpenWallpaperSettings()
                    onDismiss()
                },
                shape = SquirclePillShape(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = Color.White),
            ) {
                Text("Open Editor", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = colors.textSecondary)
            }
        },
    )
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("Package name", text))
    Toast.makeText(context, "Copied $text", Toast.LENGTH_SHORT).show()
}

fun Modifier.shimmerEffect(): Modifier = composed {
    val colors = BadlockThemeTokens.colors
    var size by remember { mutableStateOf(IntSize.Zero) }
    val widthF = size.width.toFloat().coerceAtLeast(1f)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val startOffsetX by transition.animateFloat(
        initialValue = -1.5f * widthF,
        targetValue = 2.5f * widthF,
        animationSpec = infiniteRepeatable(
            animation = tween(1250, easing = FastOutSlowInEasing),
        ),
        label = "shimmerOffset",
    )

    val baseColor = colors.textPrimary.copy(alpha = if (colors.isDark) 0.05f else 0.06f)
    val highlightColor = colors.textPrimary.copy(alpha = if (colors.isDark) 0.14f else 0.13f)

    background(
        brush = Brush.linearGradient(
            colors = listOf(baseColor, highlightColor, baseColor),
            start = Offset(startOffsetX, 0f),
            end = Offset(startOffsetX + widthF, size.height.toFloat()),
        ),
    ).onGloballyPositioned {
        size = it.size
    }
}
