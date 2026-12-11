package ddd.kc.data.remote.translation

import ddd.kc.data.model.TranslationProvider
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest

class TranslationEndpointTest {
  @Test
  fun microsoftUsesEdgeStringArrayProtocol() = runTest {
    for ((source, expected) in listOf("auto" to "", "zh-TW" to "zh-Hant", "en" to "en")) {
      val requests = mutableListOf<HttpRequestData>()
      val http = client(requests, """[{"translations":[{"text":"你好"}]}]""")
      try {
        assertEquals(
            "你好",
            MicrosoftTranslationClient(http)
                .translate(
                    TranslationRequest(
                        provider = TranslationProvider.MICROSOFT,
                        sourceText = "hello",
                        sourceLanguageCode = source,
                    )
                ),
        )
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals(
            "https://edge.microsoft.com/translate/translatetext",
            request.url.toString().substringBefore('?'),
        )
        assertEquals(expected, request.url.parameters["from"])
        assertEquals("zh-Hans", request.url.parameters["to"])
        assertEquals("false", request.url.parameters["isEnterpriseClient"])
        assertNull(request.headers[HttpHeaders.Authorization])
        assertNull(request.url.parameters["textType"])
        assertEquals("""["hello"]""", (request.body as TextContent).text)
      } finally {
        http.close()
      }
    }
  }

  @Test
  fun googleUsesObjectResponseAndPreservesSegmentWhitespace() = runTest {
    val requests = mutableListOf<HttpRequestData>()
    val http = client(requests, """{"sentences":[{"trans":"你好\n"},{"trans":"世界"}],"src":"en"}""")
    try {
      assertEquals(
          "你好\n世界",
          GoogleTranslationClient(http)
              .translate(
                  TranslationRequest(
                      provider = TranslationProvider.GOOGLE,
                      sourceText = "Hello\nworld",
                  )
              ),
      )
      val request = requests.single()
      assertEquals(HttpMethod.Get, request.method)
      assertEquals("translate.googleapis.com", request.url.host)
      assertEquals("/translate_a/single", request.url.encodedPath)
      for ((key, value) in
          listOf(
              "client" to "gtx",
              "dt" to "t",
              "dj" to "1",
              "ie" to "UTF-8",
              "sl" to "auto",
              "tl" to "zh-CN",
              "q" to "Hello\nworld",
          )) {
        assertEquals(value, request.url.parameters[key])
      }
    } finally {
      http.close()
    }
  }

  private fun client(requests: MutableList<HttpRequestData>, body: String) =
      HttpClient(
          MockEngine { request ->
            requests += request
            respond(body, headers = headersOf(HttpHeaders.ContentType, "application/json"))
          }
      )
}
