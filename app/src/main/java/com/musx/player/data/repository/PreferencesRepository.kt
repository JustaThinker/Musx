package com.musx.player.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.musx.player.data.model.AccentColor
import com.musx.player.data.model.FontOption
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "musx_preferences"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_ACCENT_COLOR = "key_accent_color"
        private const val KEY_FONT_OPTION = "key_font_option"
        private const val KEY_PLAYER_STYLE = "key_player_style"
        private const val KEY_PAUSE_ON_HEADSET = "key_pause_on_headset"
        private const val KEY_HANDLE_AUDIO_FOCUS = "key_handle_audio_focus"
        private const val KEY_RECENT_SEARCHES = "key_recent_searches"
        private const val KEY_FAVORITE_IDS = "key_favorite_ids"
        private const val KEY_REDUCE_BLUR = "key_reduce_blur"
    }

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _accentColor = MutableStateFlow(readAccentColor())
    val accentColor: StateFlow<AccentColor> = _accentColor.asStateFlow()

    private val _fontOption = MutableStateFlow(readFontOption())
    val fontOption: StateFlow<FontOption> = _fontOption.asStateFlow()

    private val _playerStyle = MutableStateFlow(readPlayerStyle())
    val playerStyle: StateFlow<PlayerStyle> = _playerStyle.asStateFlow()

    private val _pauseOnHeadsetDisconnect =
        MutableStateFlow(prefs.getBoolean(KEY_PAUSE_ON_HEADSET, true))
    val pauseOnHeadsetDisconnect: StateFlow<Boolean> = _pauseOnHeadsetDisconnect.asStateFlow()

    private val _handleAudioFocus =
        MutableStateFlow(prefs.getBoolean(KEY_HANDLE_AUDIO_FOCUS, true))
    val handleAudioFocus: StateFlow<Boolean> = _handleAudioFocus.asStateFlow()

    private val _reduceBlur =
        MutableStateFlow(prefs.getBoolean(KEY_REDUCE_BLUR, false))
    val reduceBlur: StateFlow<Boolean> = _reduceBlur.asStateFlow()

    private val _recentSearches = MutableStateFlow(readRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _favoriteIds = MutableStateFlow(readFavorites())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private fun readThemeMode(): ThemeMode {
        val name = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        return try {
            ThemeMode.valueOf(name)
        } catch (e: Exception) {
            ThemeMode.DARK
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    private fun readAccentColor(): AccentColor {
        val name = prefs.getString(KEY_ACCENT_COLOR, AccentColor.RED.name) ?: AccentColor.RED.name
        return try {
            AccentColor.valueOf(name)
        } catch (e: Exception) {
            AccentColor.RED
        }
    }

    fun setAccentColor(color: AccentColor) {
        prefs.edit().putString(KEY_ACCENT_COLOR, color.name).apply()
        _accentColor.value = color
    }

    private fun readFontOption(): FontOption {
        val name = prefs.getString(KEY_FONT_OPTION, FontOption.MUSX_DEFAULT.name)
            ?: FontOption.MUSX_DEFAULT.name
        return runCatching { FontOption.valueOf(name) }.getOrDefault(FontOption.MUSX_DEFAULT)
    }

    fun setFontOption(option: FontOption) {
        prefs.edit().putString(KEY_FONT_OPTION, option.name).apply()
        _fontOption.value = option
    }

    private fun readPlayerStyle(): PlayerStyle {
        val name = prefs.getString(KEY_PLAYER_STYLE, PlayerStyle.MUSX.name) ?: PlayerStyle.MUSX.name
        return runCatching { PlayerStyle.valueOf(name) }.getOrDefault(PlayerStyle.MUSX)
    }

    fun setPlayerStyle(style: PlayerStyle) {
        prefs.edit().putString(KEY_PLAYER_STYLE, style.name).apply()
        _playerStyle.value = style
    }

    fun setPauseOnHeadsetDisconnect(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PAUSE_ON_HEADSET, enabled).apply()
        _pauseOnHeadsetDisconnect.value = enabled
    }

    fun setHandleAudioFocus(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HANDLE_AUDIO_FOCUS, enabled).apply()
        _handleAudioFocus.value = enabled
    }

    fun setReduceBlur(reduce: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_BLUR, reduce).apply()
        _reduceBlur.value = reduce
    }

    fun addRecentSearch(query: String) {
        if (query.isBlank()) return
        val current = _recentSearches.value.toMutableList()
        current.remove(query)
        current.add(0, query)
        val limited = current.take(15)
        prefs.edit().putString(KEY_RECENT_SEARCHES, limited.joinToString("|||")).apply()
        _recentSearches.value = limited
    }

    fun clearRecentSearches() {
        prefs.edit().remove(KEY_RECENT_SEARCHES).apply()
        _recentSearches.value = emptyList()
    }

    private fun readRecentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("|||").filter { it.isNotBlank() }
    }

    fun toggleFavorite(videoId: String) {
        val current = _favoriteIds.value.toMutableSet()
        if (current.contains(videoId)) {
            current.remove(videoId)
        } else {
            current.add(videoId)
        }
        prefs.edit().putStringSet(KEY_FAVORITE_IDS, current).apply()
        _favoriteIds.value = current
    }

    fun isFavorite(videoId: String): Boolean = _favoriteIds.value.contains(videoId)

    private fun readFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITE_IDS, emptySet()) ?: emptySet()
    }
}
