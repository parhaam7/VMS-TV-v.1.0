package com.example.vms.ui.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.VmsColors
import com.example.vms.PlaybackUiState
import com.example.vms.playback.PlaybackData
import com.example.vms.playback.PlaybackEngine
import com.example.vms.ui.common.TvFocusStyle
import com.example.vms.ui.common.tvFocusable
import kotlin.math.abs

@Composable
fun PlaybackHud(
    state: PlaybackUiState,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Double) -> Unit,
    onSeekTo: (Double) -> Unit,
    onToggleSpeedMenu: () -> Unit,
    onSelectRate: (Double) -> Unit,
    onToggleReverse: () -> Unit,
    onOpenTimeDialog: () -> Unit,
    onTogglePanel: () -> Unit,
    onToggleMotion: () -> Unit,
    onStartExport: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClearAll: () -> Unit,
    onHudFocusChanged: (Boolean, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val range = state.timeRange ?: return
    val minSec = PlaybackEngine.toSeconds(range.from)
    val maxSec = PlaybackEngine.toSeconds(range.to)
    val span = (maxSec - minSec).coerceAtLeast(1.0)
    val progress = ((state.currentTimeSec - minSec) / span).coerceIn(0.0, 1.0).toFloat()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Floating Speed Menu (isolated modal window so underlying controls cannot be clicked/focused)
        if (state.speedMenuOpen) {
            val activeRateRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(50)
                runCatching { activeRateRequester.requestFocus() }
            }
            Dialog(
                onDismissRequest = onToggleSpeedMenu,
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggleSpeedMenu,
                        )
                        .padding(bottom = 128.dp),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(VmsColors.SurfaceLow.copy(alpha = 0.98f))
                            .border(1.dp, VmsColors.Outline, RoundedCornerShape(14.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                            )
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PlaybackData.PLAYBACK_RATES.forEach { rate ->
                            val selected = abs(state.playbackRate - rate) < 0.001
                            Box(
                                modifier = Modifier
                                    .then(if (selected) Modifier.focusRequester(activeRateRequester) else Modifier)
                                    .tvFocusable(
                                        cornerRadius = 10.dp,
                                        style = TvFocusStyle.Standard,
                                        tag = "playback_speed_${rate}",
                                        onFocusedChange = { onHudFocusChanged(it, "Speed ${PlaybackEngine.formatRateLabel(rate)}") },
                                        onClick = { onSelectRate(rate) },
                                    )
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) VmsColors.Primary else VmsColors.SurfaceContainer)
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    text = PlaybackEngine.formatRateLabel(rate),
                                    color = if (selected) Color.White else VmsColors.OnSurface,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Main Glassmorphic HUD Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(VmsColors.SurfaceLow.copy(alpha = 0.92f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Scrubbable Timeline Row (Left/Right D-pad seeks ±10s when focused!)
            var trackWidthPx by remember { mutableStateOf(1) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = PlaybackEngine.formatTimeHM(range.from),
                    color = VmsColors.OnSurfaceVariant,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .tvFocusable(
                            cornerRadius = 10.dp,
                            style = TvFocusStyle.Subtle,
                            tag = "playback_timeline_scrubber",
                            onFocusedChange = { onHudFocusChanged(it, "Timeline · Left/Right ±10s") },
                            onKeyEvent = { ev ->
                                if (ev.type == KeyEventType.KeyDown) {
                                    when (ev.key) {
                                        Key.DirectionLeft -> {
                                            onSeekBy(-10.0)
                                            true
                                        }
                                        Key.DirectionRight -> {
                                            onSeekBy(10.0)
                                            true
                                        }
                                        else -> false
                                    }
                                } else false
                            },
                            onClick = onTogglePlayPause,
                        )
                        .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
                        .pointerInput(minSec, span) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                                onSeekTo(minSec + frac * span)
                            }
                        }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Track Background
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(VmsColors.SurfaceHighest),
                    )
                    // Progress Gradient Fill
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.01f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(VmsColors.Primary, VmsColors.PrimaryBright),
                                ),
                            ),
                    )
                    // Playhead Knob
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (progress > 0.005f) {
                            Spacer(modifier = Modifier.weight(progress))
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, VmsColors.Primary, CircleShape),
                        )
                        if (1f - progress > 0.005f) {
                            Spacer(modifier = Modifier.weight(1f - progress))
                        }
                    }
                }

                Text(
                    text = PlaybackEngine.formatTimeHM(range.to),
                    color = VmsColors.OnSurfaceVariant,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                )
            }

            // Bottom Control Row: Left Readout | Center Transport | Right Tools
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Left Readout
                Column(modifier = Modifier.width(220.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Text(
                            text = PlaybackEngine.formatSecondsHMS(state.currentTimeSec),
                            color = VmsColors.OnSurface,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        Text(
                            text = "· ${PlaybackEngine.formatRateLabel(state.playbackRate)}",
                            color = VmsColors.PrimaryBright,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                        if (state.isReverse) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(VmsColors.WarningContainer)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "REV",
                                    color = VmsColors.OnWarningContainer,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }
                    Text(
                        text = state.focusedControlHint ?: PlaybackEngine.formatDateHuman(range.date),
                        color = VmsColors.OnSurfaceVariant,
                        fontFamily = SansFontFamily,
                        fontSize = 11.sp,
                    )
                }

                // Center Transport Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Speed Button
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .tvFocusable(
                                cornerRadius = 11.dp,
                                style = TvFocusStyle.Standard,
                                tag = "playback_hud_speed",
                                onFocusedChange = { onHudFocusChanged(it, "Playback speed") },
                                onClick = onToggleSpeedMenu,
                            )
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (state.speedMenuOpen) VmsColors.SurfaceHighest else VmsColors.SurfaceContainer)
                            .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(11.dp))
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = PlaybackEngine.formatRateLabel(state.playbackRate),
                            color = VmsColors.OnSurface,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }

                    HudIconButton(
                        icon = Icons.Rounded.Replay10,
                        desc = "Rewind 10 seconds",
                        tag = "playback_hud_back10",
                        onFocused = { onHudFocusChanged(it, "Seek −10 s") },
                        onClick = { onSeekBy(-10.0) },
                    )

                    // Primary Red Circular Play/Pause Button
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .tvFocusable(
                                cornerRadius = 999.dp,
                                style = TvFocusStyle.Standard,
                                tag = "playback_hud_play_pause",
                                onFocusedChange = { onHudFocusChanged(it, if (state.isPlaying) "Pause" else "Play") },
                                onClick = onTogglePlayPause,
                            )
                            .clip(CircleShape)
                            .background(VmsColors.Primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    HudIconButton(
                        icon = Icons.Rounded.Forward30,
                        desc = "Forward 30 seconds",
                        tag = "playback_hud_fwd30",
                        onFocused = { onHudFocusChanged(it, "Seek +30 s") },
                        onClick = { onSeekBy(30.0) },
                    )

                    HudIconButton(
                        icon = Icons.Rounded.FastRewind,
                        desc = "Reverse playback",
                        tag = "playback_hud_reverse",
                        active = state.isReverse,
                        onFocused = { onHudFocusChanged(it, "Toggle Reverse") },
                        onClick = onToggleReverse,
                    )
                }

                // Right Tools
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HudIconButton(
                        icon = Icons.Rounded.AccessTime,
                        desc = "Set Time",
                        tag = "playback_hud_time",
                        onFocused = { onHudFocusChanged(it, "Set Playback Time") },
                        onClick = onOpenTimeDialog,
                    )
                    HudIconButton(
                        icon = if (state.panelOpen) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                        desc = "Toggle Panel",
                        tag = "playback_hud_panel",
                        onFocused = { onHudFocusChanged(it, "Toggle Sources Panel") },
                        onClick = onTogglePanel,
                    )
                    HudIconButton(
                        icon = Icons.Rounded.ShowChart,
                        desc = "Motion Chart",
                        tag = "playback_hud_motion",
                        active = state.motionEnabled,
                        onFocused = { onHudFocusChanged(it, "Motion Chart Overlay") },
                        onClick = onToggleMotion,
                    )
                    HudIconButton(
                        icon = Icons.Rounded.Download,
                        desc = "Export Clip",
                        tag = "playback_hud_export",
                        onFocused = { onHudFocusChanged(it, "Export Footage") },
                        onClick = onStartExport,
                    )
                    HudIconButton(
                        icon = if (state.fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                        desc = "Fullscreen",
                        tag = "playback_hud_fullscreen",
                        active = state.fullscreen,
                        onFocused = { onHudFocusChanged(it, "Toggle Fullscreen") },
                        onClick = onToggleFullscreen,
                    )
                    HudIconButton(
                        icon = Icons.Rounded.DeleteOutline,
                        desc = "Clear All",
                        tag = "playback_hud_clear",
                        onFocused = { onHudFocusChanged(it, "Clear All Cameras") },
                        onClick = onClearAll,
                    )
                }
            }
        }
    }
}

@Composable
private fun HudIconButton(
    icon: ImageVector,
    desc: String,
    tag: String,
    active: Boolean = false,
    onFocused: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .tvFocusable(
                cornerRadius = 11.dp,
                style = TvFocusStyle.Standard,
                tag = tag,
                onFocusedChange = onFocused,
                onClick = onClick,
            )
            .clip(RoundedCornerShape(11.dp))
            .background(if (active) VmsColors.PrimaryContainer else VmsColors.SurfaceContainer)
            .border(
                1.dp,
                if (active) VmsColors.Primary else VmsColors.OutlineVariant,
                RoundedCornerShape(11.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (active) VmsColors.OnPrimaryContainer else VmsColors.OnSurface,
            modifier = Modifier.size(19.dp),
        )
    }
}
