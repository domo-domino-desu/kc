package ddd.kc.ui.components

import ddd.ui.components.media.ImageLoadProgressState
import kotlin.test.Test
import kotlin.test.assertEquals

class ImageDisplayProgressTest {
  @Test
  fun switchesToIndeterminateWhileWaitingForDecode() {
    val partial = ImageLoadProgressState.LoadingKnown(0.3f, 30L, 100L)
    assertEquals(partial, partial.forDisplay())
    val received = ImageLoadProgressState.LoadingKnown(1f, 100L, 100L)
    assertEquals(ImageLoadProgressState.LoadingUnknown, received.forDisplay())
    assertEquals(ImageLoadProgressState.Success, ImageLoadProgressState.Success.forDisplay())
    assertEquals(ImageLoadProgressState.Error, ImageLoadProgressState.Error.forDisplay())
  }
}
