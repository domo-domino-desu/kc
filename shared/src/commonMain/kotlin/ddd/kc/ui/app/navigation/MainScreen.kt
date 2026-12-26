package ddd.kc.ui.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import cafe.adriel.voyager.navigator.Navigator
import ddd.kc.generated.symbols.icons.materialsymbols.Icons
import ddd.kc.generated.symbols.icons.materialsymbols.icons.CommentW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.CommentW400OutlinedFill
import ddd.kc.generated.symbols.icons.materialsymbols.icons.ImageW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.ImageW400OutlinedFill
import ddd.kc.generated.symbols.icons.materialsymbols.icons.MenuW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.MenuW400OutlinedFill
import ddd.kc.generated.symbols.icons.materialsymbols.icons.PersonW400Outlined
import ddd.kc.generated.symbols.icons.materialsymbols.icons.PersonW400OutlinedFill
import ddd.kc.ui.pages.creators.CreatorsScreen
import ddd.kc.ui.pages.dm.DmScreen
import ddd.kc.ui.pages.more.MoreScreen
import ddd.kc.ui.pages.works.WorksScreen
import ddd.ui.app.navigation.AdaptiveTabScaffold
import ddd.ui.app.navigation.TabItem
import kc.shared.generated.resources.Res
import kc.shared.generated.resources.tab_creators
import kc.shared.generated.resources.tab_dm
import kc.shared.generated.resources.tab_more
import kc.shared.generated.resources.tab_works
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.stringResource

internal enum class MainTabSelectionAction {
  SelectTab,
  RepeatCurrentTab,
}

internal enum class MainTab {
  Creators,
  Works,
  Dm,
  More,
}

internal fun resolveMainTabSelectionAction(
    targetTab: MainTab,
    selectedTab: MainTab,
): MainTabSelectionAction =
    if (targetTab == selectedTab) MainTabSelectionAction.RepeatCurrentTab
    else MainTabSelectionAction.SelectTab

@Composable
private fun tabs() =
    listOf(
        TabItem(
            MainTab.Creators,
            stringResource(Res.string.tab_creators),
            "nav-creators",
            Icons.PersonW400OutlinedFill,
            Icons.PersonW400Outlined,
        ),
        TabItem(
            MainTab.Works,
            stringResource(Res.string.tab_works),
            "nav-works",
            Icons.ImageW400OutlinedFill,
            Icons.ImageW400Outlined,
        ),
        TabItem(
            MainTab.Dm,
            stringResource(Res.string.tab_dm),
            "nav-dm",
            Icons.CommentW400OutlinedFill,
            Icons.CommentW400Outlined,
        ),
        TabItem(
            MainTab.More,
            stringResource(Res.string.tab_more),
            "nav-more",
            Icons.MenuW400OutlinedFill,
            Icons.MenuW400Outlined,
        ),
    )

/**
 * Single root screen. Tab content is rendered inline; detail screens push onto the root navigator.
 */
@Serializable
class MainScreen : AppScreen {
  @Composable
  override fun Content() {
    val tabNavigation = LocalKcTabNavigationController.current
    val selectedTab = tabNavigation.selectedTab
    var currentTabReselectHandler by remember { mutableStateOf<(() -> Unit)?>(null) }
    val onReselectHandlerChanged = remember {
      { handler: (() -> Unit)? -> currentTabReselectHandler = handler }
    }

    val onTabSelected: (MainTab) -> Unit = { targetTab ->
      when (resolveMainTabSelectionAction(targetTab, selectedTab)) {
        MainTabSelectionAction.SelectTab -> {
          currentTabReselectHandler = null
          tabNavigation.select(targetTab)
        }
        MainTabSelectionAction.RepeatCurrentTab -> currentTabReselectHandler?.invoke()
      }
    }

    AdaptiveTabScaffold(
        destinations = tabs(),
        stateKey = selectedTab.name,
        currentTopLevelDestination = selectedTab,
        showNavigation = tabNavigation.currentDepth == 1,
        onTopLevelDestinationClick = { tab, _ -> onTabSelected(tab) },
    ) {
      when (selectedTab) {
        MainTab.Creators ->
            Navigator(CreatorsScreen()) { navigator ->
              RegisterTabNavigator(MainTab.Creators, navigator, onReselectHandlerChanged)
            }
        MainTab.Works ->
            Navigator(WorksScreen()) { navigator ->
              RegisterTabNavigator(MainTab.Works, navigator, onReselectHandlerChanged)
            }
        MainTab.Dm ->
            Navigator(DmScreen()) { navigator ->
              RegisterTabNavigator(MainTab.Dm, navigator, onReselectHandlerChanged)
            }
        MainTab.More ->
            Navigator(MoreScreen()) { navigator ->
              RegisterTabNavigator(MainTab.More, navigator, onReselectHandlerChanged)
            }
      }
    }
  }
}

@Composable
private fun RegisterTabNavigator(
    tab: MainTab,
    navigator: Navigator,
    onReselectHandlerChanged: ((() -> Unit)?) -> Unit,
) {
  val tabNavigation = LocalKcTabNavigationController.current
  tabNavigation.register(tab, navigator::push)
  tabNavigation.updateDepth(tab, navigator.size)
  androidx.compose.runtime.CompositionLocalProvider(
      LocalRootTabReselectRegistration provides onReselectHandlerChanged
  ) {
    cafe.adriel.voyager.navigator.CurrentScreen()
  }
}
