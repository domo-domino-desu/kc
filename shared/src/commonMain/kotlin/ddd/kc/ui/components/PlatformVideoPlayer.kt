package ddd.kc.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ddd.kc.generated.symbols.icons.materialsymbols.Icons
import ddd.kc.generated.symbols.icons.materialsymbols.icons.ErrorW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.Forward10W400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.FullscreenExitW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.FullscreenW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.PauseW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.PlayArrowW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.RefreshW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.RepeatW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.Replay10W400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.ReplayW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.VolumeOffW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.VolumeUpW400Outlined
import io.github.kdroidfilter.composemediaplayer.CacheConfig
import io.github.kdroidfilter.composemediaplayer.InitialPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerError
import io.github.kdroidfilter.composemediaplayer.VideoPlayerState
import io.github.kdroidfilter.composemediaplayer.VideoPlayerSurface
import io.github.kdroidfilter.composemediaplayer.rememberVideoPlayerState
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.retry
import kc.shared.generated.resources.video_loop
import kc.shared.generated.resources.video_mute
import kc.shared.generated.resources.video_playback_failed
import kc.shared.generated.resources.video_replay
import kc.shared.generated.resources.video_unmute
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val VIDEO_CACHE_MAX_BYTES = 256L * 1024L * 1024L
private const val CONTROLS_AUTO_HIDE_MS = 3000L
private const val SEEK_FEEDBACK_MS = 700L

@Composable
fun PlatformVideoPlayer(
    url: String,
    modifier: Modifier = Modifier,
    thumbnailUrl: String? = null,
    onAspectRatioKnown: ((Float) -> Unit)? = null,
    onRefreshUrl: (suspend () -> String?)? = null,
) {
  var activeUrl by remember(url) { mutableStateOf(url) }
  var loadRequested by remember(url) { mutableStateOf(false) }

  Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
    if (loadRequested) {
      val playerState =
          rememberVideoPlayerState(
              cacheConfig = CacheConfig(enabled = true, maxCacheSizeBytes = VIDEO_CACHE_MAX_BYTES)
          )
      var reloadNonce by remember(url) { mutableIntStateOf(0) }
      val scope = rememberCoroutineScope()

      LaunchedEffect(playerState, activeUrl, reloadNonce) {
        playerState.clearError()
        playerState.openUri(activeUrl, InitialPlayerState.PLAY)
      }

      LaunchedEffect(playerState.aspectRatio) {
        val ratio = playerState.aspectRatio
        if (ratio.isFinite() && ratio > 0.1f) {
          onAspectRatioKnown?.invoke(ratio)
        }
      }

      VideoPlayerSurface(
          playerState = playerState,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Fit,
          overlay = {
            VideoControlsOverlay(
                playerState = playerState,
                onRetry = {
                  scope.launch {
                    val refreshed = runCatching { onRefreshUrl?.invoke() }.getOrNull()
                    if (!refreshed.isNullOrBlank()) {
                      activeUrl = refreshed
                    }
                    reloadNonce += 1
                  }
                },
            )
          },
      )
    } else {
      VideoPosterPlaceholder(
          thumbnailUrl = thumbnailUrl,
          onPlayClick = { loadRequested = true },
      )
    }
  }
}

@Composable
private fun VideoPosterPlaceholder(
    thumbnailUrl: String?,
    onPlayClick: () -> Unit,
) {
  Box(
      modifier = Modifier.fillMaxSize().clickable(onClick = onPlayClick),
      contentAlignment = Alignment.Center,
  ) {
    if (!thumbnailUrl.isNullOrBlank()) {
      NetworkImage(
          url = thumbnailUrl,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
      )
      Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
    }
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.62f),
        modifier = Modifier.size(64.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
            imageVector = Icons.PlayArrowW400Outlined,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(36.dp),
        )
      }
    }
  }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun VideoControlsOverlay(
    playerState: VideoPlayerState,
    onRetry: () -> Unit,
) {
  var controlsVisible by remember { mutableStateOf(true) }
  var hasEnded by remember { mutableStateOf(false) }
  var speedMenuExpanded by remember { mutableStateOf(false) }
  var interactionTick by remember { mutableIntStateOf(0) }
  var savedVolume by remember { mutableFloatStateOf(1f) }
  var seekFeedbackText by remember { mutableStateOf<String?>(null) }
  var seekFeedbackTick by remember { mutableIntStateOf(0) }

  fun markInteraction() {
    controlsVisible = true
    interactionTick += 1
  }

  fun triggerSeek(deltaSeconds: Double) {
    hasEnded = false
    playerState.seekBySeconds(deltaSeconds)
    val deltaInt = deltaSeconds.roundToInt()
    seekFeedbackText = if (deltaInt > 0) "+${deltaInt}s" else "${deltaInt}s"
    seekFeedbackTick += 1
    interactionTick += 1
  }

  fun togglePlayOrReplay() {
    if (hasEnded) {
      hasEnded = false
      playerState.restart()
    } else {
      playerState.togglePlayback()
    }
    markInteraction()
  }

  fun toggleMute() {
    if (playerState.volume > 0.001f) {
      savedVolume = playerState.volume
      playerState.volume = 0f
    } else {
      playerState.volume = savedVolume.coerceIn(0.2f, 1f)
    }
    markInteraction()
  }

  DisposableEffect(playerState) {
    val previousEnded = playerState.onPlaybackEnded
    playerState.onPlaybackEnded = {
      if (!playerState.loop) {
        hasEnded = true
        controlsVisible = true
      }
      previousEnded?.invoke()
    }
    onDispose { playerState.onPlaybackEnded = previousEnded }
  }

  LaunchedEffect(playerState.isPlaying) {
    if (playerState.isPlaying) {
      hasEnded = false
    }
  }

  LaunchedEffect(
      controlsVisible,
      playerState.isPlaying,
      playerState.isLoading,
      playerState.userDragging,
      speedMenuExpanded,
      playerState.error,
      hasEnded,
      interactionTick,
  ) {
    if (
        controlsVisible &&
            playerState.isPlaying &&
            !playerState.isLoading &&
            !playerState.userDragging &&
            !speedMenuExpanded &&
            playerState.error == null &&
            !hasEnded
    ) {
      delay(CONTROLS_AUTO_HIDE_MS)
      controlsVisible = false
    }
  }

  LaunchedEffect(seekFeedbackTick) {
    if (seekFeedbackText != null) {
      delay(SEEK_FEEDBACK_MS)
      seekFeedbackText = null
    }
  }

  NavigationBackHandler(enabled = playerState.isFullscreen) { playerState.toggleFullscreen() }

  Box(
      modifier =
          Modifier.fillMaxSize()
              .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                  Key.Spacebar -> {
                    togglePlayOrReplay()
                    true
                  }
                  Key.DirectionLeft -> {
                    triggerSeek(-10.0)
                    true
                  }
                  Key.DirectionRight -> {
                    triggerSeek(10.0)
                    true
                  }
                  Key.M -> {
                    toggleMute()
                    true
                  }
                  Key.F -> {
                    playerState.toggleFullscreen()
                    markInteraction()
                    true
                  }
                  else -> false
                }
              }
              .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                      controlsVisible = !controlsVisible
                      if (controlsVisible) interactionTick += 1
                    },
                    onDoubleTap = { offset ->
                      val width = size.width.toFloat().coerceAtLeast(1f)
                      val ratio = offset.x / width
                      when {
                        ratio < 0.35f -> triggerSeek(-10.0)
                        ratio > 0.65f -> triggerSeek(10.0)
                        else -> togglePlayOrReplay()
                      }
                    },
                )
              }
  ) {
    val error = playerState.error

    // Seek feedback badge (+10s / -10s or dragging preview)
    val badgeText =
        if (playerState.userDragging && playerState.duration > 0.0) {
          val previewSec = (playerState.sliderPos / 1000.0) * playerState.duration
          "${formatDurationSeconds(previewSec)} / ${playerState.durationText}"
        } else {
          seekFeedbackText
        }

    AnimatedVisibility(
        visible = badgeText != null && error == null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 16.dp),
    ) {
      Surface(
          shape = RoundedCornerShape(999.dp),
          color = Color.Black.copy(alpha = 0.72f),
      ) {
        Text(
            text = badgeText.orEmpty(),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
      }
    }

    if (error != null) {
      VideoErrorOverlay(
          error = error,
          onRetry = {
            hasEnded = false
            markInteraction()
            onRetry()
          },
      )
    } else {
      if (playerState.isLoading) {
        CircularProgressIndicator(
            modifier = Modifier.align(Alignment.Center),
            color = Color.White,
            strokeWidth = 3.dp,
        )
      }

      AnimatedVisibility(
          visible = controlsVisible || hasEnded,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.fillMaxSize(),
      ) {
        Box(
            modifier =
                Modifier.fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f),
                            )
                        )
                    )
        ) {
          if (!playerState.isLoading) {
            CenterTransportControls(
                isPlaying = playerState.isPlaying,
                hasEnded = hasEnded,
                onSeekBack = { triggerSeek(-10.0) },
                onTogglePlay = { togglePlayOrReplay() },
                onSeekForward = { triggerSeek(10.0) },
                modifier = Modifier.align(Alignment.Center),
            )
          }

          VideoControlBar(
              playerState = playerState,
              isMuted = playerState.volume <= 0.001f,
              speedMenuExpanded = speedMenuExpanded,
              onSpeedMenuExpandedChange = { expanded ->
                speedMenuExpanded = expanded
                if (expanded) markInteraction()
              },
              onToggleMute = { toggleMute() },
              onToggleLoop = {
                playerState.loop = !playerState.loop
                markInteraction()
              },
              onSeekInteract = {
                hasEnded = false
                markInteraction()
              },
              onToggleFullscreen = {
                playerState.toggleFullscreen()
                markInteraction()
              },
              modifier =
                  Modifier.align(Alignment.BottomCenter)
                      .fillMaxWidth()
                      .clickable(
                          indication = null,
                          interactionSource = remember { MutableInteractionSource() },
                      ) {}
                      .padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun VideoErrorOverlay(
    error: VideoPlayerError,
    onRetry: () -> Unit,
) {
  Box(
      modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.78f)).padding(16.dp),
      contentAlignment = Alignment.Center,
  ) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
          imageVector = Icons.ErrorW400Outlined,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.9f),
          modifier = Modifier.size(36.dp),
      )
      Text(
          text = error.displayMessage() ?: stringResource(Res.string.video_playback_failed),
          color = Color.White.copy(alpha = 0.92f),
          style = MaterialTheme.typography.bodySmall,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
      )
      FilledTonalButton(
          onClick = onRetry,
          colors =
              ButtonDefaults.filledTonalButtonColors(
                  containerColor = Color.White.copy(alpha = 0.2f),
                  contentColor = Color.White,
              ),
      ) {
        Icon(
            imageVector = Icons.RefreshW400Outlined,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(stringResource(Res.string.retry))
      }
    }
  }
}

@Composable
private fun CenterTransportControls(
    isPlaying: Boolean,
    hasEnded: Boolean,
    onSeekBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Row(
      modifier = modifier,
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
        onClick = onSeekBack,
        modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)),
    ) {
      Icon(
          imageVector = Icons.Replay10W400Outlined,
          contentDescription = "-10s",
          tint = Color.White,
      )
    }

    IconButton(
        onClick = onTogglePlay,
        modifier =
            Modifier.size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.56f)),
    ) {
      Icon(
          imageVector =
              when {
                hasEnded -> Icons.ReplayW400Outlined
                isPlaying -> Icons.PauseW400Outlined
                else -> Icons.PlayArrowW400Outlined
              },
          contentDescription = if (hasEnded) stringResource(Res.string.video_replay) else null,
          tint = Color.White,
          modifier = Modifier.size(34.dp),
      )
    }

    IconButton(
        onClick = onSeekForward,
        modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.42f)),
    ) {
      Icon(
          imageVector = Icons.Forward10W400Outlined,
          contentDescription = "+10s",
          tint = Color.White,
      )
    }
  }
}

@Composable
private fun VideoControlBar(
    playerState: VideoPlayerState,
    isMuted: Boolean,
    speedMenuExpanded: Boolean,
    onSpeedMenuExpandedChange: (Boolean) -> Unit,
    onToggleMute: () -> Unit,
    onToggleLoop: () -> Unit,
    onSeekInteract: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
  Column(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(0.dp),
  ) {
    Slider(
        value = playerState.sliderPos.coerceIn(0f, 1000f),
        onValueChange = {
          playerState.seekStart(it)
          onSeekInteract()
        },
        onValueChangeFinished = {
          playerState.seekFinished()
          onSeekInteract()
        },
        valueRange = 0f..1000f,
        colors =
            SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
            ),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
      val positionLabel =
          if (playerState.userDragging && playerState.duration > 0.0) {
            formatDurationSeconds((playerState.sliderPos / 1000.0) * playerState.duration)
          } else {
            playerState.positionText
          }
      Text(
          text = "$positionLabel / ${playerState.durationText}",
          color = Color.White.copy(alpha = 0.92f),
          style = MaterialTheme.typography.labelSmall,
          maxLines = 1,
      )

      Row(
          horizontalArrangement = Arrangement.spacedBy(0.dp),
          verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onToggleMute) {
          Icon(
              imageVector =
                  if (isMuted) Icons.VolumeOffW400Outlined else Icons.VolumeUpW400Outlined,
              contentDescription =
                  stringResource(if (isMuted) Res.string.video_unmute else Res.string.video_mute),
              tint = Color.White,
              modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onToggleLoop) {
          Icon(
              imageVector = Icons.RepeatW400Outlined,
              contentDescription = stringResource(Res.string.video_loop),
              tint =
                  if (playerState.loop) MaterialTheme.colorScheme.primary
                  else Color.White.copy(alpha = 0.72f),
              modifier = Modifier.size(20.dp),
          )
        }
        PlaybackSpeedMenu(
            playerState = playerState,
            expanded = speedMenuExpanded,
            onExpandedChange = onSpeedMenuExpandedChange,
        )
        IconButton(onClick = onToggleFullscreen) {
          Icon(
              imageVector =
                  if (playerState.isFullscreen) Icons.FullscreenExitW400Outlined
                  else Icons.FullscreenW400Outlined,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun PlaybackSpeedMenu(
    playerState: VideoPlayerState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
  val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)

  Box {
    TextButton(onClick = { onExpandedChange(true) }) {
      Text(
          text = "${playerState.playbackSpeed.formatSpeed()}x",
          color = Color.White,
          style = MaterialTheme.typography.labelMedium,
      )
    }

    DropdownMenu(expanded = expanded, onDismissRequest = { onExpandedChange(false) }) {
      speeds.forEach { speed ->
        DropdownMenuItem(
            text = { Text("${speed.formatSpeed()}x") },
            onClick = {
              playerState.playbackSpeed = speed
              onExpandedChange(false)
            },
        )
      }
    }
  }
}

private fun VideoPlayerError.displayMessage(): String? =
    when (this) {
      is VideoPlayerError.CodecError -> message
      is VideoPlayerError.NetworkError -> message
      is VideoPlayerError.SourceError -> message
      is VideoPlayerError.UnknownError -> message
    }.takeIf { it.isNotBlank() }

private fun VideoPlayerState.togglePlayback() {
  if (isPlaying) pause() else play()
}

private fun VideoPlayerState.seekBySeconds(deltaSeconds: Double) {
  val durationSeconds = duration.takeIf { it > 0.0 } ?: return
  val targetSeconds = (currentTime + deltaSeconds).coerceIn(0.0, durationSeconds)
  seekTo((targetSeconds / durationSeconds * 1000.0).toFloat())
}

private fun formatDurationSeconds(seconds: Double): String {
  val total = seconds.coerceAtLeast(0.0).toLong()
  val h = total / 3600
  val m = (total % 3600) / 60
  val s = total % 60
  return if (h > 0) {
    "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
  } else {
    "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
  }
}

private fun Float.formatSpeed(): String {
  val rounded = kotlin.math.round(this * 100) / 100
  return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}
