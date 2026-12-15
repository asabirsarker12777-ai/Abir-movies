package com.example.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.example.auth.findActivity
import com.example.model.PlaybackBundle
import com.example.model.StreamFormat
import com.example.model.StreamSource
import com.example.ui.theme.CharcoalElevated
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MutedGrey
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PlayerOverlayMenu {
    NONE,
    QUALITY,
    SUBTITLES,
    AUDIO,
    SPEED
}

private data class TrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val selected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    bundle: PlaybackBundle,
    initialPositionMs: Long,
    defaultSubtitlesEnabled: Boolean,
    autoPlayNext: Boolean,
    isTv: Boolean,
    onSaveProgress: (positionMs: Long, durationMs: Long, seasonNumber: Int, episodeNumber: Int) -> Unit,
    onNextEpisode: (() -> Unit)?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val scope = rememberCoroutineScope()

    var selectedStreamIndex by remember(bundle.subjectId, bundle.seasonNumber, bundle.episodeNumber) {
        mutableIntStateOf(0)
    }
    val currentStream: StreamSource? = bundle.streams.getOrNull(selectedStreamIndex) ?: bundle.streams.firstOrNull()

    var isFullscreenLandscape by remember(isTv) { mutableStateOf(isTv) }
    var controlsVisible by remember { mutableStateOf(true) }
    var activeMenu by remember { mutableStateOf(PlayerOverlayMenu.NONE) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPosMs by remember { mutableLongStateOf(initialPositionMs.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var textTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }

    val maxVolume = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volumeFraction by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume.toFloat())
    }
    var brightnessFraction by remember {
        val initialB = activity?.window?.attributes?.screenBrightness
        mutableFloatStateOf(if (initialB != null && initialB >= 0f) initialB else 0.7f)
    }
    var gestureHudText by remember { mutableStateOf<String?>(null) }

    val playPauseFocusRequester = remember { FocusRequester() }

    // Manage screen orientation & system bars
    DisposableEffect(isFullscreenLandscape, activity) {
        val window = activity?.window
        val originalOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f

        if (activity != null && !isTv) {
            activity.requestedOrientation = if (isFullscreenLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        if (window != null && isFullscreenLandscape) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            if (activity != null && !isTv) {
                activity.requestedOrientation = originalOrientation
            }
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
                val lp = window.attributes
                lp.screenBrightness = originalBrightness
                window.attributes = lp
            }
        }
    }

    val exoPlayer = remember(bundle.subjectId, bundle.seasonNumber, bundle.episodeNumber, selectedStreamIndex) {
        val headers = currentStream?.headers.orEmpty()
        val dataSourceFactory = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .apply {
                if (headers.isNotEmpty()) {
                    setDefaultRequestProperties(headers)
                }
            }
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build().apply {
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !defaultSubtitlesEnabled)
                    .build()
                playWhenReady = true
            }
    }

    LaunchedEffect(exoPlayer, currentStream) {
        if (currentStream == null) {
            playerError = "No playable stream URL found."
            isBuffering = false
            return@LaunchedEffect
        }
        playerError = null
        isBuffering = true
        val mimeType = when (currentStream.format) {
            StreamFormat.HLS -> MimeTypes.APPLICATION_M3U8
            StreamFormat.DASH -> MimeTypes.APPLICATION_MPD
            StreamFormat.MP4 -> MimeTypes.VIDEO_MP4
        }
        val subtitleConfigs = bundle.subtitles.map { sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(sub.mimeType)
                .setLanguage(sub.languageCode)
                .setLabel(sub.label)
                .setSelectionFlags(if (sub.languageCode.equals("en", true)) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
        val mediaItem = MediaItem.Builder()
            .setUri(currentStream.url)
            .setMimeType(mimeType)
            .setSubtitleConfigurations(subtitleConfigs)
            .build()

        exoPlayer.setMediaItem(mediaItem, currentPosMs.coerceAtLeast(0L))
        exoPlayer.prepare()
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    onSaveProgress(exoPlayer.duration.coerceAtLeast(0L), exoPlayer.duration.coerceAtLeast(0L), bundle.seasonNumber, bundle.episodeNumber)
                    if (autoPlayNext && onNextEpisode != null) {
                        onNextEpisode()
                    } else {
                        controlsVisible = true
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val parsedAudio = mutableListOf<TrackOption>()
                val parsedText = mutableListOf<TrackOption>()
                tracks.groups.forEachIndexed { gIdx, group ->
                    if (group.type == C.TRACK_TYPE_AUDIO) {
                        for (tIdx in 0 until group.length) {
                            val format = group.getTrackFormat(tIdx)
                            val label = format.label ?: format.language?.uppercase() ?: "Audio ${parsedAudio.size + 1}"
                            parsedAudio.add(
                                TrackOption(
                                    id = "a_${gIdx}_$tIdx",
                                    label = label,
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    selected = group.isTrackSelected(tIdx)
                                )
                            )
                        }
                    } else if (group.type == C.TRACK_TYPE_TEXT) {
                        for (tIdx in 0 until group.length) {
                            val format = group.getTrackFormat(tIdx)
                            val label = format.label ?: format.language?.uppercase() ?: "Subtitle ${parsedText.size + 1}"
                            parsedText.add(
                                TrackOption(
                                    id = "t_${gIdx}_$tIdx",
                                    label = label,
                                    groupIndex = gIdx,
                                    trackIndex = tIdx,
                                    selected = group.isTrackSelected(tIdx)
                                )
                            )
                        }
                    }
                }
                audioTracks = parsedAudio
                textTracks = parsedText
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = error.localizedMessage ?: "Playback failed (${error.errorCodeName})"
                controlsVisible = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onSaveProgress(
                exoPlayer.currentPosition.coerceAtLeast(0L),
                exoPlayer.duration.coerceAtLeast(0L),
                bundle.seasonNumber,
                bundle.episodeNumber
            )
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Progress polling & periodic Firestore progress checkpoint
    LaunchedEffect(exoPlayer) {
        var tick = 0
        while (true) {
            delay(500)
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            val d = exoPlayer.duration
            if (d > 0L) durationMs = d
            tick++
            if (tick % 20 == 0 && exoPlayer.isPlaying) {
                onSaveProgress(currentPosMs, durationMs, bundle.seasonNumber, bundle.episodeNumber)
            }
        }
    }

    // Auto-hide controls after inactivity
    LaunchedEffect(controlsVisible, isPlaying, activeMenu) {
        if (controlsVisible && isPlaying && activeMenu == PlayerOverlayMenu.NONE) {
            delay(4500)
            controlsVisible = false
        }
    }

    // Request D-pad focus when controls open on TV
    LaunchedEffect(controlsVisible, isTv) {
        if (controlsVisible && isTv) {
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    BackHandler {
        if (activeMenu != PlayerOverlayMenu.NONE) {
            activeMenu = PlayerOverlayMenu.NONE
        } else {
            onSaveProgress(
                exoPlayer.currentPosition.coerceAtLeast(0L),
                exoPlayer.duration.coerceAtLeast(0L),
                bundle.seasonNumber,
                bundle.episodeNumber
            )
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        KeyEvent.KEYCODE_SPACE -> {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            controlsVisible = true
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER -> {
                            if (!controlsVisible) {
                                controlsVisible = true
                                true
                            } else false
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (!controlsVisible) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                                controlsVisible = true
                                true
                            } else false
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (!controlsVisible) {
                                exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(Long.MAX_VALUE)))
                                controlsVisible = true
                                true
                            } else false
                        }
                        KeyEvent.KEYCODE_DPAD_UP,
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (!controlsVisible) {
                                controlsVisible = true
                                true
                            } else false
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    keepScreenOn = true
                }
            },
            update = { view ->
                if (view.player !== exoPlayer) {
                    view.player = exoPlayer
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            if (activeMenu != PlayerOverlayMenu.NONE) {
                                activeMenu = PlayerOverlayMenu.NONE
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                            } else {
                                exoPlayer.seekTo(exoPlayer.currentPosition + 10_000L)
                            }
                        }
                    )
                }
                .pointerInput(isTv) {
                    if (!isTv) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    delay(900)
                                    gestureHudText = null
                                }
                            }
                        ) { change, dragAmount ->
                            change.consume()
                            val delta = -dragAmount / (size.height.coerceAtLeast(1).toFloat())
                            if (change.position.x < size.width / 2f) {
                                brightnessFraction = (brightnessFraction + delta).coerceIn(0.05f, 1.0f)
                                activity?.window?.let { w ->
                                    val lp = w.attributes
                                    lp.screenBrightness = brightnessFraction
                                    w.attributes = lp
                                }
                                gestureHudText = "Brightness ${(brightnessFraction * 100).toInt()}%"
                            } else {
                                volumeFraction = (volumeFraction + delta).coerceIn(0f, 1f)
                                val targetVol = (volumeFraction * maxVolume).toInt().coerceIn(0, maxVolume)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                gestureHudText = "Volume ${(volumeFraction * 100).toInt()}%"
                            }
                        }
                    }
                }
        )

        if (isBuffering) {
            CircularProgressIndicator(
                color = PureWhite,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(48.dp)
            )
        }

        if (gestureHudText != null) {
            Surface(
                color = CharcoalElevated.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp)
            ) {
                Text(
                    text = gestureHudText!!,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        if (playerError != null) {
            Surface(
                color = CharcoalElevated.copy(alpha = 0.95f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 420.dp)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Stream Playback Issue",
                        style = MaterialTheme.typography.titleLarge,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = playerError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedGrey
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                playerError = null
                                exoPlayer.prepare()
                                exoPlayer.play()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PureWhite, contentColor = ObsidianBlack)
                        ) {
                            Text("Retry")
                        }
                        if (bundle.streams.size > 1) {
                            Button(
                                onClick = {
                                    selectedStreamIndex = (selectedStreamIndex + 1) % bundle.streams.size
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CharcoalSurface, contentColor = PureWhite)
                            ) {
                                Text("Switch Source")
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianBlack.copy(alpha = 0.78f),
                                Color.Transparent,
                                ObsidianBlack.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerIconControl(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = {
                            onSaveProgress(currentPosMs, durationMs, bundle.seasonNumber, bundle.episodeNumber)
                            onBack()
                        },
                        modifier = Modifier.testTag("player_back_button")
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bundle.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (bundle.subtitle.isNotBlank()) {
                            Text(
                                text = bundle.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedGrey,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (currentStream != null) {
                        Surface(
                            color = CharcoalSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Text(
                                text = "${currentStream.qualityLabel} • ${currentStream.format.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Center Transport Controls
                Row(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerIconControl(
                        icon = Icons.Rounded.Replay10,
                        contentDescription = "Seek backward 10 seconds",
                        size = 44.dp,
                        onClick = {
                            exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                        },
                        modifier = Modifier.testTag("player_rewind_button")
                    )
                    PlayerIconControl(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        size = 62.dp,
                        filled = true,
                        onClick = {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        },
                        modifier = Modifier
                            .focusRequester(playPauseFocusRequester)
                            .testTag("player_play_pause_button")
                    )
                    PlayerIconControl(
                        icon = Icons.Rounded.Forward10,
                        contentDescription = "Seek forward 10 seconds",
                        size = 44.dp,
                        onClick = {
                            val target = (exoPlayer.currentPosition + 10_000L)
                                .coerceAtMost(durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE)
                            exoPlayer.seekTo(target)
                        },
                        modifier = Modifier.testTag("player_forward_button")
                    )
                }

                // Bottom Timeline + Action Controls
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    val safeDuration = durationMs.coerceAtLeast(1L)
                    Slider(
                        value = currentPosMs.coerceIn(0L, safeDuration).toFloat(),
                        onValueChange = { newVal ->
                            currentPosMs = newVal.toLong()
                            exoPlayer.seekTo(currentPosMs)
                        },
                        valueRange = 0f..safeDuration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = PureWhite,
                            activeTrackColor = CinemaCrimson,
                            inactiveTrackColor = PureWhite.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDuration(currentPosMs)} / ${formatDuration(durationMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlayerChipButton(
                                icon = Icons.Rounded.HighQuality,
                                label = currentStream?.qualityLabel ?: "Quality",
                                onClick = { activeMenu = PlayerOverlayMenu.QUALITY }
                            )
                            PlayerChipButton(
                                icon = Icons.Rounded.ClosedCaption,
                                label = "Subs",
                                onClick = { activeMenu = PlayerOverlayMenu.SUBTITLES }
                            )
                            PlayerChipButton(
                                icon = Icons.Rounded.GraphicEq,
                                label = "Audio",
                                onClick = { activeMenu = PlayerOverlayMenu.AUDIO }
                            )
                            PlayerChipButton(
                                icon = Icons.Rounded.Speed,
                                label = "${playbackSpeed}x",
                                onClick = { activeMenu = PlayerOverlayMenu.SPEED }
                            )
                            if (onNextEpisode != null) {
                                PlayerChipButton(
                                    icon = Icons.Rounded.SkipNext,
                                    label = "Next Ep",
                                    onClick = onNextEpisode
                                )
                            }
                            if (!isTv) {
                                PlayerIconControl(
                                    icon = if (isFullscreenLandscape) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    contentDescription = "Toggle fullscreen",
                                    onClick = { isFullscreenLandscape = !isFullscreenLandscape }
                                )
                            }
                        }
                    }

                    if (isTv) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Volume", tint = MutedGrey, modifier = Modifier.size(16.dp))
                            Text("Vol ${(volumeFraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MutedGrey)
                            Icon(Icons.Rounded.BrightnessHigh, contentDescription = "Brightness", tint = MutedGrey, modifier = Modifier.size(16.dp))
                            Text("Remote: Left/Right seek • OK play/pause • Back exit", style = MaterialTheme.typography.labelSmall, color = MutedGrey)
                        }
                    }
                }
            }
        }

        // Overlay selector sheet for Quality, Subtitles, Audio, Speed
        if (activeMenu != PlayerOverlayMenu.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { activeMenu = PlayerOverlayMenu.NONE },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalElevated,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 380.dp)
                        .padding(24.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = when (activeMenu) {
                                PlayerOverlayMenu.QUALITY -> "Select Stream Source"
                                PlayerOverlayMenu.SUBTITLES -> "Subtitles"
                                PlayerOverlayMenu.AUDIO -> "Audio Track"
                                PlayerOverlayMenu.SPEED -> "Playback Speed"
                                PlayerOverlayMenu.NONE -> ""
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            when (activeMenu) {
                                PlayerOverlayMenu.QUALITY -> {
                                    items(bundle.streams.indices.toList()) { idx ->
                                        val s = bundle.streams[idx]
                                        val selected = idx == selectedStreamIndex
                                        OptionRow(
                                            label = "${s.qualityLabel} (${s.format.name}) ${s.sizeLabel}".trim(),
                                            selected = selected,
                                            onClick = {
                                                selectedStreamIndex = idx
                                                activeMenu = PlayerOverlayMenu.NONE
                                            }
                                        )
                                    }
                                }
                                PlayerOverlayMenu.SUBTITLES -> {
                                    item {
                                        val offSelected = exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
                                        OptionRow(
                                            label = "Off",
                                            selected = offSelected,
                                            onClick = {
                                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                                    .build()
                                                activeMenu = PlayerOverlayMenu.NONE
                                            }
                                        )
                                    }
                                    items(textTracks) { track ->
                                        OptionRow(
                                            label = track.label,
                                            selected = track.selected && !exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT),
                                            onClick = {
                                                val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex)?.mediaTrackGroup
                                                if (group != null) {
                                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                        .setOverrideForType(TrackSelectionOverride(group, track.trackIndex))
                                                        .build()
                                                }
                                                activeMenu = PlayerOverlayMenu.NONE
                                            }
                                        )
                                    }
                                    if (textTracks.isEmpty()) {
                                        item {
                                            Text(
                                                text = "No subtitle tracks available for this stream.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MutedGrey,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                PlayerOverlayMenu.AUDIO -> {
                                    items(audioTracks) { track ->
                                        OptionRow(
                                            label = track.label,
                                            selected = track.selected,
                                            onClick = {
                                                val group = exoPlayer.currentTracks.groups.getOrNull(track.groupIndex)?.mediaTrackGroup
                                                if (group != null) {
                                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters.buildUpon()
                                                        .setOverrideForType(TrackSelectionOverride(group, track.trackIndex))
                                                        .build()
                                                }
                                                activeMenu = PlayerOverlayMenu.NONE
                                            }
                                        )
                                    }
                                    if (audioTracks.isEmpty()) {
                                        item {
                                            OptionRow(label = "Default Audio", selected = true, onClick = { activeMenu = PlayerOverlayMenu.NONE })
                                        }
                                    }
                                }
                                PlayerOverlayMenu.SPEED -> {
                                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                    items(speeds) { speed ->
                                        OptionRow(
                                            label = "${speed}x",
                                            selected = playbackSpeed == speed,
                                            onClick = {
                                                playbackSpeed = speed
                                                exoPlayer.setPlaybackSpeed(speed)
                                                activeMenu = PlayerOverlayMenu.NONE
                                            }
                                        )
                                    }
                                }
                                PlayerOverlayMenu.NONE -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerIconControl(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    filled: Boolean = false
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (filled) PureWhite else CharcoalSurface.copy(alpha = 0.7f),
        border = if (focused) BorderStroke(2.dp, CinemaCrimson) else BorderStroke(1.dp, HairlineBorder),
        modifier = modifier
            .size(size)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (filled) ObsidianBlack else PureWhite,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
private fun PlayerChipButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = CharcoalSurface.copy(alpha = 0.85f),
        border = if (focused) BorderStroke(2.dp, CinemaCrimson) else BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .height(36.dp)
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = PureWhite)
        }
    }
}

@Composable
private fun OptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) PureWhite.copy(alpha = 0.14f) else CharcoalSurface,
        border = if (focused) BorderStroke(2.dp, CinemaCrimson) else BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = PureWhite
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CinemaCrimson)
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
