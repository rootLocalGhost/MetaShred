package com.rootlocalghost.metashred.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Supported theme appearance modes. */
enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("System", "Follow Android light or dark setting"),
    LIGHT("Light", "Bright canvas for daylight use"),
    DARK("Dark", "Deep olive surface for low light"),
    BLACK("Black", "True black surface for AMOLED screens")
}

/** Supported font family presets. */
enum class FontChoice(val label: String, val description: String) {
    GOOGLE_SANS_FLEX("Google Sans Flex", "Default rounded geometric sans"),
    SIGNATURE("Plus Jakarta + Inter", "Signature heading and body pair"),
    SYSTEM("System Default", "Use the device system typeface")
}

/** Snapshot of user-configurable app preferences. */
data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val fontChoice: FontChoice = FontChoice.GOOGLE_SANS_FLEX
)

/** Stores small UI preferences locally without network or backup access. */
class AppPreferencesRepository(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<AppPreferencesState> = _state.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _state.value = _state.value.copy(themeMode = mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        _state.value = _state.value.copy(dynamicColor = enabled)
    }

    fun setFontChoice(choice: FontChoice) {
        prefs.edit().putString(KEY_FONT_CHOICE, choice.name).apply()
        _state.value = _state.value.copy(fontChoice = choice)
    }

    private fun load(): AppPreferencesState {
        val themeName = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.SYSTEM
        val dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        val fontName = prefs.getString(KEY_FONT_CHOICE, FontChoice.GOOGLE_SANS_FLEX.name)
        val fontChoice = FontChoice.entries.firstOrNull { it.name == fontName }
            ?: FontChoice.GOOGLE_SANS_FLEX

        return AppPreferencesState(
            themeMode = themeMode,
            dynamicColor = dynamicColor,
            fontChoice = fontChoice
        )
    }

    companion object {
        private const val PREFS_NAME = "metashred_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_FONT_CHOICE = "font_choice"
    }
}
