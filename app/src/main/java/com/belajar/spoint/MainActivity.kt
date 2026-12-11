package com.belajar.spoint

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.belajar.spoint.data.AppStringsProvider
import com.belajar.spoint.data.SettingsStore
import com.belajar.spoint.data.WorkoutDatabaseHelper
import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.model.WorkoutState
import com.belajar.spoint.tracking.WorkoutForegroundService
import com.belajar.spoint.tracking.WorkoutTrackerEngine
import com.belajar.spoint.ui.screens.HistoryScreen
import com.belajar.spoint.ui.screens.PhotoOverlayEditorScreen
import com.belajar.spoint.ui.screens.SettingsScreen
import com.belajar.spoint.ui.screens.SummaryScreen
import com.belajar.spoint.ui.screens.TrackScreen
import com.belajar.spoint.ui.share.ShareCardRenderer
import com.belajar.spoint.ui.theme.SpointTheme
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpointApp()
        }
    }
}

@Composable
private fun SpointApp() {
    val context = LocalContext.current
    val engine = remember { WorkoutTrackerEngine.getInstance(context) }
    val dbHelper = remember { WorkoutDatabaseHelper(context) }
    val settingsStore = remember { SettingsStore(context) }

    val snapshot by engine.snapshot.collectAsState()
    val themeMode by settingsStore.themeMode.collectAsState()
    val sensitivity by settingsStore.sensitivity.collectAsState()
    val language by settingsStore.language.collectAsState()
    val voiceCoachEnabled by settingsStore.voiceCoachEnabled.collectAsState()
    val countdownSeconds by settingsStore.countdownSeconds.collectAsState()
    val strings = remember(language) { AppStringsProvider.get(language) }
    val taglineSeed = remember { kotlin.random.Random.nextInt(1000) }
    val tagline = remember(language, taglineSeed) { AppStringsProvider.pickTagline(language, taglineSeed) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeSummary by remember { mutableStateOf<WorkoutSession?>(null) }
    var overlayPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var sessions by remember { mutableStateOf(dbHelper.getAllSessions()) }

    fun checkLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    var hasLocationPermission by remember { mutableStateOf(checkLocationPermission()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasLocationPermission = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            checkLocationPermission()
        if (hasLocationPermission) {
            engine.startGpsWarmup()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            overlayPhotoUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            overlayPhotoUri = pendingCameraUri
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = dbHelper.exportAllToJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                val msg = if (language == AppLanguage.INDONESIAN)
                    "Riwayat berhasil diekspor (${sessions.size} sesi)"
                else "History exported (${sessions.size} sessions)"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: ""
                dbHelper.importFromJson(json)
            }.onSuccess { count ->
                sessions = dbHelper.getAllSessions()
                val msg = if (language == AppLanguage.INDONESIAN)
                    "Berhasil mengimpor $count sesi baru"
                else "Imported $count new sessions"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Invalid backup file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchCameraCapture() {
        val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(camDir, "spoint_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        }
    }

    fun openCameraWithPermission() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun openGalleryPicker() {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun requestRequiredPermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    BackHandler(enabled = activeSummary != null && overlayPhotoUri == null) {
        activeSummary = null
        sessions = dbHelper.getAllSessions()
    }

    BackHandler(enabled = activeSummary == null && snapshot.state != WorkoutState.IDLE) {
        if (snapshot.state == WorkoutState.COUNTDOWN) {
            engine.cancelCountdown()
            WorkoutForegroundService.stop(context)
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            engine.startGpsWarmup()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            engine.stopGpsWarmupIfIdle()
        }
    }

    SpointTheme(themeMode = themeMode) {
        val showBottomBar = activeSummary == null &&
            overlayPhotoUri == null &&
            snapshot.state == WorkoutState.IDLE

        Scaffold(
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            icon = { Icon(Icons.AutoMirrored.Rounded.DirectionsBike, contentDescription = null) },
                            label = { Text(strings.tabWorkout) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 1,
                            onClick = {
                                sessions = dbHelper.getAllSessions()
                                selectedTab = 1
                            },
                            icon = { Icon(Icons.Rounded.History, contentDescription = null) },
                            label = { Text(strings.tabHistory) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            label = { Text(strings.tabSettings) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            val currentSummary = activeSummary
            val currentOverlayUri = overlayPhotoUri

            if (currentSummary != null && currentOverlayUri != null) {
                PhotoOverlayEditorScreen(
                    session = currentSummary,
                    photoUri = currentOverlayUri,
                    strings = strings,
                    language = language,
                    onPickGallery = { openGalleryPicker() },
                    onTakeCamera = { openCameraWithPermission() },
                    onBack = { overlayPhotoUri = null },
                    modifier = Modifier.padding(innerPadding)
                )
            } else if (currentSummary != null) {
                SummaryScreen(
                    session = currentSummary,
                    strings = strings,
                    language = language,
                    onRenameTitle = { newTitle ->
                        dbHelper.updateTitle(currentSummary.id, newTitle)
                        val updated = currentSummary.copy(title = newTitle)
                        activeSummary = updated
                        sessions = dbHelper.getAllSessions()
                    },
                    onShareCard = {
                        ShareCardRenderer.shareSessionCard(context, currentSummary, language)
                    },
                    onSaveCardToGallery = {
                        val saved = ShareCardRenderer.saveSessionCardToGallery(context, currentSummary, language)
                        Toast.makeText(
                            context,
                            if (saved) strings.savedToGalleryMsg else strings.saveFailedMsg,
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSharePhotoGallery = { openGalleryPicker() },
                    onSharePhotoCamera = { openCameraWithPermission() },
                    onClose = {
                        activeSummary = null
                        sessions = dbHelper.getAllSessions()
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            } else {
                when (selectedTab) {
                    0 -> TrackScreen(
                        snapshot = snapshot,
                        strings = strings,
                        tagline = tagline,
                        language = language,
                        voiceCoachEnabled = voiceCoachEnabled,
                        countdownSeconds = countdownSeconds,
                        hasLocationPermission = hasLocationPermission,
                        onRequestPermission = { requestRequiredPermissions() },
                        onSelectSport = { engine.selectSportType(it) },
                        onToggleAutoSwitch = { engine.setAutoSwitchEnabled(it) },
                        onToggleVoiceCoach = { settingsStore.setVoiceCoachEnabled(it) },
                        onSelectCountdown = { settingsStore.setCountdownSeconds(it) },
                        onToggleLockMode = { engine.setLockModeEnabled(it) },
                        onStartWorkout = {
                            WorkoutForegroundService.start(context)
                            engine.startWorkout(snapshot.sportType, snapshot.autoSwitchEnabled, countdownSeconds)
                        },
                        onSkipCountdown = { engine.skipCountdown() },
                        onCancelCountdown = {
                            engine.cancelCountdown()
                            WorkoutForegroundService.stop(context)
                        },
                        onPauseManual = { engine.pauseManual() },
                        onResumeManual = { engine.resumeManual() },
                        onFinishWorkout = {
                            val saved = engine.finishWorkout()
                            WorkoutForegroundService.stop(context)
                            sessions = dbHelper.getAllSessions()
                            if (saved != null) {
                                activeSummary = saved
                            }
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                    1 -> HistoryScreen(
                        sessions = sessions,
                        strings = strings,
                        language = language,
                        onSelectSession = { activeSummary = it },
                        onDeleteSession = { id ->
                            dbHelper.deleteSession(id)
                            sessions = dbHelper.getAllSessions()
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                    2 -> SettingsScreen(
                        strings = strings,
                        language = language,
                        themeMode = themeMode,
                        sensitivity = sensitivity,
                        voiceCoachEnabled = voiceCoachEnabled,
                        onSelectLanguage = { settingsStore.setLanguage(it) },
                        onSelectTheme = { settingsStore.setThemeMode(it) },
                        onSelectSensitivity = { settingsStore.setSensitivity(it) },
                        onToggleVoiceCoach = { settingsStore.setVoiceCoachEnabled(it) },
                        onExportHistory = {
                            exportJsonLauncher.launch("spoint_backup_${System.currentTimeMillis()}.json")
                        },
                        onImportHistory = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
