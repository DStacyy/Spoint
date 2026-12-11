package com.belajar.spoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.LiveWorkoutSnapshot
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutState
import com.belajar.spoint.ui.components.HoldToUnlockButton
import com.belajar.spoint.ui.theme.SoftCoral
import com.belajar.spoint.ui.theme.WarmAmber

@Composable
fun TrackScreen(
    snapshot: LiveWorkoutSnapshot,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSelectSport: (SportType) -> Unit,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onToggleLockMode: (Boolean) -> Unit,
    onStartWorkout: () -> Unit,
    onPauseManual: () -> Unit,
    onResumeManual: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (snapshot.state == WorkoutState.IDLE) {
        PreWorkoutContent(
            snapshot = snapshot,
            hasLocationPermission = hasLocationPermission,
            onRequestPermission = onRequestPermission,
            onSelectSport = onSelectSport,
            onToggleAutoSwitch = onToggleAutoSwitch,
            onStartWorkout = onStartWorkout,
            modifier = modifier
        )
    } else {
        ActiveWorkoutContent(
            snapshot = snapshot,
            onToggleAutoSwitch = onToggleAutoSwitch,
            onToggleLockMode = onToggleLockMode,
            onPauseManual = onPauseManual,
            onResumeManual = onResumeManual,
            onFinishWorkout = onFinishWorkout,
            modifier = modifier
        )
    }
}

@Composable
private fun PreWorkoutContent(
    snapshot: LiveWorkoutSnapshot,
    hasLocationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSelectSport: (SportType) -> Unit,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Spoint",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Siap bergerak offline hari ini?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GpsStatusPill(
                hasPermission = hasLocationPermission,
                gpsReady = snapshot.gpsReady,
                accuracy = snapshot.gpsAccuracyMeters
            )
        }

        if (!hasLocationPermission) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Izin Lokasi Diperlukan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Spoint memakai GPS perangkat secara offline untuk menghitung jarak dan kecepatan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onRequestPermission) {
                        Text("Berikan Izin Lokasi")
                    }
                }
            }
        }

        Text(
            text = "Pilih Mode Olahraga",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SportModeCard(
                title = "Bersepeda",
                subtitle = "Metrik km/jam",
                icon = Icons.Rounded.DirectionsBike,
                selected = snapshot.sportType == SportType.CYCLING,
                onClick = { onSelectSport(SportType.CYCLING) },
                modifier = Modifier.weight(1f)
            )
            SportModeCard(
                title = "Berlari",
                subtitle = "Metrik pace /km",
                icon = Icons.Rounded.DirectionsRun,
                selected = snapshot.sportType == SportType.RUNNING,
                onClick = { onSelectSport(SportType.RUNNING) },
                modifier = Modifier.weight(1f)
            )
        }

        // Auto Switch toggle card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto Switch",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Otomatis jeda saat berhenti dan lanjut saat bergerak kembali",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = snapshot.autoSwitchEnabled,
                    onCheckedChange = onToggleAutoSwitch
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = {
                if (hasLocationPermission) onStartWorkout() else onRequestPermission()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Mulai ${snapshot.sportType.label}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActiveWorkoutContent(
    snapshot: LiveWorkoutSnapshot,
    onToggleAutoSwitch: (Boolean) -> Unit,
    onToggleLockMode: (Boolean) -> Unit,
    onPauseManual: () -> Unit,
    onResumeManual: () -> Unit,
    onFinishWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showStopDialog by remember { mutableStateOf(false) }

    if (showStopDialog) {
        AlertDialog(
            onDismissRequest = { showStopDialog = false },
            title = { Text("Akhiri Sesi Olahraga?") },
            text = { Text("Sesi akan disimpan dan ringkasan beserta fun fact akan ditampilkan.") },
            confirmButton = {
                Button(
                    onClick = {
                        showStopDialog = false
                        onFinishWorkout()
                    }
                ) {
                    Text("Ya, Akhiri")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopDialog = false }) {
                    Text("Lanjut")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top status bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.sportType == SportType.CYCLING)
                            Icons.Rounded.DirectionsBike else Icons.Rounded.DirectionsRun,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = snapshot.sportType.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val stateText = when (snapshot.state) {
                        WorkoutState.RUNNING -> "Sedang Berjalan"
                        WorkoutState.PAUSED_AUTO -> "Auto-Pause (Berhenti)"
                        WorkoutState.PAUSED_MANUAL -> "Dijeda Manual"
                        WorkoutState.IDLE -> ""
                    }
                    val stateColor = when (snapshot.state) {
                        WorkoutState.RUNNING -> MaterialTheme.colorScheme.primary
                        WorkoutState.PAUSED_AUTO -> WarmAmber
                        WorkoutState.PAUSED_MANUAL -> SoftCoral
                        WorkoutState.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Text(
                        text = stateText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = stateColor
                    )
                }
            }

            if (snapshot.lockModeEnabled) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Terkunci",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Main Live Metrics
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = Formatters.formatDuration(snapshot.movingSeconds),
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "WAKTU BERGERAK  •  TOTAL ${Formatters.formatDuration(snapshot.elapsedSeconds)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveStatBox(
                    label = "JARAK",
                    value = Formatters.formatDistanceKm(snapshot.distanceMeters),
                    unit = "km",
                    modifier = Modifier.weight(1f)
                )
                LiveStatBox(
                    label = if (snapshot.sportType == SportType.CYCLING) "KECEPATAN" else "PACE SAAT INI",
                    value = if (snapshot.sportType == SportType.CYCLING)
                        Formatters.formatSpeedKmh(snapshot.currentSpeedKmh)
                    else
                        Formatters.formatPace(Formatters.speedToPaceSeconds(snapshot.currentSpeedKmh)),
                    unit = if (snapshot.sportType == SportType.CYCLING) "km/j" else "/km",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveStatBox(
                    label = "RATA-RATA",
                    value = if (snapshot.sportType == SportType.CYCLING)
                        Formatters.formatSpeedKmh(snapshot.avgSpeedKmh)
                    else
                        Formatters.formatPace(Formatters.speedToPaceSeconds(snapshot.avgSpeedKmh)),
                    unit = if (snapshot.sportType == SportType.CYCLING) "km/j" else "/km",
                    modifier = Modifier.weight(1f)
                )
                LiveStatBox(
                    label = "MAKSIMUM",
                    value = Formatters.formatSpeedKmh(snapshot.maxSpeedKmh),
                    unit = "km/j",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Controls
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Auto Switch",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (snapshot.lockModeEnabled) "Dipaksa aktif oleh Lock Mode"
                            else if (snapshot.autoSwitchEnabled) "Aktif mendeteksi gerak & henti"
                            else "Nonaktif (kontrol manual)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = snapshot.autoSwitchEnabled,
                        onCheckedChange = onToggleAutoSwitch,
                        enabled = !snapshot.lockModeEnabled
                    )
                }
            }

            if (snapshot.lockModeEnabled) {
                HoldToUnlockButton(
                    onUnlocked = { onToggleLockMode(false) }
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onToggleLockMode(true) },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Lock")
                    }

                    val isPaused = snapshot.state == WorkoutState.PAUSED_MANUAL ||
                        snapshot.state == WorkoutState.PAUSED_AUTO
                    Button(
                        onClick = { if (isPaused) onResumeManual() else onPauseManual() },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(
                            if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPaused) "Lanjut" else "Jeda")
                    }

                    Button(
                        onClick = { showStopDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SoftCoral),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Selesai")
                    }
                }
            }
        }
    }
}

@Composable
private fun SportModeCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface
        ),
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        else BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LiveStatBox(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun GpsStatusPill(
    hasPermission: Boolean,
    gpsReady: Boolean,
    accuracy: Float?
) {
    val bgColor = when {
        !hasPermission -> MaterialTheme.colorScheme.surfaceVariant
        gpsReady -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val text = when {
        !hasPermission -> "GPS Terkunci"
        gpsReady -> "GPS Siap (${accuracy?.toInt() ?: 0}m)"
        else -> "Mencari GPS..."
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (gpsReady) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = if (gpsReady) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium
        )
    }
}
