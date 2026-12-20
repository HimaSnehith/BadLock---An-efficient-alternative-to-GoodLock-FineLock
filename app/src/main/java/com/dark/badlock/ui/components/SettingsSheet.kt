package com.dark.badlock.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dark.badlock.data.GlassQuality
import com.dark.badlock.data.ThemeMode
import com.dark.badlock.logic.LaunchHelper
import com.dark.badlock.ui.theme.BadlockThemeTokens

private val SettingsSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val OptionCardShape = RoundedCornerShape(16.dp)
private val ActionPillShape = RoundedCornerShape(percent = 50)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    themeMode: ThemeMode,
    glassQuality: GlassQuality,
    onThemeModeChange: (ThemeMode) -> Unit,
    onGlassQualityChange: (GlassQuality) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = BadlockThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val versionName = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "3.1"
        }.getOrDefault("3.1")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SettingsSheetShape,
        containerColor = if (colors.isDark) Color(0xFF101218) else colors.surface,
        scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.35f),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colors.textMuted.copy(alpha = 0.5f), width = 40.dp)
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp, top = 4.dp),
        ) {
            Text(
                text = "Appearance & Performance",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tuned for smooth scrolling on all Galaxy devices",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "THEME",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(8.dp))
            PillSegmentedControl(
                options = ThemeMode.entries.map { it.label },
                selectedIndex = ThemeMode.entries.indexOf(themeMode),
                onSelect = { onThemeModeChange(ThemeMode.entries[it]) },
            )

            Spacer(Modifier.height(20.dp))

            Text(
                text = "GLASS QUALITY",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassQuality.entries.forEach { option ->
                    val selected = option == glassQuality
                    val icon = when (option) {
                        GlassQuality.LITE -> Icons.Rounded.Bolt
                        GlassQuality.FROSTED -> Icons.Rounded.BlurOn
                        GlassQuality.LENS -> Icons.Rounded.AutoAwesome
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(OptionCardShape)
                            .background(if (selected) colors.accentContainer else colors.card)
                            .border(
                                width = if (selected) 1.dp else GLASS_EDGE_WIDTH,
                                color = if (selected) colors.accent.copy(alpha = 0.65f) else colors.border,
                                shape = OptionCardShape,
                            )
                            .clickable { onGlassQualityChange(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) colors.accentSoft else colors.textSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) colors.textPrimary else colors.textPrimary.copy(alpha = 0.9f),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) colors.accentSoft else colors.textMuted,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        clearAllIconCaches(context)
                        onClearCache()
                        Toast.makeText(context, "Cache cleared — rescanning…", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = ActionPillShape,
                    border = BorderStroke(GLASS_EDGE_WIDTH, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear Cache", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        LaunchHelper.openUrl(
                            context,
                            "https://github.com/Dark-254/BadLock---An-efficient-alternative-to-GoodLock-FineLock",
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = ActionPillShape,
                    border = BorderStroke(GLASS_EDGE_WIDTH, colors.border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.textPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("GitHub", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = "Badlock v$versionName",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}
