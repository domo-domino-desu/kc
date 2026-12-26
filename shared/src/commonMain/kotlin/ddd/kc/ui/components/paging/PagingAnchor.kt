package ddd.kc.ui.components.paging

data class PagingAnchor(
    val itemKey: String? = null,
    val index: Int = 0,
    val offset: Int = 0,
)

sealed interface PagingEffect {
  val transactionId: Long

  data class ScrollToTop(override val transactionId: Long) : PagingEffect

  data class RestoreViewport(
      val anchor: PagingAnchor,
      override val transactionId: Long,
  ) : PagingEffect
}
