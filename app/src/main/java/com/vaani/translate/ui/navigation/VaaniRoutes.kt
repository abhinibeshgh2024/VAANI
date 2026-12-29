package com.vaani.translate.ui.navigation

object VaaniRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val CONVERSATION = "conversation"
    const val ONE_WAY = "one_way"
    const val INTERPRETER = "interpreter"
    const val LANGUAGE_SELECTION = "language_selection/{targetRole}"
    const val LANGUAGE_PACKS = "language_packs"
    const val HISTORY = "history"
    const val FAVOURITES = "favourites"
    const val CAMERA = "camera"
    const val IMAGE = "image"
    const val SETTINGS = "settings"
    const val ABOUT = "about"

    fun languageSelection(role: String): String = "language_selection/$role"

    const val ROLE_SOURCE = "source"
    const val ROLE_TARGET = "target"
    const val ROLE_DEFAULT_SOURCE = "default_source"
    const val ROLE_DEFAULT_TARGET = "default_target"
}
