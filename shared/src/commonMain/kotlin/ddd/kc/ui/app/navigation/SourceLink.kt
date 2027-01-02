package ddd.kc.ui.app.navigation

import io.ktor.http.Url

internal data class SourceLink(
    val service: String,
    val value: String,
    val post: Boolean = false,
    val byId: Boolean = false,
)

internal fun parseSourceLink(raw: String): SourceLink? {
  val text = raw.trim()
  if (!text.startsWith("https://", true) && !text.startsWith("http://", true)) return null
  val url = runCatching { Url(text) }.getOrNull() ?: return null
  if (url.user != null || url.password != null) return null
  val host = url.host.lowercase().removePrefix("www.")
  val path = url.encodedPath.trim('/').split('/')
  val first = path.first()
  fun handle(service: String, name: String?) =
      name
          ?.takeIf { it.matches(Regex("[a-zA-Z0-9_.-]+")) && it != "." && it != ".." }
          ?.let { SourceLink(service, it) }
  fun post(service: String, id: String?) =
      id?.takeIf { it.matches(Regex("[0-9]+")) }?.let { SourceLink(service, it, post = true) }
  return when (host) {
    "pawchive.st",
    "pawchive.pw" ->
        if (path.size == 3 && path[1] == "post" && first.matches(Regex("[a-z]+")))
            post(first, path.last())
        else null
    "patreon.com" ->
        when {
          first == "posts" -> post("patreon", path.getOrNull(1)?.substringAfterLast('-'))
          path.size == 3 && path[1] == "posts" -> post("patreon", path[2].substringAfterLast('-'))
          first == "user" ->
              url.parameters["u"]
                  ?.takeIf { it.matches(Regex("[0-9]+")) }
                  ?.let { SourceLink("patreon", it, byId = true) }
          first in setOf("c", "cw") -> handle("patreon", path.getOrNull(1))
          path.size == 1 &&
              first !in
                  setOf(
                      "home",
                      "login",
                      "signup",
                      "settings",
                      "messages",
                      "explore",
                      "join",
                      "search",
                      "about",
                      "privacy",
                      "legal",
                      "create",
                      "checkout",
                  ) -> handle("patreon", first)
          else -> null
        }
    "fanbox.cc" ->
        when {
          first.startsWith("@") && path.getOrNull(1) == "posts" && path.size >= 3 ->
              post("fanbox", path[2])
          first.startsWith("@") -> handle("fanbox", first.drop(1))
          else -> null
        }
    "subscribestar.com",
    "subscribestar.adult" ->
        if (first == "posts") post("subscribestar", path.getOrNull(1))
        else if (path.size == 1 && first !in setOf("login", "signup", "privacy", "terms"))
            handle("subscribestar", first)
        else null
    else -> {
      val sub = host.removeSuffix(".fanbox.cc")
      if (sub == host || '.' in sub || sub in setOf("api", "accounts", "downloads")) null
      else if (first == "posts" && path.size > 1) post("fanbox", path[1])
      else if (first in setOf("", "posts", "plans")) handle("fanbox", sub) else null
    }
  }
}
