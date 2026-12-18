package com.musx.player.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.musx.player.data.model.AppIconType
import com.musx.player.data.model.AudioQuality
import com.musx.player.data.model.LibrarySort
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.ThemeMode
import com.musx.player.data.model.Song
import com.musx.player.data.model.YouTubeAccount
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class PreferencesRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "musx_preferences"
        private const val KEY_THEME_MODE = "key_theme_mode"
        private const val KEY_APP_ICON_TYPE = "key_app_icon_type"
        private const val KEY_PLAYER_STYLE = "key_player_style"
        private const val KEY_PLAYBACK_SPEED = "key_playback_speed"
        private const val KEY_SKIP_SILENCE = "key_skip_silence"
        private const val KEY_STOP_ON_TASK_REMOVED = "key_stop_on_task_removed"
        private const val KEY_SHUFFLE_ENABLED = "key_shuffle_enabled"
        private const val KEY_REPEAT_MODE = "key_repeat_mode"
        private const val KEY_PAUSE_ON_HEADSET = "key_pause_on_headset"
        private const val KEY_HANDLE_AUDIO_FOCUS = "key_handle_audio_focus"
        private const val KEY_RECENT_SEARCHES = "key_recent_searches"
        private const val KEY_FAVORITE_IDS = "key_favorite_ids"
        private const val KEY_REDUCE_BLUR = "key_reduce_blur"
        private const val KEY_LIQUID_GLASS = "key_liquid_glass"
        private const val KEY_HOME_AMBIENT_GRADIENT = "key_home_ambient_gradient"
        private const val KEY_AUDIO_QUALITY = "key_audio_quality"
        private const val KEY_DATA_SAVER = "key_data_saver"
        private const val KEY_WIFI_ONLY_STREAMING = "key_wifi_only_streaming"
        private const val KEY_LISTEN_HISTORY = "key_listen_history"
        // Home feed filters
        private const val KEY_HIDE_SPEED_DIAL = "key_hide_speed_dial"
        private const val KEY_HIDE_DAILY_DISCOVER = "key_hide_daily_discover"
        private const val KEY_HIDE_FORGOTTEN_FAVORITES = "key_hide_forgotten_favorites"
        private const val KEY_HIDE_HOME_VIDEOS = "key_hide_home_videos"
        private const val KEY_HIDE_RECENTS_SHELF = "key_hide_recents_shelf"
        private const val KEY_HIDE_LIVE_SHELVES = "key_hide_live_shelves"
        private const val KEY_HIDE_GUEST_QUICK_PICKS = "key_hide_guest_quick_picks"
        private const val KEY_HIDE_DUPLICATE_SHELVES = "key_hide_duplicate_shelves"
        private const val KEY_HIDE_SIGN_IN_BANNER = "key_hide_sign_in_banner"
        private const val KEY_SHOW_SPOTIFY_IN_FEED = "key_show_spotify_in_feed"
        // Playback extras
        private const val KEY_AUTOPLAY = "key_autoplay"
        private const val KEY_AUTO_UPDATE_CHECK = "key_auto_update_check"
        private const val KEY_LOUDNESS_OFF_SPEAKER = "key_loudness_off_speaker"
        // Player UI
        private const val KEY_ANIMATED_CANVAS = "key_animated_canvas"
        private const val KEY_CANVAS_OVER_CELLULAR = "key_canvas_over_cellular"
        private const val KEY_HIDE_VOLUME_BAR = "key_hide_volume_bar"
        private const val KEY_SHOW_QUALITY_ON_PLAYER = "key_show_quality_on_player"
        private const val KEY_DISABLE_NAVBAR_SHRINK = "key_disable_navbar_shrink"
        // Lyrics
        private const val KEY_LYRICS_OFFSET_MS = "key_lyrics_offset_ms"
        private const val KEY_SYNCED_LYRICS = "key_synced_lyrics"
        // Content filters
        private const val KEY_FILTER_NON_MUSIC = "key_filter_non_music"
        private const val KEY_FILTER_AI_CONTENT = "key_filter_ai_content"
        private const val KEY_HIDE_YOUTUBE_UPLOADS = "key_hide_youtube_uploads"
        // Scrobbling
        private const val KEY_LISTENBRAINZ_ENABLED = "key_listenbrainz_enabled"
        private const val KEY_LISTENBRAINZ_TOKEN = "key_listenbrainz_token"
        private const val KEY_LASTFM_ENABLED = "key_lastfm_enabled"
        private const val KEY_LASTFM_PRIMARY_ARTIST_ONLY = "key_lastfm_primary_artist_only"
        // Account privacy
        private const val KEY_INCOGNITO_MODE = "key_incognito_mode"
        // Intelligence & Recommendations
        private const val KEY_PLAY_COUNTS = "key_play_counts"
        private const val KEY_LAST_PLAYED = "key_last_played"
        private const val KEY_PINNED_SPEED_DIAL = "key_pinned_speed_dial"
        // Audio cache
        private const val KEY_AUDIO_CACHE_LIMIT_BYTES = "key_audio_cache_limit_bytes"
        private const val KEY_SHOW_CACHE_FOLDER = "key_show_cache_folder"
        // Library
        private const val KEY_PINNED_PLAYLISTS = "key_pinned_playlists"
        private const val KEY_SAVED_COLLECTIONS = "key_saved_collections"
        private const val KEY_SUBSCRIBED_ARTISTS = "key_subscribed_artists"
        private const val KEY_LIBRARY_SORT = "key_library_sort"
    }

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appIconType = MutableStateFlow(readAppIconType())
    val appIconType: StateFlow<AppIconType> = _appIconType.asStateFlow()


    private val _playerStyle = MutableStateFlow(readPlayerStyle())
    val playerStyle: StateFlow<PlayerStyle> = _playerStyle.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(prefs.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.25f, 3f))
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _skipSilence = MutableStateFlow(prefs.getBoolean(KEY_SKIP_SILENCE, false))
    val skipSilence: StateFlow<Boolean> = _skipSilence.asStateFlow()

    private val _stopOnTaskRemoved = MutableStateFlow(prefs.getBoolean(KEY_STOP_ON_TASK_REMOVED, true))
    val stopOnTaskRemoved: StateFlow<Boolean> = _stopOnTaskRemoved.asStateFlow()

    private val _shuffleEnabled = MutableStateFlow(prefs.getBoolean(KEY_SHUFFLE_ENABLED, false))
    val shuffleEnabled: StateFlow<Boolean> = _shuffleEnabled.asStateFlow()

    private val _repeatMode = MutableStateFlow(
        runCatching { RepeatMode.valueOf(prefs.getString(KEY_REPEAT_MODE, RepeatMode.OFF.name) ?: RepeatMode.OFF.name) }
            .getOrDefault(RepeatMode.OFF)
    )
    val repeatMode: StateFlow<RepeatMode> = _repeatMode.asStateFlow()

    private val _pauseOnHeadsetDisconnect =
        MutableStateFlow(prefs.getBoolean(KEY_PAUSE_ON_HEADSET, true))
    val pauseOnHeadsetDisconnect: StateFlow<Boolean> = _pauseOnHeadsetDisconnect.asStateFlow()

    private val _handleAudioFocus =
        MutableStateFlow(prefs.getBoolean(KEY_HANDLE_AUDIO_FOCUS, true))
    val handleAudioFocus: StateFlow<Boolean> = _handleAudioFocus.asStateFlow()

    private val _reduceBlur =
        MutableStateFlow(prefs.getBoolean(KEY_REDUCE_BLUR, false))
    val reduceBlur: StateFlow<Boolean> = _reduceBlur.asStateFlow()

    private val _liquidGlass = MutableStateFlow(prefs.getBoolean(KEY_LIQUID_GLASS, false))
    val liquidGlass: StateFlow<Boolean> = _liquidGlass.asStateFlow()

    private val _homeAmbientGradient =
        MutableStateFlow(prefs.getBoolean(KEY_HOME_AMBIENT_GRADIENT, true))
    val homeAmbientGradient: StateFlow<Boolean> = _homeAmbientGradient.asStateFlow()

    private val _audioQuality = MutableStateFlow(readAudioQuality())
    val audioQuality: StateFlow<AudioQuality> = _audioQuality.asStateFlow()

    private val _dataSaver = MutableStateFlow(prefs.getBoolean(KEY_DATA_SAVER, false))
    val dataSaver: StateFlow<Boolean> = _dataSaver.asStateFlow()

    private val _wifiOnlyStreaming = MutableStateFlow(prefs.getBoolean(KEY_WIFI_ONLY_STREAMING, false))
    val wifiOnlyStreaming: StateFlow<Boolean> = _wifiOnlyStreaming.asStateFlow()

    private val _equalizerEnabled = MutableStateFlow(prefs.getBoolean("key_eq_enabled", false))
    val equalizerEnabled: StateFlow<Boolean> = _equalizerEnabled.asStateFlow()

    private val _equalizerPreset = MutableStateFlow(
        runCatching { com.musx.player.playback.EqualizerPreset.valueOf(prefs.getString("key_eq_preset", com.musx.player.playback.EqualizerPreset.FLAT.name) ?: com.musx.player.playback.EqualizerPreset.FLAT.name) }.getOrDefault(com.musx.player.playback.EqualizerPreset.FLAT)
    )
    val equalizerPreset: StateFlow<com.musx.player.playback.EqualizerPreset> = _equalizerPreset.asStateFlow()

    private val _loudnessNormalization = MutableStateFlow(prefs.getBoolean("key_loudness_norm", true))
    val loudnessNormalization: StateFlow<Boolean> = _loudnessNormalization.asStateFlow()

    private val _spatialAudio = MutableStateFlow(prefs.getBoolean("key_spatial_audio", false))
    val spatialAudio: StateFlow<Boolean> = _spatialAudio.asStateFlow()

    private val _crossfadeSeconds = MutableStateFlow(prefs.getInt("key_crossfade_sec", 0))
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    private val _outputPcmMode = MutableStateFlow(
        runCatching { com.musx.player.data.model.OutputPcmMode.valueOf(prefs.getString("key_pcm_mode", com.musx.player.data.model.OutputPcmMode.PCM_16.name) ?: com.musx.player.data.model.OutputPcmMode.PCM_16.name) }.getOrDefault(com.musx.player.data.model.OutputPcmMode.PCM_16)
    )
    val outputPcmMode: StateFlow<com.musx.player.data.model.OutputPcmMode> = _outputPcmMode.asStateFlow()

    private val _recentSearches = MutableStateFlow(readRecentSearches())
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    private val _favoriteIds = MutableStateFlow(readFavorites())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    private val _listenHistory = MutableStateFlow(readListenHistory())
    val listenHistory: StateFlow<List<Song>> = _listenHistory.asStateFlow()

    private val _playCounts = MutableStateFlow(readPlayCounts())
    val playCounts: StateFlow<Map<String, Int>> = _playCounts.asStateFlow()

    private val _lastPlayedTimestamps = MutableStateFlow(readLastPlayedTimestamps())
    val lastPlayedTimestamps: StateFlow<Map<String, Long>> = _lastPlayedTimestamps.asStateFlow()

    private val _pinnedSpeedDial = MutableStateFlow(readPinnedSpeedDial())
    val pinnedSpeedDial: StateFlow<Set<String>> = _pinnedSpeedDial.asStateFlow()

    private val _pinnedPlaylists = MutableStateFlow(readPinnedPlaylists())
    val pinnedPlaylists: StateFlow<List<String>> = _pinnedPlaylists.asStateFlow()

    private val _savedCollections = MutableStateFlow(
        prefs.getStringSet(KEY_SAVED_COLLECTIONS, emptySet()) ?: emptySet()
    )
    val savedCollections: StateFlow<Set<String>> = _savedCollections.asStateFlow()

    private val _subscribedArtists = MutableStateFlow(
        prefs.getStringSet(KEY_SUBSCRIBED_ARTISTS, emptySet()) ?: emptySet()
    )
    val subscribedArtists: StateFlow<Set<String>> = _subscribedArtists.asStateFlow()

    private val _librarySort = MutableStateFlow(readLibrarySort())
    val librarySort: StateFlow<LibrarySort> = _librarySort.asStateFlow()

    private val _showCacheFolder = MutableStateFlow(prefs.getBoolean(KEY_SHOW_CACHE_FOLDER, false))
    val showCacheFolder: StateFlow<Boolean> = _showCacheFolder.asStateFlow()

    // ── Home feed filters ──────────────────────────────────────────────────
    private val _hideSpeedDial = MutableStateFlow(prefs.getBoolean(KEY_HIDE_SPEED_DIAL, false))
    val hideSpeedDial: StateFlow<Boolean> = _hideSpeedDial.asStateFlow()

    private val _hideDailyDiscover = MutableStateFlow(prefs.getBoolean(KEY_HIDE_DAILY_DISCOVER, false))
    val hideDailyDiscover: StateFlow<Boolean> = _hideDailyDiscover.asStateFlow()

    private val _hideForgottenFavorites = MutableStateFlow(prefs.getBoolean(KEY_HIDE_FORGOTTEN_FAVORITES, false))
    val hideForgottenFavorites: StateFlow<Boolean> = _hideForgottenFavorites.asStateFlow()

    private val _hideHomeVideos = MutableStateFlow(prefs.getBoolean(KEY_HIDE_HOME_VIDEOS, false))
    val hideHomeVideos: StateFlow<Boolean> = _hideHomeVideos.asStateFlow()

    private val _hideRecentsShelf = MutableStateFlow(prefs.getBoolean(KEY_HIDE_RECENTS_SHELF, false))
    val hideRecentsShelf: StateFlow<Boolean> = _hideRecentsShelf.asStateFlow()

    private val _hideLiveShelves = MutableStateFlow(prefs.getBoolean(KEY_HIDE_LIVE_SHELVES, false))
    val hideLiveShelves: StateFlow<Boolean> = _hideLiveShelves.asStateFlow()

    private val _hideGuestQuickPicks = MutableStateFlow(prefs.getBoolean(KEY_HIDE_GUEST_QUICK_PICKS, false))
    val hideGuestQuickPicks: StateFlow<Boolean> = _hideGuestQuickPicks.asStateFlow()

    private val _hideDuplicateShelves = MutableStateFlow(prefs.getBoolean(KEY_HIDE_DUPLICATE_SHELVES, false))
    val hideDuplicateShelves: StateFlow<Boolean> = _hideDuplicateShelves.asStateFlow()

    private val _hideSignInBanner = MutableStateFlow(prefs.getBoolean(KEY_HIDE_SIGN_IN_BANNER, false))
    val hideSignInBanner: StateFlow<Boolean> = _hideSignInBanner.asStateFlow()

    private val _showSpotifyInFeed = MutableStateFlow(prefs.getBoolean(KEY_SHOW_SPOTIFY_IN_FEED, false))
    val showSpotifyInFeed: StateFlow<Boolean> = _showSpotifyInFeed.asStateFlow()

    // ── Playback extras ────────────────────────────────────────────────────
    private val _autoplay = MutableStateFlow(prefs.getBoolean(KEY_AUTOPLAY, true))
    val autoplay: StateFlow<Boolean> = _autoplay.asStateFlow()

    private val _autoUpdateCheck = MutableStateFlow(prefs.getBoolean(KEY_AUTO_UPDATE_CHECK, true))
    val autoUpdateCheck: StateFlow<Boolean> = _autoUpdateCheck.asStateFlow()

    private val _loudnessOffOnSpeaker = MutableStateFlow(prefs.getBoolean(KEY_LOUDNESS_OFF_SPEAKER, false))
    val loudnessOffOnSpeaker: StateFlow<Boolean> = _loudnessOffOnSpeaker.asStateFlow()

    // ── Player UI ──────────────────────────────────────────────────────────
    private val _animatedCanvas = MutableStateFlow(prefs.getBoolean(KEY_ANIMATED_CANVAS, true))
    val animatedCanvas: StateFlow<Boolean> = _animatedCanvas.asStateFlow()

    private val _canvasOverCellular = MutableStateFlow(prefs.getBoolean(KEY_CANVAS_OVER_CELLULAR, false))
    val canvasOverCellular: StateFlow<Boolean> = _canvasOverCellular.asStateFlow()

    private val _hideVolumeBar = MutableStateFlow(prefs.getBoolean(KEY_HIDE_VOLUME_BAR, false))
    val hideVolumeBar: StateFlow<Boolean> = _hideVolumeBar.asStateFlow()

    private val _showQualityOnPlayer = MutableStateFlow(prefs.getBoolean(KEY_SHOW_QUALITY_ON_PLAYER, false))
    val showQualityOnPlayer: StateFlow<Boolean> = _showQualityOnPlayer.asStateFlow()

    private val _disableNavbarShrink = MutableStateFlow(prefs.getBoolean(KEY_DISABLE_NAVBAR_SHRINK, false))
    val disableNavbarShrink: StateFlow<Boolean> = _disableNavbarShrink.asStateFlow()

    // ── Lyrics ─────────────────────────────────────────────────────────────
    private val _lyricsOffsetMs = MutableStateFlow(prefs.getInt(KEY_LYRICS_OFFSET_MS, 0))
    val lyricsOffsetMs: StateFlow<Int> = _lyricsOffsetMs.asStateFlow()

    private val _syncedLyrics = MutableStateFlow(prefs.getBoolean(KEY_SYNCED_LYRICS, true))
    val syncedLyrics: StateFlow<Boolean> = _syncedLyrics.asStateFlow()

    // ── Content filters ────────────────────────────────────────────────────
    private val _filterNonMusicAudio = MutableStateFlow(prefs.getBoolean(KEY_FILTER_NON_MUSIC, false))
    val filterNonMusicAudio: StateFlow<Boolean> = _filterNonMusicAudio.asStateFlow()

    private val _filterAiContent = MutableStateFlow(prefs.getBoolean(KEY_FILTER_AI_CONTENT, false))
    val filterAiContent: StateFlow<Boolean> = _filterAiContent.asStateFlow()

    private val _hideYouTubeUploads = MutableStateFlow(prefs.getBoolean(KEY_HIDE_YOUTUBE_UPLOADS, false))
    val hideYouTubeUploads: StateFlow<Boolean> = _hideYouTubeUploads.asStateFlow()

    // ── Scrobbling ─────────────────────────────────────────────────────────
    private val _listenBrainzEnabled = MutableStateFlow(prefs.getBoolean(KEY_LISTENBRAINZ_ENABLED, false))
    val listenBrainzEnabled: StateFlow<Boolean> = _listenBrainzEnabled.asStateFlow()

    private val _listenBrainzToken = MutableStateFlow(prefs.getString(KEY_LISTENBRAINZ_TOKEN, "") ?: "")
    val listenBrainzToken: StateFlow<String> = _listenBrainzToken.asStateFlow()

    private val _lastFmEnabled = MutableStateFlow(prefs.getBoolean(KEY_LASTFM_ENABLED, false))
    val lastFmEnabled: StateFlow<Boolean> = _lastFmEnabled.asStateFlow()

    private val _lastFmPrimaryArtistOnly = MutableStateFlow(prefs.getBoolean(KEY_LASTFM_PRIMARY_ARTIST_ONLY, false))
    val lastFmPrimaryArtistOnly: StateFlow<Boolean> = _lastFmPrimaryArtistOnly.asStateFlow()

    // ── Audio Cache ─────────────────────────────────────────────────────────
    private val _audioCacheLimitBytes = MutableStateFlow(
        prefs.getLong(KEY_AUDIO_CACHE_LIMIT_BYTES, 512L * 1024 * 1024)
    )
    val audioCacheLimitBytes: StateFlow<Long> = _audioCacheLimitBytes.asStateFlow()

    // ── Account privacy ────────────────────────────────────────────────────
    private val _incognitoMode = MutableStateFlow(prefs.getBoolean(KEY_INCOGNITO_MODE, false))
    val incognitoMode: StateFlow<Boolean> = _incognitoMode.asStateFlow()

    /** Library-facing aliases: one source of truth shared by screens and ViewModels. */
    val favoriteSongIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()
    val historySongs: StateFlow<List<Song>> = _listenHistory.asStateFlow()

    private val authStore = AuthStore(context, prefs)
    private val _youtubeAccount = MutableStateFlow(authStore.youtubeAccount)
    val youtubeAccount: StateFlow<YouTubeAccount?> = _youtubeAccount.asStateFlow()
    val activeAccount: StateFlow<YouTubeAccount?> = _youtubeAccount.asStateFlow()
    private val _youtubeAccounts = MutableStateFlow(authStore.youtubeAccounts)
    val youtubeAccounts: StateFlow<List<YouTubeAccount>> = _youtubeAccounts.asStateFlow()
    private val _spotifyConnected = MutableStateFlow(!authStore.spotifyCookie().isNullOrBlank())
    val spotifyConnected: StateFlow<Boolean> = _spotifyConnected.asStateFlow()

    fun saveYouTubeAccount(account: YouTubeAccount) {
        authStore.saveYouTubeAccount(account)
        _youtubeAccount.value = account
        _youtubeAccounts.value = authStore.youtubeAccounts
    }

    fun switchYouTubeAccount(account: YouTubeAccount) {
        authStore.selectYouTubeAccount(account)
        _youtubeAccount.value = account
        _youtubeAccounts.value = authStore.youtubeAccounts
    }

    /** Sets or clears the active account. A null account signs out of every provider session. */
    fun setYouTubeAccount(account: YouTubeAccount?) {
        if (account == null) {
            authStore.clear()
            _youtubeAccount.value = null
            _youtubeAccounts.value = emptyList()
            _spotifyConnected.value = false
        } else {
            saveYouTubeAccount(account)
        }
    }

    fun setIncognitoMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_INCOGNITO_MODE, enabled).apply()
        _incognitoMode.value = enabled
    }

    fun selectChannel(channel: com.musx.player.data.model.AccountChannel) {
        val current = _youtubeAccount.value ?: return
        val updated = current.copy(
            name = channel.name,
            avatarUrl = channel.thumbnailUrl ?: current.avatarUrl,
            pageId = channel.pageId,
            dataSyncId = channel.dataSyncId ?: current.dataSyncId
        )
        saveYouTubeAccount(updated)
    }

    fun updateAccountProfile(name: String, email: String, avatarUrl: String) {
        val current = _youtubeAccount.value ?: return
        val updated = current.copy(
            name = name.ifBlank { current.name },
            email = email.ifBlank { current.email },
            avatarUrl = avatarUrl.ifBlank { current.avatarUrl }
        )
        saveYouTubeAccount(updated)
    }

    fun removeYouTubeAccount(account: YouTubeAccount) {
        authStore.removeYouTubeAccount(account)
        _youtubeAccount.value = authStore.youtubeAccount
        _youtubeAccounts.value = authStore.youtubeAccounts
    }

    /** Sign out of the active account while retaining locally stored account entries for later switching. */
    fun signOutYouTube() {
        authStore.signOutYouTube()
        _youtubeAccount.value = null
    }

    fun activeYouTubeCookie(): String? = _youtubeAccount.value?.cookie
    fun activeYouTubeAccount(): YouTubeAccount? = _youtubeAccount.value
    fun saveSpotifyCookie(cookie: String) {
        authStore.saveSpotifyCookie(cookie)
        com.musx.player.data.spotify.SpotifyToken.invalidate()
        _spotifyConnected.value = true
    }
    fun signOutSpotify() {
        authStore.signOutSpotify()
        com.musx.player.data.spotify.SpotifyToken.invalidate()
        _spotifyConnected.value = false
    }

    // The service and UI hold separate repository instances. Mirror preference
    // edits across them so service-owned playback behavior updates immediately.
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
        when (key) {
            KEY_PAUSE_ON_HEADSET -> _pauseOnHeadsetDisconnect.value = shared.getBoolean(KEY_PAUSE_ON_HEADSET, true)
            KEY_HANDLE_AUDIO_FOCUS -> _handleAudioFocus.value = shared.getBoolean(KEY_HANDLE_AUDIO_FOCUS, true)
            KEY_STOP_ON_TASK_REMOVED -> _stopOnTaskRemoved.value = shared.getBoolean(KEY_STOP_ON_TASK_REMOVED, true)
            KEY_PLAYBACK_SPEED -> _playbackSpeed.value = shared.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.25f, 3f)
            KEY_SKIP_SILENCE -> _skipSilence.value = shared.getBoolean(KEY_SKIP_SILENCE, false)
            KEY_SHUFFLE_ENABLED -> _shuffleEnabled.value = shared.getBoolean(KEY_SHUFFLE_ENABLED, false)
            KEY_REPEAT_MODE -> {
                val name = shared.getString(KEY_REPEAT_MODE, RepeatMode.OFF.name) ?: RepeatMode.OFF.name
                _repeatMode.value = runCatching { RepeatMode.valueOf(name) }.getOrDefault(RepeatMode.OFF)
            }
            KEY_AUDIO_QUALITY -> _audioQuality.value = readAudioQuality()
            KEY_DATA_SAVER -> _dataSaver.value = shared.getBoolean(KEY_DATA_SAVER, false)
            KEY_WIFI_ONLY_STREAMING -> _wifiOnlyStreaming.value = shared.getBoolean(KEY_WIFI_ONLY_STREAMING, false)
            "key_eq_enabled" -> _equalizerEnabled.value = shared.getBoolean("key_eq_enabled", false)
            "key_eq_preset" -> {
                val name = shared.getString("key_eq_preset", com.musx.player.playback.EqualizerPreset.FLAT.name)
                    ?: com.musx.player.playback.EqualizerPreset.FLAT.name
                _equalizerPreset.value = runCatching { com.musx.player.playback.EqualizerPreset.valueOf(name) }
                    .getOrDefault(com.musx.player.playback.EqualizerPreset.FLAT)
            }
            "key_loudness_norm" -> _loudnessNormalization.value = shared.getBoolean("key_loudness_norm", true)
            "key_spatial_audio" -> _spatialAudio.value = shared.getBoolean("key_spatial_audio", false)
            "key_crossfade_sec" -> _crossfadeSeconds.value = shared.getInt("key_crossfade_sec", 0)
            KEY_HIDE_SPEED_DIAL -> _hideSpeedDial.value = shared.getBoolean(KEY_HIDE_SPEED_DIAL, false)
            KEY_HIDE_DAILY_DISCOVER -> _hideDailyDiscover.value = shared.getBoolean(KEY_HIDE_DAILY_DISCOVER, false)
            KEY_HIDE_FORGOTTEN_FAVORITES -> _hideForgottenFavorites.value = shared.getBoolean(KEY_HIDE_FORGOTTEN_FAVORITES, false)
            KEY_HIDE_HOME_VIDEOS -> _hideHomeVideos.value = shared.getBoolean(KEY_HIDE_HOME_VIDEOS, false)
            KEY_HIDE_SIGN_IN_BANNER -> _hideSignInBanner.value = shared.getBoolean(KEY_HIDE_SIGN_IN_BANNER, false)
            KEY_SHOW_SPOTIFY_IN_FEED -> _showSpotifyInFeed.value = shared.getBoolean(KEY_SHOW_SPOTIFY_IN_FEED, false)
            KEY_AUTOPLAY -> _autoplay.value = shared.getBoolean(KEY_AUTOPLAY, true)
            KEY_AUTO_UPDATE_CHECK -> _autoUpdateCheck.value = shared.getBoolean(KEY_AUTO_UPDATE_CHECK, true)
            KEY_LOUDNESS_OFF_SPEAKER -> _loudnessOffOnSpeaker.value = shared.getBoolean(KEY_LOUDNESS_OFF_SPEAKER, false)
            "key_pcm_mode" -> {
                val name = shared.getString("key_pcm_mode", com.musx.player.data.model.OutputPcmMode.PCM_16.name)
                    ?: com.musx.player.data.model.OutputPcmMode.PCM_16.name
                _outputPcmMode.value = runCatching { com.musx.player.data.model.OutputPcmMode.valueOf(name) }
                    .getOrDefault(com.musx.player.data.model.OutputPcmMode.PCM_16)
            }
            KEY_ANIMATED_CANVAS -> {
                val enabled = shared.getBoolean(KEY_ANIMATED_CANVAS, true)
                _animatedCanvas.value = enabled
                com.musx.player.data.canvas.CanvasSettings.canvasEnabled = enabled
            }
            KEY_CANVAS_OVER_CELLULAR -> {
                val allowed = shared.getBoolean(KEY_CANVAS_OVER_CELLULAR, false)
                _canvasOverCellular.value = allowed
                com.musx.player.data.canvas.CanvasSettings.canvasOverCellular = allowed
            }
            KEY_HIDE_VOLUME_BAR -> _hideVolumeBar.value = shared.getBoolean(KEY_HIDE_VOLUME_BAR, false)
            KEY_SHOW_QUALITY_ON_PLAYER -> _showQualityOnPlayer.value = shared.getBoolean(KEY_SHOW_QUALITY_ON_PLAYER, false)
            KEY_DISABLE_NAVBAR_SHRINK -> _disableNavbarShrink.value = shared.getBoolean(KEY_DISABLE_NAVBAR_SHRINK, false)
            KEY_LYRICS_OFFSET_MS -> _lyricsOffsetMs.value = shared.getInt(KEY_LYRICS_OFFSET_MS, 0)
            KEY_SYNCED_LYRICS -> _syncedLyrics.value = shared.getBoolean(KEY_SYNCED_LYRICS, true)
            KEY_FILTER_NON_MUSIC -> _filterNonMusicAudio.value = shared.getBoolean(KEY_FILTER_NON_MUSIC, false)
            KEY_FILTER_AI_CONTENT -> _filterAiContent.value = shared.getBoolean(KEY_FILTER_AI_CONTENT, true)
            KEY_INCOGNITO_MODE -> _incognitoMode.value = shared.getBoolean(KEY_INCOGNITO_MODE, false)
            KEY_SHOW_CACHE_FOLDER -> _showCacheFolder.value = shared.getBoolean(KEY_SHOW_CACHE_FOLDER, false)
            KEY_LISTENBRAINZ_ENABLED -> _listenBrainzEnabled.value = shared.getBoolean(KEY_LISTENBRAINZ_ENABLED, false)
            KEY_LISTENBRAINZ_TOKEN -> _listenBrainzToken.value = shared.getString(KEY_LISTENBRAINZ_TOKEN, "") ?: ""
            KEY_LASTFM_ENABLED -> _lastFmEnabled.value = shared.getBoolean(KEY_LASTFM_ENABLED, false)
            KEY_LASTFM_PRIMARY_ARTIST_ONLY -> _lastFmPrimaryArtistOnly.value = shared.getBoolean(KEY_LASTFM_PRIMARY_ARTIST_ONLY, false)
            KEY_AUDIO_CACHE_LIMIT_BYTES -> _audioCacheLimitBytes.value = shared.getLong(KEY_AUDIO_CACHE_LIMIT_BYTES, 512L * 1024 * 1024)
        }
    }

    init {
        com.musx.player.data.canvas.CanvasSettings.canvasEnabled = _animatedCanvas.value
        com.musx.player.data.canvas.CanvasSettings.canvasOverCellular = _canvasOverCellular.value
        prefs.registerOnSharedPreferenceChangeListener(preferenceListener)
    }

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

    private fun readPlayerStyle(): PlayerStyle {
        val name = prefs.getString(KEY_PLAYER_STYLE, PlayerStyle.MUSX.name) ?: PlayerStyle.MUSX.name
        return runCatching { PlayerStyle.valueOf(name) }.getOrDefault(PlayerStyle.MUSX)
    }

    fun setPlayerStyle(style: PlayerStyle) {
        prefs.edit().putString(KEY_PLAYER_STYLE, style.name).apply()
        _playerStyle.value = style
    }

    private fun readAppIconType(): AppIconType {
        val name = prefs.getString(KEY_APP_ICON_TYPE, AppIconType.DEFAULT.name) ?: AppIconType.DEFAULT.name
        return runCatching { AppIconType.valueOf(name) }.getOrDefault(AppIconType.DEFAULT)
    }

    fun setAppIconType(iconType: AppIconType) {
        prefs.edit().putString(KEY_APP_ICON_TYPE, iconType.name).apply()
        _appIconType.value = iconType
    }

    fun setPlaybackSpeed(speed: Float) {
        val bounded = speed.coerceIn(0.25f, 3f)
        prefs.edit().putFloat(KEY_PLAYBACK_SPEED, bounded).apply()
        _playbackSpeed.value = bounded
    }

    fun setSkipSilence(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SKIP_SILENCE, enabled).apply()
        _skipSilence.value = enabled
    }

    fun setStopOnTaskRemoved(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STOP_ON_TASK_REMOVED, enabled).apply()
        _stopOnTaskRemoved.value = enabled
    }

    fun setShuffleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHUFFLE_ENABLED, enabled).apply()
        _shuffleEnabled.value = enabled
    }

    fun setRepeatMode(mode: RepeatMode) {
        prefs.edit().putString(KEY_REPEAT_MODE, mode.name).apply()
        _repeatMode.value = mode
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

    fun setLiquidGlass(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLASS, enabled).apply()
        _liquidGlass.value = enabled
    }

    fun setHomeAmbientGradient(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HOME_AMBIENT_GRADIENT, enabled).apply()
        _homeAmbientGradient.value = enabled
    }

    private fun readAudioQuality(): AudioQuality = runCatching {
        AudioQuality.valueOf(prefs.getString(KEY_AUDIO_QUALITY, AudioQuality.AUTO.name) ?: AudioQuality.AUTO.name)
    }.getOrDefault(AudioQuality.AUTO)

    fun setAudioQuality(quality: AudioQuality) {
        prefs.edit().putString(KEY_AUDIO_QUALITY, quality.name).apply()
        _audioQuality.value = quality
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("key_eq_enabled", enabled).apply()
        _equalizerEnabled.value = enabled
    }

    fun setEqualizerPreset(preset: com.musx.player.playback.EqualizerPreset) {
        prefs.edit().putString("key_eq_preset", preset.name).apply()
        _equalizerPreset.value = preset
    }

    fun setLoudnessNormalization(enabled: Boolean) {
        prefs.edit().putBoolean("key_loudness_norm", enabled).apply()
        _loudnessNormalization.value = enabled
    }

    fun setSpatialAudio(enabled: Boolean) {
        prefs.edit().putBoolean("key_spatial_audio", enabled).apply()
        _spatialAudio.value = enabled
    }

    fun setCrossfadeSeconds(seconds: Int) {
        prefs.edit().putInt("key_crossfade_sec", seconds).apply()
        _crossfadeSeconds.value = seconds
    }

    fun setOutputPcmMode(mode: com.musx.player.data.model.OutputPcmMode) {
        prefs.edit().putString("key_pcm_mode", mode.name).apply()
        _outputPcmMode.value = mode
    }

    fun setDataSaver(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DATA_SAVER, enabled).apply()
        _dataSaver.value = enabled
    }

    fun setWifiOnlyStreaming(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY_STREAMING, enabled).apply()
        _wifiOnlyStreaming.value = enabled
    }

    fun setHideSpeedDial(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_SPEED_DIAL, hide).apply(); _hideSpeedDial.value = hide }
    fun setHideDailyDiscover(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_DAILY_DISCOVER, hide).apply(); _hideDailyDiscover.value = hide }
    fun setHideForgottenFavorites(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_FORGOTTEN_FAVORITES, hide).apply(); _hideForgottenFavorites.value = hide }
    fun setHideHomeVideos(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_HOME_VIDEOS, hide).apply(); _hideHomeVideos.value = hide }
    fun setHideRecentsShelf(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_RECENTS_SHELF, hide).apply(); _hideRecentsShelf.value = hide }
    fun setHideLiveShelves(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_LIVE_SHELVES, hide).apply(); _hideLiveShelves.value = hide }
    fun setHideGuestQuickPicks(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_GUEST_QUICK_PICKS, hide).apply(); _hideGuestQuickPicks.value = hide }
    fun setHideDuplicateShelves(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_DUPLICATE_SHELVES, hide).apply(); _hideDuplicateShelves.value = hide }
    fun setHideSignInBanner(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_SIGN_IN_BANNER, hide).apply(); _hideSignInBanner.value = hide }
    fun setShowSpotifyInFeed(show: Boolean) { prefs.edit().putBoolean(KEY_SHOW_SPOTIFY_IN_FEED, show).apply(); _showSpotifyInFeed.value = show }
    fun setAutoplay(enabled: Boolean) { prefs.edit().putBoolean(KEY_AUTOPLAY, enabled).apply(); _autoplay.value = enabled }
    fun setAutoUpdateCheck(enabled: Boolean) { prefs.edit().putBoolean(KEY_AUTO_UPDATE_CHECK, enabled).apply(); _autoUpdateCheck.value = enabled }
    fun setLoudnessOffOnSpeaker(off: Boolean) { prefs.edit().putBoolean(KEY_LOUDNESS_OFF_SPEAKER, off).apply(); _loudnessOffOnSpeaker.value = off }
    fun setAnimatedCanvas(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ANIMATED_CANVAS, enabled).apply()
        _animatedCanvas.value = enabled
        com.musx.player.data.canvas.CanvasSettings.canvasEnabled = enabled
    }
    fun setCanvasOverCellular(allowed: Boolean) {
        prefs.edit().putBoolean(KEY_CANVAS_OVER_CELLULAR, allowed).apply()
        _canvasOverCellular.value = allowed
        com.musx.player.data.canvas.CanvasSettings.canvasOverCellular = allowed
    }
    fun setHideVolumeBar(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_VOLUME_BAR, hide).apply(); _hideVolumeBar.value = hide }
    fun setShowQualityOnPlayer(show: Boolean) { prefs.edit().putBoolean(KEY_SHOW_QUALITY_ON_PLAYER, show).apply(); _showQualityOnPlayer.value = show }
    fun setDisableNavbarShrink(disable: Boolean) { prefs.edit().putBoolean(KEY_DISABLE_NAVBAR_SHRINK, disable).apply(); _disableNavbarShrink.value = disable }
    fun setLyricsOffsetMs(offset: Int) { prefs.edit().putInt(KEY_LYRICS_OFFSET_MS, offset).apply(); _lyricsOffsetMs.value = offset }
    fun setSyncedLyrics(enabled: Boolean) { prefs.edit().putBoolean(KEY_SYNCED_LYRICS, enabled).apply(); _syncedLyrics.value = enabled }
    fun setFilterNonMusicAudio(filter: Boolean) { prefs.edit().putBoolean(KEY_FILTER_NON_MUSIC, filter).apply(); _filterNonMusicAudio.value = filter }
    fun setFilterAiContent(filter: Boolean) { prefs.edit().putBoolean(KEY_FILTER_AI_CONTENT, filter).apply(); _filterAiContent.value = filter }
    fun setHideYouTubeUploads(hide: Boolean) { prefs.edit().putBoolean(KEY_HIDE_YOUTUBE_UPLOADS, hide).apply(); _hideYouTubeUploads.value = hide }
    fun setListenBrainzEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_LISTENBRAINZ_ENABLED, enabled).apply(); _listenBrainzEnabled.value = enabled }
    fun setListenBrainzToken(token: String) { prefs.edit().putString(KEY_LISTENBRAINZ_TOKEN, token).apply(); _listenBrainzToken.value = token }
    fun setLastFmEnabled(enabled: Boolean) { prefs.edit().putBoolean(KEY_LASTFM_ENABLED, enabled).apply(); _lastFmEnabled.value = enabled }
    fun setLastFmPrimaryArtistOnly(primaryOnly: Boolean) { prefs.edit().putBoolean(KEY_LASTFM_PRIMARY_ARTIST_ONLY, primaryOnly).apply(); _lastFmPrimaryArtistOnly.value = primaryOnly }

    fun setAudioCacheLimitBytes(bytes: Long) {
        prefs.edit().putLong(KEY_AUDIO_CACHE_LIMIT_BYTES, bytes).apply()
        _audioCacheLimitBytes.value = bytes
    }

    /** Exports only Musx preferences and local collections; no credentials or stream URLs. */
    fun exportBackup(): String {
        val values = JSONObject()
        val keys = listOf(
            KEY_THEME_MODE, KEY_APP_ICON_TYPE, KEY_PLAYER_STYLE,
            KEY_PLAYBACK_SPEED, KEY_SKIP_SILENCE, KEY_STOP_ON_TASK_REMOVED,
            KEY_SHUFFLE_ENABLED, KEY_REPEAT_MODE, KEY_PAUSE_ON_HEADSET,
            KEY_HANDLE_AUDIO_FOCUS, KEY_REDUCE_BLUR, KEY_LIQUID_GLASS, KEY_HOME_AMBIENT_GRADIENT, KEY_AUDIO_QUALITY,
            KEY_DATA_SAVER, KEY_WIFI_ONLY_STREAMING, KEY_SHOW_CACHE_FOLDER, KEY_AUDIO_CACHE_LIMIT_BYTES,
            KEY_HIDE_SPEED_DIAL, KEY_HIDE_DAILY_DISCOVER, KEY_HIDE_FORGOTTEN_FAVORITES,
            KEY_HIDE_HOME_VIDEOS, KEY_HIDE_RECENTS_SHELF, KEY_HIDE_LIVE_SHELVES,
            KEY_HIDE_GUEST_QUICK_PICKS, KEY_HIDE_DUPLICATE_SHELVES, KEY_HIDE_SIGN_IN_BANNER,
            KEY_SHOW_SPOTIFY_IN_FEED,
            KEY_AUTOPLAY, KEY_AUTO_UPDATE_CHECK, KEY_LOUDNESS_OFF_SPEAKER,
            "key_eq_enabled", "key_eq_preset", "key_loudness_norm", "key_spatial_audio", "key_crossfade_sec", "key_pcm_mode",
            KEY_ANIMATED_CANVAS, KEY_CANVAS_OVER_CELLULAR,
            KEY_HIDE_VOLUME_BAR, KEY_SHOW_QUALITY_ON_PLAYER,
            KEY_DISABLE_NAVBAR_SHRINK, KEY_SYNCED_LYRICS,
            KEY_FILTER_NON_MUSIC, KEY_FILTER_AI_CONTENT, KEY_HIDE_YOUTUBE_UPLOADS, KEY_INCOGNITO_MODE,
            KEY_LISTENBRAINZ_ENABLED, KEY_LASTFM_ENABLED, KEY_LASTFM_PRIMARY_ARTIST_ONLY
        )
        keys.forEach { key -> prefs.all[key]?.let { values.put(key, it) } }
        values.put(KEY_RECENT_SEARCHES, JSONArray(_recentSearches.value))
        values.put(KEY_FAVORITE_IDS, JSONArray(_favoriteIds.value.sorted()))
        return JSONObject().put("schemaVersion", 1).put("preferences", values).toString(2)
    }

    /** Restores a versioned Musx backup while ignoring unknown keys for forward compatibility. */
    fun importBackup(contents: String): Boolean = runCatching {
        val root = JSONObject(contents)
        require(root.optInt("schemaVersion", -1) == 1) { "Unsupported backup version" }
        val values = root.getJSONObject("preferences")
        val intKeys = setOf("key_crossfade_sec", KEY_LYRICS_OFFSET_MS)
        val longKeys = setOf(KEY_AUDIO_CACHE_LIMIT_BYTES)
        val allowed = setOf(
            KEY_THEME_MODE, KEY_APP_ICON_TYPE, KEY_PLAYER_STYLE,
            KEY_PLAYBACK_SPEED, KEY_SKIP_SILENCE, KEY_STOP_ON_TASK_REMOVED,
            KEY_SHUFFLE_ENABLED, KEY_REPEAT_MODE, KEY_PAUSE_ON_HEADSET,
            KEY_HANDLE_AUDIO_FOCUS, KEY_REDUCE_BLUR, KEY_LIQUID_GLASS, KEY_HOME_AMBIENT_GRADIENT, KEY_AUDIO_QUALITY,
            KEY_DATA_SAVER, KEY_WIFI_ONLY_STREAMING, KEY_SHOW_CACHE_FOLDER, KEY_AUDIO_CACHE_LIMIT_BYTES,
            KEY_HIDE_SPEED_DIAL, KEY_HIDE_DAILY_DISCOVER, KEY_HIDE_FORGOTTEN_FAVORITES,
            KEY_HIDE_HOME_VIDEOS, KEY_HIDE_RECENTS_SHELF, KEY_HIDE_LIVE_SHELVES,
            KEY_HIDE_GUEST_QUICK_PICKS, KEY_HIDE_DUPLICATE_SHELVES, KEY_HIDE_SIGN_IN_BANNER,
            KEY_SHOW_SPOTIFY_IN_FEED,
            KEY_AUTOPLAY, KEY_AUTO_UPDATE_CHECK, KEY_LOUDNESS_OFF_SPEAKER,
            "key_eq_enabled", "key_eq_preset", "key_loudness_norm", "key_spatial_audio", "key_crossfade_sec", "key_pcm_mode",
            KEY_ANIMATED_CANVAS, KEY_CANVAS_OVER_CELLULAR,
            KEY_HIDE_VOLUME_BAR, KEY_SHOW_QUALITY_ON_PLAYER,
            KEY_DISABLE_NAVBAR_SHRINK, KEY_SYNCED_LYRICS,
            KEY_FILTER_NON_MUSIC, KEY_FILTER_AI_CONTENT, KEY_HIDE_YOUTUBE_UPLOADS, KEY_INCOGNITO_MODE,
            KEY_LISTENBRAINZ_ENABLED, KEY_LASTFM_ENABLED, KEY_LASTFM_PRIMARY_ARTIST_ONLY
        )
        val editor = prefs.edit()
        allowed.forEach { key ->
            if (!values.has(key) || values.isNull(key)) return@forEach
            val value = values.get(key)
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Number -> when (key) {
                    in intKeys -> editor.putInt(key, value.toInt())
                    in longKeys -> editor.putLong(key, value.toLong())
                    else -> editor.putFloat(key, value.toFloat())
                }
            }
        }
        if (values.has(KEY_RECENT_SEARCHES)) {
            val array = values.getJSONArray(KEY_RECENT_SEARCHES)
            editor.putString(KEY_RECENT_SEARCHES, (0 until array.length())
                .mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
                .take(15).joinToString("|||"))
        }
        if (values.has(KEY_FAVORITE_IDS)) {
            val array = values.getJSONArray(KEY_FAVORITE_IDS)
            editor.putStringSet(KEY_FAVORITE_IDS, (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }.toSet())
        }
        require(editor.commit()) { "Could not save the backup" }
        _themeMode.value = readThemeMode()
        _appIconType.value = readAppIconType()
        _playerStyle.value = readPlayerStyle()
        _playbackSpeed.value = prefs.getFloat(KEY_PLAYBACK_SPEED, 1f).coerceIn(0.25f, 3f)
        _skipSilence.value = prefs.getBoolean(KEY_SKIP_SILENCE, false)
        _stopOnTaskRemoved.value = prefs.getBoolean(KEY_STOP_ON_TASK_REMOVED, true)
        _shuffleEnabled.value = prefs.getBoolean(KEY_SHUFFLE_ENABLED, false)
        _repeatMode.value = runCatching { RepeatMode.valueOf(prefs.getString(KEY_REPEAT_MODE, RepeatMode.OFF.name) ?: RepeatMode.OFF.name) }.getOrDefault(RepeatMode.OFF)
        _pauseOnHeadsetDisconnect.value = prefs.getBoolean(KEY_PAUSE_ON_HEADSET, true)
        _handleAudioFocus.value = prefs.getBoolean(KEY_HANDLE_AUDIO_FOCUS, true)
        _reduceBlur.value = prefs.getBoolean(KEY_REDUCE_BLUR, false)
        _liquidGlass.value = prefs.getBoolean(KEY_LIQUID_GLASS, false)
        _homeAmbientGradient.value = prefs.getBoolean(KEY_HOME_AMBIENT_GRADIENT, true)
        _disableNavbarShrink.value = prefs.getBoolean(KEY_DISABLE_NAVBAR_SHRINK, false)
        _hideVolumeBar.value = prefs.getBoolean(KEY_HIDE_VOLUME_BAR, false)
        _showQualityOnPlayer.value = prefs.getBoolean(KEY_SHOW_QUALITY_ON_PLAYER, false)
        _animatedCanvas.value = prefs.getBoolean(KEY_ANIMATED_CANVAS, true)
        _canvasOverCellular.value = prefs.getBoolean(KEY_CANVAS_OVER_CELLULAR, false)
        com.musx.player.data.canvas.CanvasSettings.canvasEnabled = _animatedCanvas.value
        com.musx.player.data.canvas.CanvasSettings.canvasOverCellular = _canvasOverCellular.value
        _hideSpeedDial.value = prefs.getBoolean(KEY_HIDE_SPEED_DIAL, false)
        _hideDailyDiscover.value = prefs.getBoolean(KEY_HIDE_DAILY_DISCOVER, false)
        _hideForgottenFavorites.value = prefs.getBoolean(KEY_HIDE_FORGOTTEN_FAVORITES, false)
        _hideHomeVideos.value = prefs.getBoolean(KEY_HIDE_HOME_VIDEOS, false)
        _hideRecentsShelf.value = prefs.getBoolean(KEY_HIDE_RECENTS_SHELF, false)
        _hideLiveShelves.value = prefs.getBoolean(KEY_HIDE_LIVE_SHELVES, false)
        _hideGuestQuickPicks.value = prefs.getBoolean(KEY_HIDE_GUEST_QUICK_PICKS, false)
        _hideDuplicateShelves.value = prefs.getBoolean(KEY_HIDE_DUPLICATE_SHELVES, false)
        _hideSignInBanner.value = prefs.getBoolean(KEY_HIDE_SIGN_IN_BANNER, false)
        _showSpotifyInFeed.value = prefs.getBoolean(KEY_SHOW_SPOTIFY_IN_FEED, false)
        _audioQuality.value = readAudioQuality()
        _dataSaver.value = prefs.getBoolean(KEY_DATA_SAVER, false)
        _wifiOnlyStreaming.value = prefs.getBoolean(KEY_WIFI_ONLY_STREAMING, false)
        _showCacheFolder.value = prefs.getBoolean(KEY_SHOW_CACHE_FOLDER, false)
        _audioCacheLimitBytes.value = prefs.getLong(KEY_AUDIO_CACHE_LIMIT_BYTES, 512L * 1024 * 1024)
        _autoplay.value = prefs.getBoolean(KEY_AUTOPLAY, true)
        _autoUpdateCheck.value = prefs.getBoolean(KEY_AUTO_UPDATE_CHECK, true)
        _loudnessOffOnSpeaker.value = prefs.getBoolean(KEY_LOUDNESS_OFF_SPEAKER, false)
        _equalizerEnabled.value = prefs.getBoolean("key_eq_enabled", false)
        _equalizerPreset.value = runCatching {
            com.musx.player.playback.EqualizerPreset.valueOf(
                prefs.getString("key_eq_preset", com.musx.player.playback.EqualizerPreset.FLAT.name)
                    ?: com.musx.player.playback.EqualizerPreset.FLAT.name
            )
        }.getOrDefault(com.musx.player.playback.EqualizerPreset.FLAT)
        _loudnessNormalization.value = prefs.getBoolean("key_loudness_norm", true)
        _spatialAudio.value = prefs.getBoolean("key_spatial_audio", false)
        _crossfadeSeconds.value = prefs.getInt("key_crossfade_sec", 0)
        _filterNonMusicAudio.value = prefs.getBoolean(KEY_FILTER_NON_MUSIC, false)
        _filterAiContent.value = prefs.getBoolean(KEY_FILTER_AI_CONTENT, false)
        _hideYouTubeUploads.value = prefs.getBoolean(KEY_HIDE_YOUTUBE_UPLOADS, false)
        _incognitoMode.value = prefs.getBoolean(KEY_INCOGNITO_MODE, false)
        _listenBrainzEnabled.value = prefs.getBoolean(KEY_LISTENBRAINZ_ENABLED, false)
        _lastFmEnabled.value = prefs.getBoolean(KEY_LASTFM_ENABLED, false)
        _lastFmPrimaryArtistOnly.value = prefs.getBoolean(KEY_LASTFM_PRIMARY_ARTIST_ONLY, false)
        _recentSearches.value = readRecentSearches()
        _favoriteIds.value = readFavorites()
    }.isSuccess

    fun addRecentSearch(query: String) {
        if (query.isBlank() || _incognitoMode.value) return
        val current = _recentSearches.value.toMutableList()
        current.remove(query)
        current.add(0, query)
        val limited = current.take(15)
        prefs.edit().putString(KEY_RECENT_SEARCHES, limited.joinToString("|||")).apply()
        _recentSearches.value = limited
    }

    fun removeRecentSearch(query: String) {
        val updated = _recentSearches.value.filterNot { it.equals(query, ignoreCase = true) }
        if (updated.size == _recentSearches.value.size) return
        prefs.edit().putString(KEY_RECENT_SEARCHES, updated.joinToString("|||")).apply()
        _recentSearches.value = updated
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

    fun clearFavorites() {
        prefs.edit().remove(KEY_FAVORITE_IDS).apply()
        _favoriteIds.value = emptySet()
    }

    private fun readFavorites(): Set<String> {
        return prefs.getStringSet(KEY_FAVORITE_IDS, emptySet()) ?: emptySet()
    }

    fun addPlayedSong(song: Song) {
        if (_incognitoMode.value) return
        val current = _listenHistory.value.toMutableList()
        val existingDuration = current.firstOrNull { it.id == song.id || (song.videoId.isNotBlank() && it.videoId == song.videoId) }?.duration ?: 0L
        val songToSave = if (song.duration <= 0L && existingDuration > 0L) song.copy(duration = existingDuration) else song
        current.removeAll { it.id == song.id }
        current.add(0, songToSave)
        val limited = current.take(100)
        _listenHistory.value = limited
        saveListenHistory(limited)

        // Increment play count
        val currentCounts = _playCounts.value.toMutableMap()
        currentCounts[song.id] = (currentCounts[song.id] ?: 0) + 1
        _playCounts.value = currentCounts
        savePlayCounts(currentCounts)

        // Update last played timestamp
        val currentTimestamps = _lastPlayedTimestamps.value.toMutableMap()
        currentTimestamps[song.id] = System.currentTimeMillis()
        _lastPlayedTimestamps.value = currentTimestamps
        saveLastPlayedTimestamps(currentTimestamps)
    }

    fun updateHistorySongDuration(songId: String, durationMs: Long) {
        if (_incognitoMode.value || songId.isBlank() || durationMs <= 0L) return
        val current = _listenHistory.value
        var changed = false
        val updated = current.map { entry ->
            if ((entry.id == songId || entry.videoId == songId) && entry.duration <= 0L) {
                changed = true
                entry.copy(duration = durationMs)
            } else {
                entry
            }
        }
        if (changed) {
            _listenHistory.value = updated
            saveListenHistory(updated)
        }
    }

    fun getPlayCount(songId: String): Int = _playCounts.value[songId] ?: 0

    fun togglePinSpeedDial(id: String): Boolean {
        val current = _pinnedSpeedDial.value.toMutableSet()
        val isNowPinned = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_PINNED_SPEED_DIAL, current).apply()
        _pinnedSpeedDial.value = current
        return isNowPinned
    }

    fun isSpeedDialPinned(id: String): Boolean = _pinnedSpeedDial.value.contains(id)

    fun togglePinPlaylist(id: String): Boolean {
        val current = _pinnedPlaylists.value.toMutableList()
        val isNowPinned = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putString(KEY_PINNED_PLAYLISTS, JSONArray(current).toString()).apply()
        _pinnedPlaylists.value = current
        return isNowPinned
    }

    fun isPlaylistPinned(id: String): Boolean = _pinnedPlaylists.value.contains(id)

    fun isCollectionSaved(id: String): Boolean = _savedCollections.value.contains(id)

    fun toggleSavedCollection(id: String): Boolean {
        val current = _savedCollections.value.toMutableSet()
        val saved = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_SAVED_COLLECTIONS, current).apply()
        _savedCollections.value = current
        return saved
    }

    fun isArtistSubscribed(id: String): Boolean = _subscribedArtists.value.contains(id)

    fun toggleSubscribedArtist(id: String): Boolean {
        val current = _subscribedArtists.value.toMutableSet()
        val subscribed = if (current.contains(id)) {
            current.remove(id)
            false
        } else {
            current.add(id)
            true
        }
        prefs.edit().putStringSet(KEY_SUBSCRIBED_ARTISTS, current).apply()
        _subscribedArtists.value = current
        return subscribed
    }

    fun setLibrarySort(sort: LibrarySort) {
        prefs.edit().putString(KEY_LIBRARY_SORT, sort.name).apply()
        _librarySort.value = sort
    }

    fun setShowCacheFolder(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_CACHE_FOLDER, show).apply()
        _showCacheFolder.value = show
    }

    private fun readPinnedPlaylists(): List<String> {
        val raw = prefs.getString(KEY_PINNED_PLAYLISTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
        }.getOrDefault(emptyList())
    }

    private fun readLibrarySort(): LibrarySort {
        val raw = prefs.getString(KEY_LIBRARY_SORT, null) ?: return LibrarySort.DEFAULT
        return runCatching { LibrarySort.valueOf(raw) }.getOrDefault(LibrarySort.DEFAULT)
    }

    private fun readPlayCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_PLAY_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Int>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = json.optInt(key, 0)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun savePlayCounts(counts: Map<String, Int>) {
        val json = JSONObject()
        counts.entries.sortedByDescending { it.value }.take(200).forEach {
            json.put(it.key, it.value)
        }
        prefs.edit().putString(KEY_PLAY_COUNTS, json.toString()).apply()
    }

    private fun readLastPlayedTimestamps(): Map<String, Long> {
        val raw = prefs.getString(KEY_LAST_PLAYED, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val map = mutableMapOf<String, Long>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = json.optLong(key, 0L)
            }
            map
        }.getOrDefault(emptyMap())
    }

    private fun saveLastPlayedTimestamps(timestamps: Map<String, Long>) {
        val json = JSONObject()
        timestamps.entries.sortedByDescending { it.value }.take(200).forEach {
            json.put(it.key, it.value)
        }
        prefs.edit().putString(KEY_LAST_PLAYED, json.toString()).apply()
    }

    private fun readPinnedSpeedDial(): Set<String> {
        return prefs.getStringSet(KEY_PINNED_SPEED_DIAL, emptySet()) ?: emptySet()
    }

    fun removeHistorySong(songId: String) {
        val updated = _listenHistory.value.filter { it.id != songId }
        _listenHistory.value = updated
        saveListenHistory(updated)
    }

    /** Alias kept for the history and auto-playlist ViewModels. */
    fun removePlayedSong(songId: String) = removeHistorySong(songId)

    fun clearHistory() {
        _listenHistory.value = emptyList()
        _playCounts.value = emptyMap()
        _lastPlayedTimestamps.value = emptyMap()
        prefs.edit()
            .remove(KEY_LISTEN_HISTORY)
            .remove(KEY_PLAY_COUNTS)
            .remove(KEY_LAST_PLAYED)
            .apply()
    }

    private fun saveListenHistory(songs: List<Song>) {
        val array = JSONArray()
        songs.forEach { song ->
            val obj = JSONObject().apply {
                put("id", song.id)
                put("title", song.title)
                put("artist", song.artist)
                put("album", song.album)
                put("duration", song.duration)
                put("artworkUrl", song.artworkUrl ?: "")
                put("videoId", song.videoId)
                put("isOnline", song.isOnline)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_LISTEN_HISTORY, array.toString()).apply()
    }

    private fun readListenHistory(): List<Song> {
        val raw = prefs.getString(KEY_LISTEN_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val list = mutableListOf<Song>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Song(
                        id = obj.getString("id"),
                        title = obj.getString("title"),
                        artist = obj.optString("artist", "Unknown"),
                        album = obj.optString("album", ""),
                        duration = obj.optLong("duration", 0L),
                        artworkUrl = obj.optString("artworkUrl").takeIf { it.isNotBlank() },
                        videoId = obj.optString("videoId", obj.getString("id")),
                        isOnline = obj.optBoolean("isOnline", true)
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }
}
