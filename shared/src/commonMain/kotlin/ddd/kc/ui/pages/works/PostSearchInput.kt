package ddd.kc.ui.pages.works

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import ddd.ui.patterns.search.SearchInput
import ddd.ui.patterns.search.SyntaxExample
import ddd.ui.patterns.search.SyntaxRow
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.search_syntax_dates
import kc.shared.generated.resources.search_syntax_exclusions
import kc.shared.generated.resources.search_syntax_media
import kc.shared.generated.resources.search_syntax_phrase
import kc.shared.generated.resources.search_syntax_service
import kc.shared.generated.resources.search_syntax_title
import kc.shared.generated.resources.search_syntax_words
import kc.shared.generated.resources.search_works_hint
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PostSearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    canSubmit: Boolean,
) {
  SearchInput(
      value,
      onValueChange,
      onSubmit,
      canSubmit,
      placeholder = stringResource(Res.string.search_works_hint),
      showSubmit = true,
  ) { onTokenSelected ->
    SyntaxRow(stringResource(Res.string.search_syntax_words)) {
      Text("asuka rei", fontFamily = FontFamily.Monospace)
    }
    SyntaxRow(stringResource(Res.string.search_syntax_phrase)) {
      SyntaxExample("\"", "exact phrase\"", onTokenSelected, "phrase", "\"\"", 1)
    }
    SyntaxRow(stringResource(Res.string.search_syntax_exclusions)) {
      SyntaxExample("-", "word", onTokenSelected)
      SyntaxExample("-\"", "a phrase\"", onTokenSelected, "exclude-phrase", "-\"\"", 2)
    }
    SyntaxRow(stringResource(Res.string.search_syntax_title)) {
      SyntaxExample("intitle:", "word", onTokenSelected, "intitle")
      SyntaxExample(
          "intitle:",
          "\"a phrase\"",
          onTokenSelected,
          "title-phrase",
          "intitle:\"\"",
          "intitle:\"".length,
      )
      SyntaxExample("-intitle:", "word", onTokenSelected)
    }
    SyntaxRow(stringResource(Res.string.search_syntax_dates)) {
      SyntaxExample("after:", "2026-01-01", onTokenSelected, "after")
      SyntaxExample("before:", "2026-06", onTokenSelected, "before")
    }
    SyntaxRow(stringResource(Res.string.search_syntax_service)) {
      SyntaxExample(
          "service:",
          "patreon",
          onTokenSelected,
          "service-patreon",
          "service:patreon",
      )
      SyntaxExample("service:", "fanbox", onTokenSelected, "service-fanbox", "service:fanbox")
    }
    SyntaxRow(stringResource(Res.string.search_syntax_media)) {
      SyntaxExample("has:", "image", onTokenSelected, "has-image", "has:image")
      SyntaxExample("has:", "video", onTokenSelected, "has-video", "has:video")
      SyntaxExample("has:", "audio", onTokenSelected, "has-audio", "has:audio")
      SyntaxExample("has:", "archive", onTokenSelected, "has-archive", "has:archive")
    }
  }
}
