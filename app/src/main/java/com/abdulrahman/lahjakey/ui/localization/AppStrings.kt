package com.abdulrahman.lahjakey.ui.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.abdulrahman.lahjakey.data.preferences.AppLanguage

@Immutable
data class AppStrings(
    val isArabic: Boolean,
    val appDisplayName: String,
    val navPlayground: String,
    val navDialects: String,
    val navAppearance: String,
    val navSettings: String,
    val developerName: String,
    val developerRole: String,
    val developerEmail: String
)

val ArabicAppStrings = AppStrings(
    isArabic = true,
    appDisplayName = "لهجة كي",
    navPlayground = "التجربة",
    navDialects = "اللهجات",
    navAppearance = "المظهر",
    navSettings = "الإعدادات",
    developerName = "Abdulrahman Yaser Mohammad",
    developerRole = "مشروع علوم حاسوب مستقل — جامعة الموصل",
    developerEmail = "abdulrahman.yaser.cs@gmail.com"
)

val EnglishAppStrings = AppStrings(
    isArabic = false,
    appDisplayName = "LahjaKey",
    navPlayground = "Playground",
    navDialects = "Dialects",
    navAppearance = "Appearance",
    navSettings = "Settings",
    developerName = "Abdulrahman Yaser Mohammad",
    developerRole = "Independent Computer Science Project, University of Mosul",
    developerEmail = "abdulrahman.yaser.cs@gmail.com"
)

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicAppStrings }

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.ARABIC) ArabicAppStrings else EnglishAppStrings
