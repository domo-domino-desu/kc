package ddd.kc.ui.pages.imageviewer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.github.panpf.zoomimage.CoilZoomAsyncImage
import com.github.panpf.zoomimage.rememberCoilZoomState
import ddd.kc.generated.symbols.icons.materialsymbols.Icons
import ddd.kc.generated.symbols.icons.materialsymbols.icons.CloseW400Outlined
import ddd.kc.ui.app.navigation.ImageViewerItem
import ddd.kc.ui.components.NetworkImage
import ddd.kc.utils.logging.KcLog
import ddd.ui.components.media.CenterCircularWavyImageLoadingProgress
import ddd.ui.components.media.ImageLoadLifecycleState
import ddd.ui.components.media.rememberImageLoadProgressState
import ddd.ui.foundation.semantics.uiTestState
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.close
import org.jetbrains.compose.resources.stringResource

private val log = KcLog.withTag("ZoomImageViewer")

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ZoomImageViewer(
    images: List<ImageViewerItem>,
    startIndex: Int,
    hasUnloadedImages: Boolean,
    onClose: () -> Unit,
    onImageChanged: (ImageViewerItem) -> Unit,
) {
  if (images.isEmpty()) return
  val resolvedStartIndex = startIndex.coerceIn(images.indices)
  val pagerState = rememberPagerState(resolvedStartIndex, pageCount = { images.size })
  val focusRequester = remember { FocusRequester() }
  val loadedImageUrls = remember { mutableStateMapOf<String, Boolean>() }

  LaunchedEffect(Unit) { focusRequester.requestFocus() }
  LaunchedEffect(pagerState.currentPage, images) {
    images.getOrNull(pagerState.currentPage)?.let(onImageChanged)
  }

  Box(
      modifier =
          Modifier.fillMaxSize()
              .background(Color.Black)
              .focusRequester(focusRequester)
              .focusable()
              .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                  Key.DirectionLeft -> {
                    val previous = (pagerState.currentPage - 1).coerceAtLeast(0)
                    if (previous != pagerState.currentPage) {
                      pagerState.requestScrollToPage(previous)
                      true
                    } else false
                  }
                  Key.DirectionRight -> {
                    val next = (pagerState.currentPage + 1).coerceAtMost(images.lastIndex)
                    if (next != pagerState.currentPage) {
                      pagerState.requestScrollToPage(next)
                      true
                    } else false
                  }
                  Key.Escape -> {
                    onClose()
                    true
                  }
                  else -> false
                }
              }
  ) {
    HorizontalPager(
        state = pagerState,
        key = { images[it].key },
        modifier =
            Modifier.fillMaxSize().testTag("image-pager").semantics {
              uiTestState =
                  "page=${pagerState.currentPage};count=${pagerState.pageCount};settled=${pagerState.settledPage};scrolling=${pagerState.isScrollInProgress}"
            },
    ) { page ->
      val image = images.getOrNull(page) ?: return@HorizontalPager
      ZoomImagePage(
          fullUrl = image.imageUrl,
          thumbnailUrl = image.thumbnailUrl,
          alreadyLoaded = loadedImageUrls[image.imageUrl] == true,
          onLoaded = { url -> loadedImageUrls[url] = true },
          onClick = onClose,
      )
    }

    Box(
        modifier =
            Modifier.align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 48.dp, start = 16.dp, end = 16.dp)
                .background(Color.Black.copy(alpha = 0.4f), MaterialTheme.shapes.small)
                .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
      Text(
          text =
              "${pagerState.currentPage + 1} / ${images.size}${if (hasUnloadedImages) "+" else ""}",
          color = Color.White,
          style = MaterialTheme.typography.labelLarge,
      )
    }

    IconButton(
        onClick = onClose,
        modifier =
            Modifier.testTag("image-close")
                .align(Alignment.TopStart)
                .safeDrawingPadding()
                .padding(16.dp),
    ) {
      Icon(
          imageVector = Icons.CloseW400Outlined,
          contentDescription = stringResource(Res.string.close),
          tint = Color.White,
      )
    }
  }
}

@Composable
private fun ZoomImagePage(
    fullUrl: String?,
    thumbnailUrl: String?,
    alreadyLoaded: Boolean,
    onLoaded: (String) -> Unit,
    onClick: () -> Unit,
) {
  val isGif = remember(fullUrl) { fullUrl?.let(::isGifUrl) == true }
  var isLoading by remember(fullUrl) { mutableStateOf(!alreadyLoaded) }
  var loadFailed by remember(fullUrl) { mutableStateOf(false) }
  var loadLifecycleState by
      remember(fullUrl) {
        mutableStateOf(
            if (alreadyLoaded) ImageLoadLifecycleState.Success else ImageLoadLifecycleState.Idle
        )
      }
  var failureKind by remember(fullUrl) { mutableStateOf("") }
  val progressState =
      rememberImageLoadProgressState(progressKey = fullUrl, lifecycleState = loadLifecycleState)
  val zoomState = rememberCoilZoomState()

  LaunchedEffect(zoomState) { zoomState.zoomable.setThreeStepScale(false) }

  Box(modifier = Modifier.fillMaxSize()) {
    if (isGif) {
      NetworkImage(
          url = fullUrl,
          thumbnailUrl = thumbnailUrl,
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().testTag("zoom-image-gif").clickable(onClick = onClick),
          onLoadStateChanged = { state ->
            loadLifecycleState = state
            isLoading =
                !alreadyLoaded &&
                    (state == ImageLoadLifecycleState.Idle ||
                        state == ImageLoadLifecycleState.Loading)
            loadFailed = state == ImageLoadLifecycleState.Error
            if (state == ImageLoadLifecycleState.Success && !fullUrl.isNullOrBlank()) {
              onLoaded(fullUrl)
            }
          },
      )
      if (isLoading && !alreadyLoaded) {
        CenterCircularWavyImageLoadingProgress(
            progressState = progressState,
            modifier = Modifier.align(Alignment.Center),
        )
      }
      return@Box
    }

    if ((isLoading || loadFailed) && !thumbnailUrl.isNullOrBlank()) {
      AsyncImage(
          model = thumbnailUrl,
          contentDescription = null,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
      )
    }

    CoilZoomAsyncImage(
        model = fullUrl,
        contentDescription = null,
        modifier =
            Modifier.fillMaxSize().testTag("zoom-image").semantics {
              uiTestState =
                  "load=$loadLifecycleState;failure=$failureKind;scale=${zoomState.zoomable.transform.scaleX};x=${zoomState.zoomable.transform.offsetX};y=${zoomState.zoomable.transform.offsetY}"
            },
        onLoading = {
          failureKind = ""
          if (!alreadyLoaded) {
            isLoading = true
            loadLifecycleState = ImageLoadLifecycleState.Loading
          }
          loadFailed = false
        },
        onSuccess = {
          isLoading = false
          loadFailed = false
          loadLifecycleState = ImageLoadLifecycleState.Success
          if (!fullUrl.isNullOrBlank()) onLoaded(fullUrl)
        },
        onError = { error ->
          val cause = error.result.throwable
          val status =
              Regex("HTTP (\\d{3})").find(cause.message.orEmpty())?.groupValues?.get(1).orEmpty()
          failureKind = "${cause::class.simpleName.orEmpty()}:$status"
          isLoading = false
          loadFailed = true
          loadLifecycleState = ImageLoadLifecycleState.Error
          log.w(error.result.throwable) {
            "大图加载失败(fullUrlLength=${fullUrl.orEmpty().length},thumbnailUrlLength=${thumbnailUrl.orEmpty().length})"
          }
        },
        zoomState = zoomState,
        onTap = { onClick() },
    )

    if (isLoading && !alreadyLoaded) {
      CenterCircularWavyImageLoadingProgress(
          progressState = progressState,
          modifier = Modifier.align(Alignment.Center),
      )
    }
  }
}

private fun isGifUrl(url: String): Boolean {
  val pathSegment =
      url.trim().substringBefore('#').substringBefore('?').substringAfterLast('/').lowercase()
  return pathSegment.endsWith(".gif")
}
