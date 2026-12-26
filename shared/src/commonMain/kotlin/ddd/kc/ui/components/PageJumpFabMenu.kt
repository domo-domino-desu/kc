package ddd.kc.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import ddd.kc.data.model.PageInfo
import ddd.ui.patterns.paging.PageControls
import ddd.ui.patterns.paging.PaginationKind

@Composable
fun PageJumpFabMenu(
    pageInfo: PageInfo?,
    loading: Boolean,
    onJumpToPage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
  val info = pageInfo?.takeIf { it.lastPage > 1 } ?: return
  ddd.ui.patterns.paging.PageJumpFabMenu(
      controls =
          PageControls(
              paginationKind = PaginationKind.Numbered,
              currentPageNumber = info.currentPage,
              lastPageNumber = info.lastPage,
              showFirstPage = true,
              canLoadFirstPage = info.hasPrevious,
              showPreviousPage = true,
              canLoadPreviousPage = info.hasPrevious,
              showNextPage = true,
              canLoadNextPage = info.hasNext,
              showLastPage = true,
              canLoadLastPage = info.hasNext,
              showJumpToPage = true,
              canJumpToPage = true,
              loading = loading,
          ),
      onLoadFirstPage = { onJumpToPage(1) },
      onLoadPreviousPage = { onJumpToPage(info.currentPage - 1) },
      onLoadNextPage = { onJumpToPage(info.currentPage + 1) },
      onLoadLastPage = { onJumpToPage(info.lastPage) },
      onJumpToPage = onJumpToPage,
      collapseAfterAction = true,
      modifier = modifier,
  )
}
