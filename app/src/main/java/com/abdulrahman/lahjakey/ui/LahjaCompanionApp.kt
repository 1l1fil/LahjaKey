package com.abdulrahman.lahjakey.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.preferences.AppLanguage
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.localization.stringsFor
import com.abdulrahman.lahjakey.ui.screens.AppearanceScreen
import com.abdulrahman.lahjakey.ui.screens.DialectsShortcutsScreen
import com.abdulrahman.lahjakey.ui.screens.OnboardingScreen
import com.abdulrahman.lahjakey.ui.screens.PersonalDictionaryScreen
import com.abdulrahman.lahjakey.ui.screens.PlaygroundScreen
import com.abdulrahman.lahjakey.ui.screens.SettingsScreen
import com.abdulrahman.lahjakey.ui.theme.LahjaTheme

private enum class CompanionTab(val icon: ImageVector) {
    PLAYGROUND(Icons.Rounded.AutoAwesome),
    DIALECTS(Icons.Rounded.Translate),
    APPEARANCE(Icons.Rounded.Palette),
    SETTINGS(Icons.Rounded.Settings)
}

@Composable
fun LahjaCompanionApp(container: AppContainer) {
    val prefs by container.preferencesRepository.preferencesFlow.collectAsState(initial = UserPreferences())
    val strings = remember(prefs.appLanguage) { stringsFor(prefs.appLanguage) }
    val layoutDirection = if (prefs.appLanguage == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    var forceOnboarding by remember { mutableStateOf(false) }
    var showPersonalDictionary by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(CompanionTab.PLAYGROUND) }

    BackHandler(enabled = showPersonalDictionary) {
        showPersonalDictionary = false
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val isLargeScreen = screenWidthDp >= 600

    CompositionLocalProvider(
        LocalAppStrings provides strings,
        LocalLayoutDirection provides layoutDirection
    ) {
        LahjaTheme(
            themeId = prefs.themeId,
            useDynamicColor = prefs.useDynamicColor
        ) {
            if (!prefs.onboardingCompleted || forceOnboarding) {
                OnboardingScreen(
                    container = container,
                    prefs = prefs,
                    onFinish = { forceOnboarding = false }
                )
            } else {
                val tabLabel: (CompanionTab) -> String = { tab ->
                    when (tab) {
                        CompanionTab.PLAYGROUND -> strings.navPlayground
                        CompanionTab.DIALECTS -> strings.navDialects
                        CompanionTab.APPEARANCE -> strings.navAppearance
                        CompanionTab.SETTINGS -> strings.navSettings
                    }
                }

                val screenContent: @Composable (Modifier) -> Unit = { modifier ->
                    Box(modifier = modifier) {
                        if (showPersonalDictionary && activeTab == CompanionTab.SETTINGS) {
                            PersonalDictionaryScreen(
                                container = container,
                                prefs = prefs,
                                onBack = { showPersonalDictionary = false }
                            )
                        } else {
                            when (activeTab) {
                                CompanionTab.PLAYGROUND -> PlaygroundScreen(container = container, prefs = prefs)
                                CompanionTab.DIALECTS -> DialectsShortcutsScreen(container = container, prefs = prefs)
                                CompanionTab.APPEARANCE -> AppearanceScreen(container = container, prefs = prefs)
                                CompanionTab.SETTINGS -> SettingsScreen(
                                    container = container,
                                    prefs = prefs,
                                    onOpenOnboarding = { forceOnboarding = true },
                                    onOpenPersonalDictionary = { showPersonalDictionary = true }
                                )
                            }
                        }
                    }
                }

                if (isLargeScreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        NavigationRail {
                            CompanionTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = activeTab == tab,
                                    onClick = { activeTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tabLabel(tab)) },
                                    label = { Text(tabLabel(tab)) }
                                )
                            }
                        }
                        screenContent(Modifier.weight(1f))
                    }
                } else {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        bottomBar = {
                            NavigationBar {
                                CompanionTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = activeTab == tab,
                                        onClick = { activeTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tabLabel(tab)) },
                                        label = { Text(tabLabel(tab)) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        screenContent(
                            Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
