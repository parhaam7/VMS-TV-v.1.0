package com.example.vms.ui.live

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SansFontFamily
import com.example.ui.theme.VmsColors
import com.example.vms.live.LiveCamera
import com.example.vms.live.LiveEngine
import com.example.vms.live.PtzState
import com.example.vms.live.StreamQuality
import com.example.vms.ui.common.TvFocusStyle
import com.example.vms.ui.common.tvFocusable
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private enum class RemoteStreamStatus {
    Connecting,
    Live,
    Offline,
}

private val ZagrosHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(2500, TimeUnit.MILLISECONDS)
        .readTimeout(2500, TimeUnit.MILLISECONDS)
        .build()
}

@Composable
fun LiveTile(
    slotIdx: Int,
    camera: LiveCamera?,
    showDetails: Boolean,
    isSolo: Boolean,
    isPinged: Boolean,
    snapshotFlash: Boolean,
    streamQuality: StreamQuality,
    liveClock: String,
    bandwidthTick: Int,
    ptzState: PtzState?,
    onClickSlot: () -> Unit,
    onRemoveSlot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    var isTileFocused by remember { mutableStateOf(false) }

    if (camera == null) {
        // Empty slot with dashed border
        Box(
            modifier = modifier
                .fillMaxSize()
                .tvFocusable(
                    cornerRadius = 16.dp,
                    style = TvFocusStyle.Tile,
                    tag = "live_slot_empty_$slotIdx",
                    onFocusedChange = { isTileFocused = it },
                    onClick = onClickSlot,
                )
                .clip(shape)
                .background(VmsColors.SurfaceLowest),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = VmsColors.OutlineVariant,
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    ),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(VmsColors.SurfaceContainer)
                        .border(1.dp, VmsColors.OutlineVariant, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Assign camera to slot ${slotIdx + 1}",
                        tint = VmsColors.OnSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = "Assign Camera · Slot ${slotIdx + 1}",
                    color = VmsColors.OnSurfaceVariant,
                    fontFamily = SansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                )
            }
        }
        return
    }

    // Remote Zagros stream state machine (mirrors Go2RtcVideo from HTML)
    var remoteBitmap by remember(camera.id) { mutableStateOf<ImageBitmap?>(null) }
    var remoteStatus by remember(camera.id, camera.online) {
        mutableStateOf(
            if (!camera.online) RemoteStreamStatus.Offline
            else if (camera.isLiveStream) RemoteStreamStatus.Connecting
            else RemoteStreamStatus.Live,
        )
    }

    LaunchedEffect(camera.id, camera.online, streamQuality) {
        if (!camera.isLiveStream || !camera.online || camera.imageUrl == null) {
            return@LaunchedEffect
        }
        remoteStatus = RemoteStreamStatus.Connecting
        val streamId = if (streamQuality == StreamQuality.Sub && camera.subStreamId != null) {
            camera.subStreamId
        } else {
            camera.streamId
        }
        val frameUrl = if (camera.streamBase != null && streamId != null) {
            "${camera.streamBase}/api/frame.jpeg?src=$streamId"
        } else {
            camera.imageUrl
        }

        while (true) {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder().url(frameUrl).build()
                    ZagrosHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val bytes = resp.body?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            } else null
                        } else null
                    }
                }.getOrNull()
            }
            if (bmp != null) {
                remoteBitmap = bmp
                remoteStatus = RemoteStreamStatus.Live
                delay(400L)
            } else {
                remoteStatus = RemoteStreamStatus.Offline
                delay(8000L)
            }
        }
    }

    val ptzZoom by animateFloatAsState(
        targetValue = (ptzState?.zoom ?: 1.0).toFloat(),
        animationSpec = tween(200),
        label = "ptz_zoom",
    )
    val ptzPanX by animateFloatAsState(
        targetValue = ((ptzState?.pan ?: 0.0) * -1.8).toFloat(),
        animationSpec = tween(200),
        label = "ptz_pan",
    )
    val ptzTiltY by animateFloatAsState(
        targetValue = ((ptzState?.tilt ?: 0.0) * 1.8).toFloat(),
        animationSpec = tween(200),
        label = "ptz_tilt",
    )

    val mbps = remember(camera.id, bandwidthTick, streamQuality) {
        LiveEngine.computeCameraMbps(camera, bandwidthTick, streamQuality)
    }

    val borderColor = when {
        isPinged -> VmsColors.PrimaryBright
        else -> VmsColors.OutlineVariant
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .tvFocusable(
                cornerRadius = 16.dp,
                style = TvFocusStyle.Tile,
                tag = "live_slot_${slotIdx}_${camera.id}",
                onFocusedChange = { isTileFocused = it },
                onClick = onClickSlot,
            )
            .clip(shape)
            .background(Color.Black)
            .border(if (isPinged) 2.5.dp else 1.dp, borderColor, shape),
    ) {
        // Video / Image Surface
        if (camera.localDrawableRes != null) {
            Image(
                painter = painterResource(id = camera.localDrawableRes),
                contentDescription = camera.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = ptzZoom
                        scaleY = ptzZoom
                        translationX = ptzPanX
                        translationY = ptzTiltY
                        alpha = if (camera.online) 1f else 0.25f
                    },
            )
        } else if (remoteBitmap != null) {
            Image(
                bitmap = remoteBitmap!!,
                contentDescription = camera.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // Subtle dark surveillance backdrop while connecting or offline
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF181920), Color(0xFF0A0A0D)),
                        ),
                    ),
            )
        }

        // Offline or Connecting center overlay
        if (!camera.online) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WifiOff,
                    contentDescription = "Camera offline",
                    tint = VmsColors.OnSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = "Stream offline · Attempting reconnect",
                    color = VmsColors.OnSurfaceVariant,
                    fontFamily = SansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                )
            }
        } else if (camera.isLiveStream && remoteBitmap == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (remoteStatus == RemoteStreamStatus.Connecting) {
                    CircularProgressIndicator(
                        color = VmsColors.PrimaryBright,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                    Text(
                        text = "Connecting live stream…",
                        color = VmsColors.OnSurface,
                        fontFamily = SansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = "Stream offline",
                        tint = VmsColors.Warning,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        text = "Stream offline · Auto-reconnecting",
                        color = VmsColors.OnSurfaceVariant,
                        fontFamily = SansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                    )
                    camera.ip?.let { ip ->
                        Text(
                            text = ip,
                            color = VmsColors.OnSurfaceVariant.copy(alpha = 0.7f),
                            fontFamily = MonoFontFamily,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
        }

        // Top & Bottom Scrims
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                    ),
                ),
        )

        // Top HUD Overlay
        if (showDetails) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val dotColor = when {
                            !camera.online -> VmsColors.Primary
                            camera.isLiveStream && remoteStatus != RemoteStreamStatus.Live -> VmsColors.Warning
                            else -> VmsColors.Emerald400
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = camera.name,
                            color = Color.White,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isSolo) 16.sp else 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (camera.ptz) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(VmsColors.Sky500.copy(alpha = 0.28f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = "PTZ",
                                    color = VmsColors.Sky200,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                )
                            }
                        }
                    }

                    val resText = if (isSolo) {
                        "${camera.resolution} · ${streamQuality.label.uppercase(Locale.US)}"
                    } else {
                        LiveEngine.formatCompactResolution(camera.resolution)
                    }
                    Text(
                        text = "$liveClock · ${String.format(Locale.US, "%.1f", mbps)} Mbps · $resText",
                        color = Color.White.copy(alpha = 0.78f),
                        fontFamily = MonoFontFamily,
                        fontSize = if (isSolo) 12.sp else 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val statusBadgeText = when {
                        !camera.online -> "OFFLINE"
                        camera.isLiveStream && remoteStatus == RemoteStreamStatus.Live -> "LIVE · RTC"
                        camera.isLiveStream && remoteStatus == RemoteStreamStatus.Connecting -> "SYNC"
                        camera.isLiveStream -> "OFFLINE"
                        else -> "LIVE · RTC"
                    }
                    val statusBg = when (statusBadgeText) {
                        "OFFLINE" -> VmsColors.PrimaryContainer.copy(alpha = 0.85f)
                        "SYNC" -> VmsColors.WarningContainer.copy(alpha = 0.85f)
                        else -> Color.Black.copy(alpha = 0.62f)
                    }
                    val statusFg = when (statusBadgeText) {
                        "OFFLINE" -> VmsColors.OnPrimaryContainer
                        "SYNC" -> VmsColors.OnWarningContainer
                        else -> VmsColors.Emerald400
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(99.dp))
                            .background(statusBg)
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(99.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = statusBadgeText,
                            color = statusFg,
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp,
                        )
                    }

                    if (!isSolo) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .tvFocusable(
                                    cornerRadius = 99.dp,
                                    style = TvFocusStyle.Subtle,
                                    tag = "live_slot_remove_$slotIdx",
                                    onClick = onRemoveSlot,
                                )
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close camera slot",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Focus Hint
        if (isTileFocused || isSolo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(99.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (isSolo) "OK / Back · Exit Solo" else "OK · Fullscreen Solo",
                    color = Color.White,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                )
            }
        }

        // Snapshot white camera flash
        if (snapshotFlash) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.72f)),
            )
        }
    }
}
