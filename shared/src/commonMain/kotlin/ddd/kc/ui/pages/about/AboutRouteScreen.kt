package ddd.kc.ui.pages.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import ddd.kc.generated.AboutMetadata
import ddd.kc.generated.symbols.icons.fontawesomebrands.Icons as FontAwesomeBrandIcons
import ddd.kc.generated.symbols.icons.fontawesomebrands.icons.GithubFontawesomebrands
import ddd.kc.ui.app.LocalAppSettings
import ddd.kc.ui.app.navigation.AppScreen
import ddd.kc.ui.components.DetailAppBar
import ddd.kc.ui.components.platform.rememberPlatformTextCopier
import ddd.kc.utils.logging.KcLog
import ddd.ui.screens.about.AboutScreen
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.about
import kc.shared.generated.resources.about_acknowledgements_anthropic_claude
import kc.shared.generated.resources.about_acknowledgements_kemonos
import kc.shared.generated.resources.about_acknowledgements_kemonos_repo
import kc.shared.generated.resources.about_acknowledgements_openai_codex
import kc.shared.generated.resources.about_description
import kc.shared.generated.resources.about_project_address_url
import kc.shared.generated.resources.about_thanks
import kc.shared.generated.resources.app_logo_foreground
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val aboutProjectUrl = "https://github.com/domo-domino-desu/kc"
private const val kemonosUrl = "https://github.com/Helandy/Kemonos"

@Serializable
class AboutRouteScreen : AppScreen {
  override val key: String = "about-route"

  @Composable
  override fun Content() {
    val navigator = LocalNavigator.currentOrThrow
    val uriHandler = LocalUriHandler.current
    val settings = LocalAppSettings.current
    val copyTextToClipboard = rememberPlatformTextCopier()
    AboutScreen(
        versionName = AboutMetadata.versionName,
        description = stringResource(Res.string.about_description),
        licenseText = AboutMetadata.licenseText,
        filePrefix = "kc",
        projectIcon = FontAwesomeBrandIcons.GithubFontawesomebrands,
        projectAddress = stringResource(Res.string.about_project_address_url),
        onOpenProject = { uriHandler.openUri(aboutProjectUrl) },
        onOpenLibraries = { navigator.push(AboutLibrariesRouteScreen()) },
        copyTextToClipboard = copyTextToClipboard,
        downloadDirectory = { settings.downloadSavePath() },
        exportLogs = { KcLog.exportRuntimeLogText(appVersionName = AboutMetadata.versionName) },
        topBar = { DetailAppBar(title = stringResource(Res.string.about)) },
        logo = {
          Image(
              painter = painterResource(Res.drawable.app_logo_foreground),
              contentDescription = null,
              modifier = Modifier.size(256.dp),
          )
        },
        thanks = { ThanksSection(onOpenKemonos = { uriHandler.openUri(kemonosUrl) }) },
    )
  }
}

@Composable
private fun ThanksSection(onOpenKemonos: () -> Unit) {
  Column(
      modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
        text = stringResource(Res.string.about_thanks),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Medium,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
          text = stringResource(Res.string.about_acknowledgements_kemonos),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
          text = stringResource(Res.string.about_acknowledgements_kemonos_repo),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.primary,
          textDecoration = TextDecoration.Underline,
          modifier = Modifier.clickable(onClick = onOpenKemonos),
      )
    }
    Text(
        text = stringResource(Res.string.about_acknowledgements_anthropic_claude),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(Res.string.about_acknowledgements_openai_codex),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
