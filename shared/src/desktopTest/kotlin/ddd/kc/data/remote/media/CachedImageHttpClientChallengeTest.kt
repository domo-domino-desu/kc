package ddd.kc.data.remote.media

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import ddd.kc.data.local.settings.AppSettings
import ddd.kc.data.remote.network.challenge.PawchiveCfSession
import ddd.kc.data.remote.network.challenge.PawchiveCfSessionStore
import ddd.kc.data.remote.network.challenge.PawchiveChallengeResolver
import ddd.kc.data.remote.network.challenge.PawchiveOriginPolicy
import ddd.kc.fake.TestSecretStore
import ddd.platform.media.ImageProgressTracker
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okio.Path.Companion.toPath

class CachedImageHttpClientChallengeTest {
  @Test
  fun progressUsesResponseLengthOnlyWhenAvailable() = runTest {
    val tracker = ImageProgressTracker()
    val engine = MockEngine { request ->
      val headers =
          if (request.url.encodedPath.endsWith("/a")) headersOf(HttpHeaders.ContentLength, "3")
          else headersOf()
      respond(byteArrayOf(1, 2, 3), headers = headers)
    }
    val client =
        createCachedImageHttpClient(
            engine,
            tracker,
            settings(),
            PawchiveCfSessionStore(TestSecretStore(), Json),
            PawchiveChallengeResolver { true },
        )
    client.use {
      it.get(MEDIA_URL).bodyAsBytes()
      assertEquals(1f, tracker.observe(MEDIA_URL).first()?.progressFraction)
      it.get("$MEDIA_URL/b").bodyAsBytes()
      val unknown = requireNotNull(tracker.observe("$MEDIA_URL/b").first())
      assertEquals(3L, unknown.bytesRead)
      assertNull(unknown.progressFraction)
    }
  }

  @Test
  fun trustedMediaReceivesCfContextWhileExternalMediaDoesNot() = runTest {
    val requests = mutableListOf<HttpRequestData>()
    val engine = MockEngine { request ->
      requests += request
      respond(byteArrayOf(1), HttpStatusCode.OK)
    }
    val store = PawchiveCfSessionStore(TestSecretStore(), Json)
    store.save(SITE, PawchiveCfSession("cf_clearance=token", "Browser/1"))
    val client = client(engine, store)

    client.get(MEDIA_URL).bodyAsBytes()
    client.get("https://external.example/data/a").bodyAsBytes()

    assertEquals("cf_clearance=token", requests[0].headers[HttpHeaders.Cookie])
    assertEquals("Browser/1", requests[0].headers[HttpHeaders.UserAgent])
    assertEquals("en-US,en;q=0.9", requests[0].headers[HttpHeaders.AcceptLanguage])
    assertEquals("$SITE/", requests[0].headers[HttpHeaders.Referrer])
    assertNull(requests[1].headers[HttpHeaders.Cookie])
    assertNull(requests[1].headers[HttpHeaders.Referrer])
  }

  @Test
  fun mediaChallengeWaitsForResolutionAndRetriesOnce() = runTest {
    var requestCount = 0
    var resolutionCount = 0
    val engine = MockEngine {
      requestCount++
      if (requestCount == 1) {
        respond(
            content = "<title>Just a moment...</title><div id=\"challenge-running\"></div>",
            status = HttpStatusCode.ServiceUnavailable,
            headers =
                headersOf(
                    HttpHeaders.Server to listOf("cloudflare"),
                    "cf-ray" to listOf("media-ray"),
                    HttpHeaders.ContentType to listOf(ContentType.Text.Html.toString()),
                ),
        )
      } else {
        respond(byteArrayOf(1, 2, 3), HttpStatusCode.OK)
      }
    }
    val store = PawchiveCfSessionStore(TestSecretStore(), Json)
    val client =
        createCachedImageHttpClient(
            engine,
            ImageProgressTracker(),
            settings(),
            store,
            PawchiveChallengeResolver {
              resolutionCount++
              true
            },
        )

    assertContentEquals(
        byteArrayOf(1, 2, 3),
        client.get(MEDIA_URL).bodyAsBytes(),
    )
    assertEquals(2, requestCount)
    assertEquals(1, resolutionCount)
  }

  @Test
  fun streamDownloadSendsCfContextAndRetriesChallenge() = runTest {
    val requests = mutableListOf<HttpRequestData>()
    var resolutionCount = 0
    val engine = MockEngine { request ->
      requests += request
      if (requests.size == 1) {
        respond(
            content = "<title>Just a moment...</title><div id=\"challenge-running\"></div>",
            status = HttpStatusCode.Forbidden,
            headers =
                headersOf(
                    HttpHeaders.Server to listOf("cloudflare"),
                    "cf-ray" to listOf("download-ray"),
                    HttpHeaders.ContentType to listOf(ContentType.Text.Html.toString()),
                ),
        )
      } else {
        respond(byteArrayOf(9, 8, 7), HttpStatusCode.OK)
      }
    }
    val store = PawchiveCfSessionStore(TestSecretStore(), Json)
    store.save(SITE, PawchiveCfSession("cf_clearance=token", "Browser/1"))
    val client =
        createCachedImageHttpClient(
            engine,
            ImageProgressTracker(),
            settings(),
            store,
            PawchiveChallengeResolver {
              resolutionCount++
              true
            },
        )
    val downloaded = mutableListOf<Byte>()

    client.downloadMediaTo(FILE_URL) { buffer, count ->
      for (i in 0 until count) downloaded += buffer[i]
    }

    assertContentEquals(byteArrayOf(9, 8, 7), downloaded.toByteArray())
    assertEquals(2, requests.size)
    assertEquals(1, resolutionCount)
    assertNull(requests[0].headers[HttpHeaders.Cookie])
    assertEquals(KC_MEDIA_USER_AGENT, requests[0].headers[HttpHeaders.UserAgent])
    assertEquals("$SITE/", requests[0].headers[HttpHeaders.Referrer])
  }

  private fun client(engine: MockEngine, store: PawchiveCfSessionStore) =
      createCachedImageHttpClient(
          engine,
          ImageProgressTracker(),
          settings(),
          store,
          PawchiveChallengeResolver { true },
      )

  private fun settings(): AppSettings {
    val file = File.createTempFile("kc-media-settings", ".preferences_pb").apply { delete() }
    return AppSettings(
        PreferenceDataStoreFactory.createWithPath { file.absolutePath.toPath() },
        TestSecretStore(),
    )
  }

  companion object {
    private const val SITE = AppSettings.PAWCHIVE_DEFAULT_BASE_URL
    private val MEDIA_URL = requireNotNull(PawchiveOriginPolicy.mediaOrigin(SITE)) + "/data/a"
    private val FILE_URL = requireNotNull(PawchiveOriginPolicy.fileOrigin(SITE)) + "/data/a.bin"
  }
}
