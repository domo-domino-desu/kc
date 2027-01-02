package ddd.kc.ui.app.navigation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import ddd.kc.data.model.key
import ddd.kc.data.remote.network.PawchiveApiException
import ddd.kc.data.remote.network.PawchiveHttpGateway
import ddd.kc.data.remote.repository.CreatorRepository
import ddd.kc.ui.components.DetailAppBar
import ddd.kc.ui.pages.creator.CreatorRouteScreen
import ddd.kc.utils.coroutines.resultOfSuspend
import kc.shared.generated.resources.*
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

internal val LocalExternalUriHandler =
    staticCompositionLocalOf<UriHandler> { error("Missing browser handler") }

@Serializable
internal class LinkRouteScreen(
    private val url: String,
    override val key: String = nextRouteInstanceKey("link"),
) : AppScreen {
  @Composable
  override fun Content() {
    val navigator = LocalNavigator.currentOrThrow
    val windows = LocalNavigationWindowStore.current
    val browser = LocalExternalUriHandler.current
    val repository = koinInject<CreatorRepository>()
    val gateway = koinInject<PawchiveHttpGateway>()
    var attempt by remember { mutableIntStateOf(0) }
    var message by
        remember(attempt) { mutableStateOf<org.jetbrains.compose.resources.StringResource?>(null) }
    LaunchedEffect(attempt) {
      val result = resultOfSuspend {
        val link = parseSourceLink(url) ?: return@resultOfSuspend null
        if (link.post) {
          val id =
              gateway.resolvePostCreator(link.service, link.value) ?: return@resultOfSuspend null
          parseKcRouteTarget("kc://pawchive/${link.service}/user/$id/post/${link.value}", windows)
        } else {
          repository.resolveCreator(link.service, link.value, link.byId)?.let {
            CreatorRouteScreen(windows.putCreators(listOf(it)), it.key, 0)
          }
        }
      }
      val target = result.getOrNull()
      if (navigator.lastItem.key != key) return@LaunchedEffect
      if (target != null) navigator.replace(target)
      else {
        val error = result.exceptionOrNull()
        message =
            if (error == null || (error as? PawchiveApiException)?.statusCode == 404)
                Res.string.link_missing
            else Res.string.link_failed
      }
    }
    Scaffold(topBar = { DetailAppBar(title = stringResource(Res.string.link_title)) }) { padding ->
      Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        val reason = message
        if (reason == null) CircularProgressIndicator()
        else
            Column(
                Modifier.widthIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Text(stringResource(reason), style = MaterialTheme.typography.titleMedium)
              val label = stringResource(Res.string.link_browser)
              Text(
                  url,
                  Modifier.clickable(onClickLabel = label) { browser.openUri(url) },
                  color = MaterialTheme.colorScheme.primary,
                  textDecoration = TextDecoration.Underline,
              )
              Row {
                Button(
                    modifier = Modifier.testTag("link-browser"),
                    onClick = { browser.openUri(url) },
                ) {
                  Text(label)
                }
                if (reason == Res.string.link_failed)
                    TextButton(onClick = { attempt++ }) {
                      Text(stringResource(Res.string.retry))
                    }
              }
            }
      }
    }
  }
}
