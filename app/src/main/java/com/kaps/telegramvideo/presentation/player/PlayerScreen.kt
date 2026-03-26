package com.kaps.telegramvideo.presentation.player

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.*
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mkv.MatroskaExtractor
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.kaps.telegramvideo.data.remote.ProxyStats
import com.kaps.telegramvideo.presentation.common.toReadableSize
import kotlinx.coroutines.delay

// ─── Screen entry point ──────────────────────────────────────────────────────

@Composable
fun PlayerScreen(
    navController: NavController,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.playerState.collectAsState()
    val proxyStats by viewModel.proxyStats.collectAsState()
    var showDebug by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val window = (context as Activity).window
        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
        val originalOrientation = context.requestedOrientation
        context.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            context.requestedOrientation = originalOrientation
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        when (val state = uiState) {
            is PlayerState.Loading -> LoadingScreen()
            is PlayerState.Ready -> VideoPlayer(
                uri = state.uri,
                mimeType = state.mimeType,
                title = viewModel.videoTitle,
                proxyStats = proxyStats,
                showDebug = showDebug,
                onBack = { navController.popBackStack() },
                onToggleDebug = { showDebug = !showDebug }
            )
            is PlayerState.Error -> ErrorScreen(
                message = state.message,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

// ─── Loading & Error ──────────────────────────────────────────────────────────

@Composable
private fun LoadingScreen() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(color = Color(0xFF6C63FF), strokeWidth = 3.dp)
        Spacer(Modifier.height(12.dp))
        Text("Connecting to stream…", color = Color.Gray, fontSize = 14.sp)
    }
}

@Composable
private fun ErrorScreen(message: String, onBack: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
        Icon(Icons.Default.Warning, null, tint = Color(0xFFFF6B6B), modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(message, color = Color.White, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF))
        ) { Text("Go Back") }
    }
}

// ─── Main Video Player ────────────────────────────────────────────────────────

@Composable
fun VideoPlayer(
    uri: String,
    mimeType: String?,
    title: String,
    proxyStats: ProxyStats,
    showDebug: Boolean,
    onBack: () -> Unit,
    onToggleDebug: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // ── State ──
    var isBuffering by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var showControls by remember { mutableStateOf(true) }
    var volumeLevel by remember { mutableFloatStateOf(1.0f) }
    var brightnessLevel by remember { mutableFloatStateOf(-1f) }  // -1 = system default
    var showVolumeHint by remember { mutableStateOf(false) }
    var volumeResetKey by remember { mutableIntStateOf(0) }
    var showBrightnessHint by remember { mutableStateOf(false) }
    var brightnessResetKey by remember { mutableIntStateOf(0) }
    var showTrackDialog by remember { mutableStateOf(false) }
    var currentTracks by remember { mutableStateOf(androidx.media3.common.Tracks.EMPTY) }
    var selectedAudioTrackIndex by remember { mutableIntStateOf(0) }
    var isCaptionsEnabled by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableLongStateOf(0L) }
    var totalDuration by remember { mutableLongStateOf(0L) }
    var isDraggingSlider by remember { mutableStateOf(false) }

    // ── Auto-hide controls ──
    var controlsResetKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(controlsResetKey, isPlaying) {
        if (showControls && isPlaying) {
            delay(4000)
            showControls = false
        }
    }

    // ── ExoPlayer setup ──
    val exoPlayer = remember {
        // FIX: Use DefaultHttpDataSource with high timeout to prevent IO_NETWORK_CONNECTION_TIMEOUT
        val httpDataSourceFactory = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(30_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)

        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)

        val extractorsFactory = DefaultExtractorsFactory()
            .setConstantBitrateSeekingEnabled(true)
            .setMatroskaExtractorFlags(MatroskaExtractor.FLAG_DISABLE_SEEK_FOR_CUES)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 60_000, 3_000, 5_000)
            .build()

        ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .build().apply {
                playWhenReady = true
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT

                // Disable subtitles by default
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()

                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(state: Int) {
                        isBuffering = state == Player.STATE_BUFFERING
                    }
                    override fun onIsPlayingChanged(playing: Boolean) {
                        isPlaying = playing
                    }
                    override fun onTracksChanged(tracks: Tracks) {
                        currentTracks = tracks
                        // Find current selected audio
                        val audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                        selectedAudioTrackIndex = audioGroups.indexOfFirst { it.isSelected }.coerceAtLeast(0)
                        
                        // Check if captions are on
                        val textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                        isCaptionsEnabled = textGroups.any { it.isSelected }
                    }
                })

                // Set media source
                val mediaItem = MediaItem.Builder()
                    .setUri(uri)
                    .setMimeType(mimeType ?: "video/*")
                    .build()

                setMediaSource(
                    ProgressiveMediaSource.Factory(dataSourceFactory, extractorsFactory)
                        .createMediaSource(mediaItem)
                )
                prepare()
            }
    }

    // ── Position tracking ──
    LaunchedEffect(Unit) {
        while (true) {
            if (!isDraggingSlider) {
                sliderPosition = exoPlayer.currentPosition
                totalDuration = exoPlayer.duration.coerceAtLeast(0L)
            }
            delay(500)
        }
    }

    DisposableEffect(Unit) {
        onDispose { exoPlayer.release() }
    }

    // ─────────────────────────────────── UI ──────────────────────────────────

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable {
                showControls = !showControls
                controlsResetKey++
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, dragAmount ->
                    change.consume()
                    val isLeftSide = change.position.x < size.width / 2
                    if (isLeftSide) {
                        val newBrightness = ((if (brightnessLevel < 0) 0.5f else brightnessLevel)
                            - (dragAmount / size.height)).coerceIn(0f, 1f)
                        brightnessLevel = newBrightness
                        val lp = (context as Activity).window.attributes
                        lp.screenBrightness = newBrightness
                        context.window.attributes = lp
                        showBrightnessHint = true
                        brightnessResetKey++
                        controlsResetKey++
                    } else {
                        val newVol = (volumeLevel - (dragAmount / size.height)).coerceIn(0f, 1f)
                        volumeLevel = newVol
                        exoPlayer.volume = newVol
                        showVolumeHint = true
                        volumeResetKey++
                        controlsResetKey++
                    }
                }
            }
    ) {
        // ── Video surface ──
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    setBackgroundColor(android.graphics.Color.BLACK)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // ── Buffering Indicator ──
        AnimatedVisibility(
            visible = isBuffering,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF6C63FF),
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // ── Volume / Brightness HUD ──
        AnimatedVisibility(
            visible = showVolumeHint,
            enter = fadeIn() + slideInVertically { -20 },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = 40.dp)
        ) {
            LaunchedEffect(volumeResetKey) { delay(1500); showVolumeHint = false }
            GestureHintCard(
                icon = if (volumeLevel == 0f) Icons.Default.VolumeOff
                       else if (volumeLevel < 0.5f) Icons.Default.VolumeDown
                       else Icons.Default.VolumeUp,
                label = "Volume",
                percent = (volumeLevel * 100).toInt()
            )
        }
        AnimatedVisibility(
            visible = showBrightnessHint,
            enter = fadeIn() + slideInVertically { -20 },
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 40.dp)
        ) {
            LaunchedEffect(brightnessResetKey) { delay(1500); showBrightnessHint = false }
            GestureHintCard(
                icon = Icons.Default.WbSunny,
                label = "Brightness",
                percent = ((if (brightnessLevel < 0) 0.5f else brightnessLevel) * 100).toInt()
            )
        }

        // ── Controller Overlay ──
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(300))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(0.6f),
                            0.3f to Color.Transparent,
                            0.7f to Color.Transparent,
                            1f to Color.Black.copy(0.8f)
                        )
                    )
            ) {
                // ── Top Bar ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                    Text(
                        title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Language / Audio Track selector
                    val audioGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    if (audioGroups.isNotEmpty()) {
                        IconButton(onClick = { showTrackDialog = true }) {
                            Icon(Icons.Default.Language, "Audio Track", tint = Color.White)
                        }
                    }

                    // Captions toggle
                    val textGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    if (textGroups.isNotEmpty()) {
                        IconButton(onClick = { 
                            isCaptionsEnabled = !isCaptionsEnabled
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isCaptionsEnabled)
                                .build()
                        }) {
                            Icon(
                                if (isCaptionsEnabled) Icons.Default.Subtitles else Icons.Default.SubtitlesOff, 
                                "Captions", 
                                tint = Color.White
                            )
                        }
                    } else {
                        IconButton(onClick = { }, enabled = false) {
                            Icon(Icons.Default.SubtitlesOff, "No Captions", tint = Color.White.copy(0.3f))
                        }
                    }

                    IconButton(onClick = onToggleDebug) {
                        Icon(Icons.Default.BugReport, "Debug", tint = Color.White.copy(0.7f))
                    }
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(Uri.parse(uri), "video/*")
                        }
                        context.startActivity(Intent.createChooser(intent, "Open with…"))
                    }) {
                        Icon(Icons.Default.OpenInNew, "Open External", tint = Color.White.copy(0.7f))
                    }
                }

                // ── Centre Controls (Rewind / Play-Pause / Forward) ──
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Rewind 10s
                    BigIconButton(
                        icon = Icons.Default.Replay10,
                        size = 44.dp
                    ) {
                        exoPlayer.seekTo((exoPlayer.currentPosition - 10_000).coerceAtLeast(0))
                        controlsResetKey++
                    }
                    // Play / Pause
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF6C63FF).copy(alpha = 0.85f))
                            .clickable {
                                if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                controlsResetKey++
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    // Forward 10s
                    BigIconButton(
                        icon = Icons.Default.Forward10,
                        size = 44.dp
                    ) {
                        exoPlayer.seekTo(
                            (exoPlayer.currentPosition + 10_000).coerceAtMost(
                                exoPlayer.duration.coerceAtLeast(0)
                            )
                        )
                        controlsResetKey++
                    }
                }

                // ── Bottom Bar (time + seek) ──
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Seek slider
                    Slider(
                        value = if (totalDuration > 0) sliderPosition.toFloat() / totalDuration.toFloat() else 0f,
                        onValueChange = { fraction ->
                            isDraggingSlider = true
                            sliderPosition = (fraction * totalDuration).toLong()
                        },
                        onValueChangeFinished = {
                            exoPlayer.seekTo(sliderPosition)
                            isDraggingSlider = false
                            controlsResetKey++
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF6C63FF),
                            activeTrackColor = Color(0xFF6C63FF),
                            inactiveTrackColor = Color.White.copy(0.3f)
                        )
                    )
                    // Time row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatTime(sliderPosition), color = Color.White, fontSize = 12.sp)
                        Text(formatTime(totalDuration), color = Color.White.copy(0.7f), fontSize = 12.sp)
                    }
                }
            }
        }

        // ── Debug Overlay ──
        if (showDebug) {
            DebugPanel(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp),
                proxyStats = proxyStats,
                exoPlayer = exoPlayer,
                uri = uri,
                clipboardManager = clipboardManager,
                context = context
            )
        }
    }

    // ── Audio Track Dialog ──
    if (showTrackDialog) {
        val audioGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        AlertDialog(
            onDismissRequest = { showTrackDialog = false },
            title = { Text("Audio Track") },
            text = {
                Column {
                    audioGroups.forEachIndexed { index, group ->
                        val format = group.getTrackFormat(0)
                        val lang = format.language ?: "Track ${index + 1}"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedAudioTrackIndex = index
                                    val override = TrackSelectionOverride(group.mediaTrackGroup, listOf(0))
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                        .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                        .addOverride(override)
                                        .build()
                                    showTrackDialog = false
                                }
                                .padding(vertical = 12.dp)
                        ) {
                            RadioButton(
                                selected = selectedAudioTrackIndex == index,
                                onClick = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(lang.uppercase())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTrackDialog = false }) { Text("Close") }
            }
        )
    }
}

// ─── Helper Components ────────────────────────────────────────────────────────

@Composable
private fun BigIconButton(icon: ImageVector, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun GestureHintCard(icon: ImageVector, label: String, percent: Int) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(0.6f))
            .padding(12.dp)
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        Spacer(Modifier.height(4.dp))
        Text("$label", color = Color.Gray, fontSize = 11.sp)
        Text("$percent%", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DebugPanel(
    modifier: Modifier,
    proxyStats: ProxyStats,
    exoPlayer: ExoPlayer,
    uri: String,
    clipboardManager: androidx.compose.ui.platform.ClipboardManager,
    context: android.content.Context
) {
    Surface(
        modifier = modifier.width(200.dp),
        color = Color.Black.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("PROXY DEBUG", color = Color.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            HorizontalDivider(color = Color.Gray.copy(0.4f))
            DebugRow("Served", proxyStats.totalServedBytes.toReadableSize())
            DebugRow("Active Req", "${proxyStats.activeRequests}")
            DebugRow("Buffered", "${exoPlayer.bufferedPosition / 1000}s")
            DebugRow("Status", proxyStats.status)
            DebugRow("Found", if (proxyStats.isFileFound) "✅ YES" else "❌ NO")
            DebugRow("URL", proxyStats.lastUrl.takeLast(22))

            val err = exoPlayer.playerError?.errorCodeName ?: proxyStats.lastError
            if (err.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Red.copy(0.2f))
                        .clickable { clipboardManager.setText(AnnotatedString(err)) }
                        .padding(6.dp)
                ) {
                    Text(err, color = Color(0xFFFF6B6B), fontSize = 10.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(uri), "video/*")
                    }
                    context.startActivity(Intent.createChooser(intent, "Open with…"))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6C63FF)),
                contentPadding = PaddingValues(4.dp)
            ) {
                Text("Open in VLC", fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun DebugRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("$label:", fontSize = 10.sp, color = Color.Gray)
        Text(value, fontSize = 10.sp, color = Color.White)
    }
}

// ─── Utils ────────────────────────────────────────────────────────────────────

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val totalSeconds = ms / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) String.format("%d:%02d:%02d", hours, minutes, seconds)
    else String.format("%d:%02d", minutes, seconds)
}
