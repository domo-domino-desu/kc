package ddd.kc.ui.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield

class AttachmentDownloadsTest {
  @Test
  fun leavingPageKeepsSingleTransferAndCompletionFeedback() = runTest {
    val downloads = AttachmentDownloads(this)
    val finish = CompletableDeferred<Unit>()
    val messages = mutableListOf<String>()
    val page = launch {
      downloads.start("file") {
        finish.await()
        messages += "saved"
      }
      awaitCancellation()
    }
    yield()
    page.cancelAndJoin()
    assertTrue(downloads.isDownloading("file"))
    downloads.start("file") { error("duplicate download") }
    finish.complete(Unit)
    yield()
    assertEquals(listOf("saved"), messages)
    assertFalse(downloads.isDownloading("file"))
  }
}
