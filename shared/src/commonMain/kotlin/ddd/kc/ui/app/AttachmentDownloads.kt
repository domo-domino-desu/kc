package ddd.kc.ui.app

import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal val LocalAttachmentDownloads =
    staticCompositionLocalOf<AttachmentDownloads> {
      error("AttachmentDownloads not provided")
    }

internal class AttachmentDownloads(private val windowScope: CoroutineScope) {
  private val active = mutableStateMapOf<String, Unit>()

  fun isDownloading(key: String) = key in active

  fun start(key: String, download: suspend () -> Unit) {
    if (active.put(key, Unit) != null) return
    windowScope.launch {
      try {
        download()
      } finally {
        active.remove(key)
      }
    }
  }
}
