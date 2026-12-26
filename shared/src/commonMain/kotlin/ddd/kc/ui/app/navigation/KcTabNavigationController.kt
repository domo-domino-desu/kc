package ddd.kc.ui.app.navigation

import androidx.compose.runtime.compositionLocalOf
import ddd.ui.app.navigation.TabNavigationController

internal class KcTabNavigationController :
    TabNavigationController<MainTab, AppScreen>(MainTab.Creators)

internal val LocalKcTabNavigationController =
    compositionLocalOf<KcTabNavigationController> { error("KcTabNavigationController missing") }
