package ddd.kc.ui.app.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class MainScreenTest {
  @Test
  fun selectingDifferentTabSelectsTab() {
    assertEquals(
        MainTabSelectionAction.SelectTab,
        resolveMainTabSelectionAction(targetTab = MainTab.Works, selectedTab = MainTab.Creators),
    )
  }

  @Test
  fun selectingCurrentTabRepeatsCurrentTab() {
    assertEquals(
        MainTabSelectionAction.RepeatCurrentTab,
        resolveMainTabSelectionAction(targetTab = MainTab.Dm, selectedTab = MainTab.Dm),
    )
  }

  @Test
  fun pawchivePwLinksResolveToInternalRoutes() {
    assertNotNull(
        parseKcRouteTarget(
            "https://pawchive.pw/patreon/user/artist/post/post1",
            NavigationWindowStore(),
        )
    )
  }

  @Test
  fun sourceLinksPreserveIdentity() {
    assertEquals(
        SourceLink("patreon", "148486910", post = true),
        parseSourceLink("https://www.patreon.com/ozoneserpent/posts/miltank-virus-148486910"),
    )
    assertEquals(
        SourceLink("patreon", "Xipa645"),
        parseSourceLink("https://www.patreon.com/cw/Xipa645?x=1"),
    )
    assertEquals(
        SourceLink("patreon", "92286980", byId = true),
        parseSourceLink("https://patreon.com/user?u=92286980"),
    )
    assertEquals(
        SourceLink("patreon", "123", post = true),
        parseSourceLink("https://patreon.com/posts/foo-123#comments"),
    )
    assertEquals(SourceLink("fanbox", "anna-anon"), parseSourceLink("https://anna-anon.fanbox.cc/"))
    for (url in
        listOf(
            "https://www.fanbox.cc/@anna-anon/posts/123",
            "https://anna-anon.fanbox.cc/posts/123",
            "https://pawchive.pw/fanbox/post/123",
        )) {
      assertEquals(SourceLink("fanbox", "123", post = true), parseSourceLink(url))
      assertNotNull(parseKcRouteTarget(url, NavigationWindowStore()))
    }
    assertEquals(null, parseSourceLink("https://foo.fanbox.cc.example/posts/123"))
    assertEquals(null, parseSourceLink("https://patreon.com/login"))
  }
}
