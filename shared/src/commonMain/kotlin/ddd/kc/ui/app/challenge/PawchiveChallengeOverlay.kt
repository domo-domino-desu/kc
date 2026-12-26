package ddd.kc.ui.app.challenge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import ddd.kc.data.remote.network.challenge.PawchiveChallengeController
import ddd.kc.data.remote.network.challenge.PawchiveChallengeStatus
import ddd.kc.data.remote.network.challenge.PawchiveChallengeUiState
import ddd.ui.patterns.web.WebChallengeHost
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.cancel
import kc.shared.generated.resources.challenge_awaiting_user_action
import kc.shared.generated.resources.challenge_done
import kc.shared.generated.resources.challenge_failed
import kc.shared.generated.resources.challenge_validating
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
fun PawchiveChallengeOverlayHost(modifier: Modifier = Modifier) {
  val controller = koinInject<PawchiveChallengeController>()
  val state by controller.state.collectAsState()
  val active = state as? PawchiveChallengeUiState.Active ?: return
  PawchiveChallengeOverlay(active, controller, modifier)
}

@Composable
private fun PawchiveChallengeOverlay(
    state: PawchiveChallengeUiState.Active,
    controller: PawchiveChallengeController,
    modifier: Modifier,
) {
  val challenge = state.challenge
  WebChallengeHost(
      url = challenge.requestUrl,
      challengeKey = challenge,
      verifying = state.status is PawchiveChallengeStatus.Verifying,
      statusMessage = challengeStatusMessage(state),
      confirmLabel = stringResource(Res.string.challenge_done),
      prepare = { controller.prepareWebViewSession(it, challenge) },
      syncUserAgent = { controller.syncUserAgentFromWebView(it) },
      confirm = { controller.confirmFromWebView(it) },
      cancel = { controller.cancel() },
      modifier = modifier.testTag("cf-challenge-overlay"),
  )
}

@Composable
private fun challengeStatusMessage(state: PawchiveChallengeUiState.Active): String =
    when (val status = state.status) {
      PawchiveChallengeStatus.AwaitingUserAction ->
          stringResource(
              Res.string.challenge_awaiting_user_action,
              state.challenge.cfRay?.let { "\nCF-Ray: $it" }.orEmpty(),
          )
      PawchiveChallengeStatus.Verifying -> stringResource(Res.string.challenge_validating)
      is PawchiveChallengeStatus.VerificationFailed ->
          stringResource(Res.string.challenge_failed, status.detail.orEmpty())
    }
