package ddd.kc.data.remote.translation

import ddd.translation.KtorTranslationPort
import io.ktor.client.HttpClient

/** Keep the application's persisted defaults and prompt independent of the wire protocol. */
class TranslationDispatcher(client: HttpClient) {
  private val port = KtorTranslationPort(client)

  suspend fun translate(request: TranslationRequest): String =
      port.translate(
          ddd.translation.TranslationRequest(
              provider = ddd.translation.TranslationProvider.valueOf(request.provider.name),
              sourceText = request.sourceText,
              sourceLanguageCode = request.sourceLanguageCode,
              targetLanguageCode = request.targetLanguageCode,
              indexTranslateModel = request.indexTranslateModel,
              openAiConfig =
                  request.openAiConfig?.let {
                    ddd.translation.OpenAiTranslationConfig(
                        it.baseUrl,
                        it.apiKey,
                        it.model,
                        it.promptTemplate.ifBlank {
                          ddd.kc.data.model.OpenAiTranslationConfig.defaultPromptTemplate
                        },
                    )
                  },
          )
      )
}
