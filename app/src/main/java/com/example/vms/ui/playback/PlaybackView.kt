package com.example.vms.ui.playback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.VmsColors
import com.example.vms.PlaybackUiState
import com.example.vms.VmsViewModel
import com.example.vms.playback.ExportPhase
import com.example.vms.playback.PlaybackData
import com.example.vms.playback.PlaybackEngine
import com.example.vms.ui.common.TvFocusStyle
import com.example.vms.ui.common.VmsToastPill
import com.example.vms.ui.common.tvFocusable

@Composable
fun PlaybackView(
    state: PlaybackUiState,
    vm: VmsViewModel,
    modifier: Modifier = Modifier,
) {
    val activeLayoutName = remember(state.activeLayoutIdx) {
        state.activeLayoutIdx?.let { idx -> PlaybackData.LAYOUT_PRESETS.getOrNull(idx)?.name }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VmsColors.SurfaceDim),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Collapsible Camera Panel
            if (state.panelOpen && !state.fullscreen) {
                CameraPanel(
                    state = state,
                    onSetTab = vm::setPlaybackPanelTab,
                    onOpenTimeDialog = vm::openTimeDialog,
                    onClearAll = vm::clearAllPlaybackTiles,
                    onSelectLayout = vm::selectPlaybackLayout,
                    onToggleDir = vm::togglePlaybackDir,
                    onAddCamera = vm::addPlaybackCamera,
                )
            }

            // Main Playback Stage
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Top Stage Header (hidden in fullscreen)
                    if (!state.fullscreen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .background(VmsColors.SurfaceLow.copy(alpha = 0.8f))
                                .border(1.dp, VmsColors.OutlineVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (!state.panelOpen) {
                                    Row(
                                        modifier = Modifier
                                            .tvFocusable(
                                                cornerRadius = 11.dp,
                                                style = TvFocusStyle.Subtle,
                                                tag = "playback_header_sources",
                                                onClick = vm::togglePlaybackPanel,
                                            )
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(VmsColors.SurfaceContainer)
                                            .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(11.dp))
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Rounded.Menu, "Sources", tint = VmsColors.OnSurface, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "Sources",
                                            color = VmsColors.OnSurface,
                                            fontFamily = SansFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }

                                if (state.soloTileId != null && state.tiles.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .tvFocusable(
                                                cornerRadius = 11.dp,
                                                style = TvFocusStyle.Subtle,
                                                tag = "playback_back_to_grid",
                                                onClick = { vm.togglePlaybackSolo(state.soloTileId) },
                                            )
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(VmsColors.PrimaryContainer)
                                            .border(1.dp, VmsColors.Primary, RoundedCornerShape(11.dp))
                                            .padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowBack,
                                            "Back to grid",
                                            tint = VmsColors.PrimaryBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Back to ${state.tiles.size}-Camera Grid",
                                            color = VmsColors.OnPrimaryContainer,
                                            fontFamily = SansFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }

                                Column {
                                    Text(
                                        text = activeLayoutName ?: if (state.tiles.isEmpty()) {
                                            "Playback Stage"
                                        } else {
                                            "Custom Camera Wall (${state.tiles.size})"
                                        },
                                        color = VmsColors.OnSurface,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    )
                                    if (state.timeRange != null) {
                                        Text(
                                            text = PlaybackEngine.formatDateHuman(state.timeRange.date),
                                            color = VmsColors.OnSurfaceVariant,
                                            fontFamily = MonoFontFamily,
                                            fontSize = 11.sp,
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "D-Pad Navigate · Enter Select · Space Play · Esc Back",
                                color = VmsColors.OnSurfaceVariant.copy(alpha = 0.72f),
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    // Stage Content
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(12.dp),
                    ) {
                        if (state.tiles.isEmpty()) {
                            // Empty state
                            Column(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(VmsColors.SurfaceLow)
                                    .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(22.dp))
                                    .padding(horizontal = 36.dp, vertical = 32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(VmsColors.SurfaceContainer)
                                        .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Movie,
                                        contentDescription = null,
                                        tint = VmsColors.PrimaryBright,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                Text(
                                    text = "Nothing playing yet",
                                    color = VmsColors.OnSurface,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                )
                                Text(
                                    text = "Select a layout preset or pick cameras from the directory, then set a time range.",
                                    color = VmsColors.OnSurfaceVariant,
                                    fontFamily = SansFontFamily,
                                    fontSize = 13.sp,
                                )
                                if (!state.panelOpen) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .tvFocusable(
                                                cornerRadius = 99.dp,
                                                style = TvFocusStyle.Standard,
                                                tag = "playback_empty_open_panel",
                                                onClick = vm::togglePlaybackPanel,
                                            )
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(VmsColors.Primary)
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = "Open Camera Panel",
                                            color = Color.White,
                                            fontFamily = DisplayFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                        )
                                    }
                                }
                            }
                        } else {
                            val soloTile = state.soloTileId?.let { id -> state.tiles.firstOrNull { it.id == id } }
                            if (soloTile != null) {
                                VideoTile(
                                    tile = soloTile,
                                    timeRange = state.timeRange,
                                    currentTimeSec = state.currentTimeSec,
                                    motionEnabled = state.motionEnabled,
                                    isSolo = true,
                                    isShaking = state.shakingTileId == soloTile.id,
                                    onToggleSolo = { vm.togglePlaybackSolo(soloTile.id) },
                                    onRemove = { vm.removePlaybackTile(soloTile.id) },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                val (cols, rows) = PlaybackEngine.computeGridDimensions(state.tiles.size)
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    for (r in 0 until rows) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            for (c in 0 until cols) {
                                                val idx = r * cols + c
                                                val tile = state.tiles.getOrNull(idx)
                                                if (tile != null) {
                                                    VideoTile(
                                                        tile = tile,
                                                        timeRange = state.timeRange,
                                                        currentTimeSec = state.currentTimeSec,
                                                        motionEnabled = state.motionEnabled,
                                                        isSolo = false,
                                                        isShaking = state.shakingTileId == tile.id,
                                                        onToggleSolo = { vm.togglePlaybackSolo(tile.id) },
                                                        onRemove = { vm.removePlaybackTile(tile.id) },
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                    )
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Floating CTA if tiles exist but timeRange is not yet set
                            if (state.timeRange == null) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 18.dp)
                                        .tvFocusable(
                                            cornerRadius = 999.dp,
                                            style = TvFocusStyle.Standard,
                                            tag = "playback_stage_set_time_cta",
                                            onClick = vm::openTimeDialog,
                                        )
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(VmsColors.Primary)
                                        .padding(horizontal = 22.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.AccessTime, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Set Playback Time for ${state.tiles.size} ${if (state.tiles.size == 1) "Camera" else "Cameras"}",
                                        color = Color.White,
                                        fontFamily = DisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                // Duplicate Warning Banner
                if (state.duplicateMessage != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 72.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(VmsColors.WarningContainer)
                            .border(1.dp, VmsColors.Warning, RoundedCornerShape(99.dp))
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .zIndex(35f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.WarningAmber, null, tint = VmsColors.Warning, modifier = Modifier.size(17.dp))
                        Text(
                            text = state.duplicateMessage,
                            color = VmsColors.OnWarningContainer,
                            fontFamily = SansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                        )
                    }
                }

                // Centered Action Bubble
                if (state.actionBubble != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 26.dp, vertical = 14.dp)
                            .zIndex(38f),
                    ) {
                        Text(
                            text = state.actionBubble,
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                    }
                }

                // Export Progress Pill
                if (state.exportPhase != ExportPhase.Idle) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 72.dp, end = 20.dp)
                            .width(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(VmsColors.SurfaceLow.copy(alpha = 0.96f))
                            .border(1.dp, VmsColors.Outline, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .zIndex(38f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.exportPhase == ExportPhase.Done) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = VmsColors.Emerald400, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Export ready ✓",
                                color = VmsColors.Emerald300,
                                fontFamily = SansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        } else {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Exporting clip…",
                                        color = VmsColors.OnSurface,
                                        fontFamily = SansFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                    )
                                    Text(
                                        text = "${state.exportProgress}%",
                                        color = VmsColors.PrimaryBright,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { state.exportProgress / 100f },
                                    color = VmsColors.Primary,
                                    trackColor = VmsColors.SurfaceHighest,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(99.dp)),
                                )
                            }
                        }
                    }
                }

                // Auto-hiding Playback HUD
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.tiles.isNotEmpty() && state.timeRange != null && state.hudVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(30f),
                ) {
                    PlaybackHud(
                        state = state,
                        onTogglePlayPause = vm::togglePlaybackPlayPause,
                        onSeekBy = vm::seekPlaybackBy,
                        onSeekTo = vm::seekPlaybackTo,
                        onToggleSpeedMenu = { vm.togglePlaybackSpeedMenu() },
                        onSelectRate = vm::setPlaybackRate,
                        onToggleReverse = vm::togglePlaybackReverse,
                        onOpenTimeDialog = vm::openTimeDialog,
                        onTogglePanel = vm::togglePlaybackPanel,
                        onToggleMotion = vm::togglePlaybackMotion,
                        onStartExport = vm::startPlaybackExport,
                        onToggleFullscreen = vm::togglePlaybackFullscreen,
                        onClearAll = vm::clearAllPlaybackTiles,
                        onHudFocusChanged = vm::setPlaybackHudFocused,
                    )
                }

                // Toast
                if (state.toast != null) {
                    VmsToastPill(
                        message = state.toast,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 70.dp)
                            .zIndex(45f),
                    )
                }
            }
        }

        // Modal Set Time Dialog
        if (state.timeDialogOpen) {
            SetTimeDialog(
                initialRange = state.timeRange,
                cameraCount = state.tiles.size,
                onDismiss = vm::closeTimeDialog,
                onApply = vm::applyTimeRange,
            )
        }
    }
}
