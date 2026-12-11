package com.belajar.spoint.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.ui.share.OverlayGeometry
import com.belajar.spoint.ui.share.OverlayStylePreset
import com.belajar.spoint.ui.share.PhotoOverlayRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun PhotoOverlayEditorScreen(
    session: WorkoutSession,
    photoUri: Uri,
    onPickGallery: () -> Unit,
    onTakeCamera: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val bitmapState by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
        value = withContext(Dispatchers.IO) {
            PhotoOverlayRenderer.loadOrientedBitmap(context, photoUri)
        }
    }

    var preset by remember { mutableStateOf(OverlayStylePreset.WHITE_CLEAN) }
    var centerX by remember { mutableFloatStateOf(0.5f) }
    var centerY by remember { mutableFloatStateOf(0.78f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E1310))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color.White
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Overlay Foto",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Geser statistik • Ketuk lingkaran warna",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Photo Canvas Area (preserves original photo aspect ratio)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            val loadedBitmap = bitmapState
            if (loadedBitmap == null) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            } else {
                val aspect = (loadedBitmap.width.toFloat() / loadedBitmap.height.toFloat())
                    .coerceIn(0.4f, 2.5f)

                BoxWithConstraints(
                    modifier = Modifier
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    val containerWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                    val containerHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
                    val boxWidthDp = maxWidth * 0.84f
                    val boxWidthPx = containerWidthPx * 0.84f
                    val boxHeightPx = with(LocalDensity.current) { 96.dp.toPx() }

                    Image(
                        bitmap = loadedBitmap.asImageBitmap(),
                        contentDescription = "Foto olahraga",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    val (clampedX, clampedY) = OverlayGeometry.clampCenter(
                        centerX,
                        centerY,
                        (boxWidthPx / 2f) / containerWidthPx,
                        (boxHeightPx / 2f) / containerHeightPx
                    )
                    val offsetX = (clampedX * containerWidthPx - boxWidthPx / 2f).roundToInt()
                    val offsetY = (clampedY * containerHeightPx - boxHeightPx / 2f).roundToInt()

                    val textColor = Color(preset.textColorArgb)
                    val bgColor = preset.backdropColorArgb?.let { Color(it) } ?: Color.Transparent
                    val shadow = preset.shadowColorArgb?.let {
                        Shadow(color = Color(it), offset = Offset(0f, 2f), blurRadius = 6f)
                    }

                    Column(
                        modifier = Modifier
                            .offset { IntOffset(offsetX, offsetY) }
                            .width(boxWidthDp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bgColor)
                            .pointerInput(containerWidthPx, containerHeightPx) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val nextX = centerX + dragAmount.x / containerWidthPx
                                    val nextY = centerY + dragAmount.y / containerHeightPx
                                    val (nx, ny) = OverlayGeometry.clampCenter(
                                        nextX,
                                        nextY,
                                        (boxWidthPx / 2f) / containerWidthPx,
                                        (boxHeightPx / 2f) / containerHeightPx
                                    )
                                    centerX = nx
                                    centerY = ny
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (session.sportType == SportType.CYCLING)
                                    Icons.Rounded.DirectionsBike else Icons.Rounded.DirectionsRun,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SPOINT • ${session.sportType.label.uppercase()}",
                                style = TextStyle(
                                    color = textColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    shadow = shadow
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OverlayStatCol(
                                icon = Icons.Outlined.LocationOn,
                                label = "Jarak",
                                value = "${Formatters.formatDistanceKm(session.distanceMeters)} km",
                                color = textColor,
                                shadow = shadow,
                                modifier = Modifier.weight(1f)
                            )
                            OverlayStatCol(
                                icon = Icons.Outlined.Timer,
                                label = "Waktu",
                                value = Formatters.formatDurationReadable(session.movingSeconds),
                                color = textColor,
                                shadow = shadow,
                                modifier = Modifier.weight(1f)
                            )
                            OverlayStatCol(
                                icon = Icons.Outlined.Speed,
                                label = if (session.sportType == SportType.CYCLING) "Avg Speed" else "Avg Pace",
                                value = Formatters.formatPrimaryMetric(session.sportType, session.avgSpeedKmh),
                                color = textColor,
                                shadow = shadow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls Bar
        Surface(
            color = Color(0xFF171E1A),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // IG Story-like Color Swatch Circle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { preset = preset.next() }
                        .padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(preset.swatchColorArgb))
                            .border(2.dp, Color.White, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Warna",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedIconButton(onClick = onPickGallery) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Galeri", tint = Color.White)
                    }
                    OutlinedIconButton(onClick = onTakeCamera) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Kamera", tint = Color.White)
                    }
                    Button(
                        enabled = bitmapState != null,
                        onClick = {
                            bitmapState?.let { bmp ->
                                PhotoOverlayRenderer.renderAndShare(
                                    context = context,
                                    sourceBitmap = bmp,
                                    session = session,
                                    preset = preset,
                                    normalizedCenterX = centerX,
                                    normalizedCenterY = centerY
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan")
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayStatCol(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    color: Color,
    shadow: Shadow?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color.copy(alpha = 0.85f),
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = TextStyle(
                    color = color.copy(alpha = 0.85f),
                    fontSize = 10.sp,
                    shadow = shadow
                )
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = TextStyle(
                color = color,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                shadow = shadow
            ),
            maxLines = 1
        )
    }
}
