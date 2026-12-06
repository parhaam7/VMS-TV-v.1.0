package com.example.vms.ui.live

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ControlCamera
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.VmsColors
import com.example.vms.LiveUiState
import com.example.vms.VmsViewModel
import com.example.vms.live.LiveData
import com.example.vms.live.LiveEngine
import com.example.vms.live.LiveFormation
import com.example.vms.live.LivePanelView
import com.example.vms.live.StreamQuality
import com.example.vms.ui.common.TvFocusStyle
import com.example.vms.ui.common.VmsToastPill
import com.example.vms.ui.common.tvFocusable
import kotlin.math.roundToInt

@Composable
fun LiveView(
    state: LiveUiState,
    vm: VmsViewModel,
    modifier: Modifier = Modifier,
) {
    val formation = remember(state.formationId) { LiveEngine.getFormation(state.formationId) }
    val activeLayout = remember(state.layouts, state.activeLayoutId) {
        state.layouts.firstOrNull { it.id == state.activeLayoutId }
    }
    val isDirty = remember(activeLayout, state.formationId, state.slots) {
        LiveEngine.isLayoutDirty(activeLayout, state.formationId, state.slots)
    }
    val unreadAiCount = remember(state.aiEvents) { state.aiEvents.count { !it.read } }
    val camerasById = remember(state.cameras) { state.cameras.associateBy { it.id } }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(VmsColors.SurfaceDim),
    ) {
        // Collapsible Left Action Panel
        if (state.panelOpen && !state.fullscreen && state.soloSlotIdx == null) {
            LiveActionPanel(
                state = state,
                onSetPanelView = vm::setLivePanelView,
                onSetSourceTab = vm::setLiveSourceTab,
                onSelectLayout = { vm.selectLiveLayout(it) },
                onCameraSearchChange = vm::updateLiveCameraSearch,
                onCameraFilterChange = vm::setLiveCameraFilter,
                onToggleFavourite = vm::toggleCameraFavourite,
                onClickCamera = vm::assignOrFocusLiveCamera,
                onToggleSchedule = vm::toggleSchedule,
                onAiSearchChange = vm::updateLiveAiSearch,
                onAiCategoryChange = vm::setLiveAiCategory,
                onMarkAllAiRead = vm::markAllLiveAiRead,
                onClickAiEvent = vm::clickLiveAiEvent,
                onSetPtzSubTab = vm::setPtzSubTab,
                onSelectPtzCamera = vm::selectPtzCamera,
                onPtzPanTilt = vm::nudgePtzPanTilt,
                onPtzHome = vm::resetPtzHome,
                onPtzZoom = vm::nudgePtzZoom,
                onPtzIris = vm::nudgePtzIris,
                onPtzFocus = vm::nudgePtzFocus,
                onPtzVelocity = vm::setPtzVelocity,
                onApplyPtzPreset = vm::applyPtzPreset,
                onSavePtzPreset = vm::savePtzPreset,
                onDeletePtzPreset = vm::deletePtzPreset,
                onTogglePtzTour = vm::togglePtzTour,
            )
        }

        // Main Video Wall Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Header (hidden in solo mode)
                if (state.soloSlotIdx == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(VmsColors.SurfaceLow.copy(alpha = 0.84f))
                            .border(width = 1.dp, color = VmsColors.OutlineVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Left: Panel Collapse/Expand Button
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!state.fullscreen) {
                                HeaderIconButton(
                                    icon = if (state.panelOpen) Icons.Rounded.MenuOpen else Icons.Rounded.Menu,
                                    contentDesc = if (state.panelOpen) "Collapse side panel" else "Open side panel",
                                    tag = "live_toggle_panel",
                                    onClick = vm::toggleLivePanel,
                                )
                            }
                        }

                        // Center: Active Layout Pill or Schedule Stop Pill
                        val runningSchedule = state.schedules.firstOrNull { it.id == state.activeScheduleId }
                        if (runningSchedule != null) {
                            Row(
                                modifier = Modifier
                                    .tvFocusable(
                                        cornerRadius = 999.dp,
                                        style = TvFocusStyle.Standard,
                                        tag = "live_stop_schedule_pill",
                                        onClick = vm::stopSchedule,
                                    )
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(VmsColors.PrimaryContainer)
                                    .border(1.dp, VmsColors.Primary, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = "Stop Schedule",
                                    tint = VmsColors.PrimaryBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${runningSchedule.name} · Stop Schedule",
                                    color = VmsColors.OnPrimaryContainer,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .tvFocusable(
                                        cornerRadius = 999.dp,
                                        style = TvFocusStyle.Standard,
                                        tag = "live_layout_dropdown_button",
                                        onClick = { vm.toggleLiveLayoutMenu() },
                                    )
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(VmsColors.SurfaceContainer)
                                    .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Text(
                                    text = activeLayout?.name ?: "Custom Layout",
                                    color = VmsColors.OnSurface,
                                    fontFamily = DisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(VmsColors.SurfaceHighest)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = formation.label,
                                        color = VmsColors.OnSurfaceVariant,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    )
                                }
                                if (isDirty) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(VmsColors.Warning),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Wall formation options",
                                    tint = VmsColors.OnSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Right: AI, PTZ, Snapshot, Fullscreen
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // AI Button with unread count badge
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .tvFocusable(
                                        cornerRadius = 12.dp,
                                        style = TvFocusStyle.Subtle,
                                        tag = "live_header_ai",
                                        onClick = { vm.setLivePanelView(LivePanelView.Ai) },
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (state.panelOpen && state.panelView == LivePanelView.Ai) {
                                            VmsColors.PrimaryContainer
                                        } else {
                                            VmsColors.SurfaceContainer
                                        },
                                    )
                                    .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "AI Activity",
                                    tint = VmsColors.PrimaryBright,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "AI",
                                    color = VmsColors.OnSurface,
                                    fontFamily = SansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                                if (unreadAiCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(VmsColors.Primary)
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = unreadAiCount.toString(),
                                            color = Color.White,
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }

                            // PTZ Button (sky highlight when tour active)
                            val ptzActive = (state.panelOpen && state.panelView == LivePanelView.Ptz) || state.activeTourId != null
                            Row(
                                modifier = Modifier
                                    .height(40.dp)
                                    .tvFocusable(
                                        cornerRadius = 12.dp,
                                        style = TvFocusStyle.Subtle,
                                        tag = "live_header_ptz",
                                        onClick = { vm.setLivePanelView(LivePanelView.Ptz) },
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (ptzActive) VmsColors.Sky500.copy(alpha = 0.22f)
                                        else VmsColors.SurfaceContainer,
                                    )
                                    .border(
                                        1.dp,
                                        if (state.activeTourId != null) VmsColors.Sky400 else VmsColors.OutlineVariant,
                                        RoundedCornerShape(12.dp),
                                    )
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ControlCamera,
                                    contentDescription = "PTZ Control",
                                    tint = if (ptzActive) VmsColors.Sky300 else VmsColors.OnSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                                Text(
                                    text = "PTZ",
                                    color = if (ptzActive) VmsColors.Sky200 else VmsColors.OnSurface,
                                    fontFamily = SansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                )
                            }

                            // Snapshot
                            HeaderIconButton(
                                icon = Icons.Rounded.CameraAlt,
                                contentDesc = "Capture snapshot",
                                tag = "live_header_snapshot",
                                onClick = vm::triggerLiveSnapshot,
                            )

                            // Fullscreen
                            HeaderIconButton(
                                icon = if (state.fullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDesc = if (state.fullscreen) "Exit fullscreen" else "Enter fullscreen",
                                tag = "live_header_fullscreen",
                                onClick = vm::toggleLiveFullscreen,
                            )
                        }
                    }
                }

                // Video Wall Grid or Solo Camera
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(if (state.soloSlotIdx != null) 8.dp else 12.dp),
                ) {
                    val soloIdx = state.soloSlotIdx
                    if (soloIdx != null) {
                        val camId = state.slots.getOrNull(soloIdx)
                        val cam = camId?.let { camerasById[it] }
                        LiveTile(
                            slotIdx = soloIdx,
                            camera = cam,
                            showDetails = state.showDetails,
                            isSolo = true,
                            isPinged = state.pingSlotIdx == soloIdx,
                            snapshotFlash = state.snapshotFlash,
                            streamQuality = state.streamQuality,
                            liveClock = state.liveClock,
                            bandwidthTick = state.bandwidthTick,
                            ptzState = cam?.id?.let { state.ptzStates[it] },
                            onClickSlot = { vm.toggleLiveSolo(soloIdx) },
                            onRemoveSlot = { vm.removeLiveSlot(soloIdx) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LiveFormationGrid(
                            formation = formation,
                            gap = 10.dp,
                            modifier = Modifier.fillMaxSize(),
                        ) { cellIdx ->
                            val camId = state.slots.getOrNull(cellIdx)
                            val cam = camId?.let { camerasById[it] }
                            LiveTile(
                                slotIdx = cellIdx,
                                camera = cam,
                                showDetails = state.showDetails,
                                isSolo = false,
                                isPinged = state.pingSlotIdx == cellIdx,
                                snapshotFlash = state.snapshotFlash,
                                streamQuality = state.streamQuality,
                                liveClock = state.liveClock,
                                bandwidthTick = state.bandwidthTick,
                                ptzState = cam?.id?.let { state.ptzStates[it] },
                                onClickSlot = {
                                    if (cam == null) vm.clickEmptyLiveSlot(cellIdx)
                                    else vm.toggleLiveSolo(cellIdx)
                                },
                                onRemoveSlot = { vm.removeLiveSlot(cellIdx) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }

            // Layout Dropdown Popover (308dp wide)
            if (state.layoutMenuOpen) {
                LayoutOptionsPopover(
                    currentFormationId = state.formationId,
                    activeLayoutName = activeLayout?.name,
                    isDirty = isDirty,
                    showDetails = state.showDetails,
                    streamQuality = state.streamQuality,
                    onSelectFormation = vm::changeLiveFormation,
                    onToggleDetails = vm::toggleLiveShowDetails,
                    onToggleQuality = vm::toggleLiveStreamQuality,
                    onSaveChanges = vm::saveChangesToActiveLayout,
                    onSaveAsNew = vm::saveAsNewLiveLayout,
                    onRevert = vm::revertActiveLayout,
                    onCloseAll = vm::closeAllLiveCameras,
                    onDismiss = { vm.toggleLiveLayoutMenu(false) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 68.dp)
                        .zIndex(40f),
                )
            }

            // Toast Pill
            if (state.toast != null) {
                VmsToastPill(
                    message = state.toast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 22.dp)
                        .zIndex(45f),
                )
            }
        }
    }
}

/**
 * Exact CSS-Grid-equivalent custom Compose Layout supporting arbitrary colStart/colSpan/rowStart/rowSpan
 * for all 9 VMS formations (1x1, 1x2, 2x2, 1+2, 1+3, 2x3, 1+5, 3x3, 4x4).
 */
@Composable
private fun LiveFormationGrid(
    formation: LiveFormation,
    gap: Dp,
    modifier: Modifier = Modifier,
    cellContent: @Composable (Int) -> Unit,
) {
    Layout(
        content = {
            formation.cells.indices.forEach { idx ->
                cellContent(idx)
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val gapPx = gap.roundToPx()
        val totalW = constraints.maxWidth
        val totalH = constraints.maxHeight
        val cols = formation.cols.coerceAtLeast(1)
        val rows = formation.rows.coerceAtLeast(1)

        val cellW = (totalW - gapPx * (cols - 1)).toFloat() / cols
        val cellH = (totalH - gapPx * (rows - 1)).toFloat() / rows

        val placeables = measurables.mapIndexed { idx, measurable ->
            val spec = formation.cells[idx]
            val w = (cellW * spec.colSpan + gapPx * (spec.colSpan - 1)).roundToInt().coerceAtLeast(0)
            val h = (cellH * spec.rowSpan + gapPx * (spec.rowSpan - 1)).roundToInt().coerceAtLeast(0)
            measurable.measure(Constraints.fixed(w, h))
        }

        layout(totalW, totalH) {
            placeables.forEachIndexed { idx, placeable ->
                val spec = formation.cells[idx]
                val x = ((spec.colStart - 1) * (cellW + gapPx)).roundToInt()
                val y = ((spec.rowStart - 1) * (cellH + gapPx)).roundToInt()
                placeable.placeRelative(x, y)
            }
        }
    }
}

@Composable
private fun LayoutOptionsPopover(
    currentFormationId: String,
    activeLayoutName: String?,
    isDirty: Boolean,
    showDetails: Boolean,
    streamQuality: StreamQuality,
    onSelectFormation: (String) -> Unit,
    onToggleDetails: () -> Unit,
    onToggleQuality: () -> Unit,
    onSaveChanges: () -> Unit,
    onSaveAsNew: () -> Unit,
    onRevert: () -> Unit,
    onCloseAll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(308.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(VmsColors.SurfaceLow)
            .border(1.dp, VmsColors.Outline, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "WALL FORMATION",
                color = VmsColors.OnSurfaceVariant,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 0.8.sp,
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .tvFocusable(
                        cornerRadius = 8.dp,
                        style = TvFocusStyle.Subtle,
                        tag = "live_popover_close",
                        onClick = onDismiss,
                    )
                    .clip(RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Close menu", tint = VmsColors.OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }

        // 3x3 grid of the 9 formations
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LiveData.LIVE_FORMATIONS.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowItems.forEach { form ->
                        val selected = form.id == currentFormationId
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusable(
                                    cornerRadius = 11.dp,
                                    style = TvFocusStyle.Subtle,
                                    tag = "live_form_${form.id}",
                                    onClick = { onSelectFormation(form.id) },
                                )
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (selected) VmsColors.PrimaryContainer else VmsColors.SurfaceContainer,
                                )
                                .border(
                                    1.dp,
                                    if (selected) VmsColors.Primary else VmsColors.OutlineVariant,
                                    RoundedCornerShape(11.dp),
                                )
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = form.label,
                                color = if (selected) VmsColors.OnPrimaryContainer else VmsColors.OnSurface,
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = VmsColors.OutlineVariant)

        // Show camera HUD details toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusable(
                    cornerRadius = 10.dp,
                    style = TvFocusStyle.Subtle,
                    tag = "live_toggle_details",
                    onClick = onToggleDetails,
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Show camera HUD details",
                color = VmsColors.OnSurface,
                fontFamily = SansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
            Switch(
                checked = showDetails,
                onCheckedChange = { onToggleDetails() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = VmsColors.Primary,
                    uncheckedTrackColor = VmsColors.SurfaceHighest,
                ),
            )
        }

        // Stream quality toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusable(
                    cornerRadius = 10.dp,
                    style = TvFocusStyle.Subtle,
                    tag = "live_toggle_quality",
                    onClick = onToggleQuality,
                )
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Live stream quality",
                color = VmsColors.OnSurface,
                fontFamily = SansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(VmsColors.SurfaceHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = streamQuality.label,
                    color = VmsColors.PrimaryBright,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
            }
        }

        HorizontalDivider(color = VmsColors.OutlineVariant)

        if (isDirty && activeLayoutName != null) {
            PopoverActionRow(
                icon = Icons.Rounded.Save,
                label = "Save changes to $activeLayoutName",
                tag = "live_popover_save",
                onClick = onSaveChanges,
            )
        }
        PopoverActionRow(
            icon = Icons.Rounded.SaveAs,
            label = "Save as new layout",
            tag = "live_popover_save_new",
            onClick = onSaveAsNew,
        )
        if (isDirty && activeLayoutName != null) {
            PopoverActionRow(
                icon = Icons.Rounded.Restore,
                label = "Revert modifications",
                tag = "live_popover_revert",
                onClick = onRevert,
            )
        }
        PopoverActionRow(
            icon = Icons.Rounded.Close,
            label = "Close all cameras",
            tag = "live_popover_close_all",
            danger = true,
            onClick = onCloseAll,
        )
    }
}

@Composable
private fun PopoverActionRow(
    icon: ImageVector,
    label: String,
    tag: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusable(
                cornerRadius = 10.dp,
                style = TvFocusStyle.Subtle,
                tag = tag,
                onClick = onClick,
            )
            .clip(RoundedCornerShape(10.dp))
            .background(if (danger) VmsColors.PrimaryContainer.copy(alpha = 0.45f) else VmsColors.SurfaceContainer)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (danger) VmsColors.PrimaryBright else VmsColors.OnSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            color = if (danger) VmsColors.OnPrimaryContainer else VmsColors.OnSurface,
            fontFamily = SansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeaderIconButton(
    icon: ImageVector,
    contentDesc: String,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .tvFocusable(
                cornerRadius = 12.dp,
                style = TvFocusStyle.Subtle,
                tag = tag,
                onClick = onClick,
            )
            .clip(RoundedCornerShape(12.dp))
            .background(VmsColors.SurfaceContainer)
            .border(1.dp, VmsColors.OutlineVariant, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = VmsColors.OnSurface,
            modifier = Modifier.size(19.dp),
        )
    }
}
