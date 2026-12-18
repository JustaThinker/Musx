package com.musx.player.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.musx.player.BuildConfig
import com.musx.player.data.model.AppIconType
import com.musx.player.data.model.PlayerStyle
import com.musx.player.data.model.RepeatMode
import com.musx.player.data.model.ThemeMode
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxSettingsDivider
import com.musx.player.ui.component.MusxSettingsGroup
import com.musx.player.ui.component.MusxSettingsNote
import com.musx.player.ui.component.MusxSettingsRadioRow
import com.musx.player.ui.component.MusxSettingsRow
import com.musx.player.ui.component.IosSwitch
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxIconCheck
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxIconSearch
import com.musx.player.ui.component.MusxLiquidWashLayer
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxPageTitle
import com.musx.player.ui.component.MusxSlider
import com.musx.player.ui.component.MusxSlidingPill
import com.musx.player.ui.component.musxCardSurface
import com.musx.player.ui.component.musxDrillInTransition
import com.musx.player.ui.theme.MusxTheme
import androidx.compose.ui.graphics.SolidColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.os.Build
import android.widget.Toast
import com.musx.player.data.model.AudioQuality
import com.musx.player.data.model.YouTubeAccount
import com.musx.player.data.model.isValidYouTubeSessionCookie
import com.musx.player.data.repository.LastFmSession
import com.musx.player.data.repository.YouTubeAuthVerifier
import com.musx.player.data.scrobbling.LastFM
import com.musx.player.data.scrobbling.ListenBrainzManager
import com.musx.player.playback.EqualizerPreset
import com.musx.player.R
import coil3.compose.AsyncImage
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties


enum class SettingsSection(
    val titleRes: Int,
    val descriptionRes: Int,
    val keywords: String
) {
    ACCOUNT(
        R.string.settings_section_account,
        R.string.settings_section_account_description,
        "account profile google youtube spotify connections sign in listenbrainz last.fm librefm scrobble token"
    ),
    APPEARANCE(
        R.string.settings_section_appearance,
        R.string.settings_section_appearance_description,
        "theme font typeface blur appearance navbar bottom bar shrink scroll dark light system player style volume hide quality codec canvas animated cellular app icon launcher"
    ),
    PLAYBACK(
        R.string.settings_section_playback,
        R.string.settings_section_playback_description,
        "audio playback headphones bluetooth pause focus equalizer eq preset spatial audio loudness speaker crossfade quality bitrate autoplay speed silence"
    ),
    HOME_FEED(
        R.string.settings_section_home_feed,
        R.string.settings_section_home_feed_description,
        "home feed recents recently played forgotten favorites speed dial just for you quick picks videos live duplicate shelves podcasts uploaded uploads ai non-music moods sections filter incognito privacy history spotify playlists suggestions"
    ),
    STORAGE(
        R.string.settings_section_storage,
        R.string.settings_section_storage_description,
        "storage cache files backup restore import export data saver wifi streaming smb webdav library"
    ),
    ABOUT(
        R.string.settings_section_about,
        R.string.settings_section_about_description,
        "about version source engine musx notifications system alerts update check release"
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    currentThemeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    currentAppIcon: AppIconType = AppIconType.DEFAULT,
    onOpenAppIcon: () -> Unit = {},
    currentPlayerStyle: PlayerStyle,
    onPlayerStyleChange: (PlayerStyle) -> Unit,
    pauseOnHeadset: Boolean,
    onPauseOnHeadsetChange: (Boolean) -> Unit,
    handleAudioFocus: Boolean,
    onHandleAudioFocusChange: (Boolean) -> Unit,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    skipSilence: Boolean,
    onSkipSilenceChange: (Boolean) -> Unit,
    stopOnTaskRemoved: Boolean,
    onStopOnTaskRemovedChange: (Boolean) -> Unit,
    onStopPlayback: () -> Unit,
    reduceBlur: Boolean,
    onReduceBlurChange: (Boolean) -> Unit,
    liquidGlass: Boolean,
    onLiquidGlassChange: (Boolean) -> Unit,
    homeAmbientGradient: Boolean = true,
    onHomeAmbientGradientChange: (Boolean) -> Unit = {},
    disableNavbarShrink: Boolean = false,
    onDisableNavbarShrinkChange: (Boolean) -> Unit = {},
    hideVolumeBar: Boolean = false,
    onHideVolumeBarChange: (Boolean) -> Unit = {},
    showQualityOnPlayer: Boolean = false,
    onShowQualityOnPlayerChange: (Boolean) -> Unit = {},
    animatedCanvas: Boolean = true,
    onAnimatedCanvasChange: (Boolean) -> Unit = {},
    canvasOverCellular: Boolean = false,
    onCanvasOverCellularChange: (Boolean) -> Unit = {},
    onClearSearchHistory: () -> Unit,
    onClearListeningHistory: () -> Unit = {},
    audioQuality: AudioQuality,
    onAudioQualityChange: (AudioQuality) -> Unit,
    dataSaver: Boolean,
    onDataSaverChange: (Boolean) -> Unit,
    wifiOnlyStreaming: Boolean,
    onWifiOnlyStreamingChange: (Boolean) -> Unit,
    showCacheFolder: Boolean = false,
    onShowCacheFolderChange: (Boolean) -> Unit = {},
    onClearFavorites: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    profilePhotoUrl: String? = null,
    youtubeAccount: YouTubeAccount? = null,
    youtubeAccounts: List<YouTubeAccount> = emptyList(),
    onYouTubeLogin: (YouTubeAccount) -> Unit = {},
    onYouTubeSignOut: () -> Unit = {},
    onYouTubeSwitchAccount: (YouTubeAccount) -> Unit = {},
    onYouTubeRemoveAccount: (YouTubeAccount) -> Unit = {},
    spotifyConnected: Boolean = false,
    onSpotifyConnect: (String) -> Unit = {},
    onSpotifyDisconnect: () -> Unit = {},
    hideHomeVideos: Boolean = false,
    onHideHomeVideosChange: (Boolean) -> Unit = {},
    hideRecentsShelf: Boolean = false,
    onHideRecentsShelfChange: (Boolean) -> Unit = {},
    hideLiveShelves: Boolean = false,
    onHideLiveShelvesChange: (Boolean) -> Unit = {},
    hideGuestQuickPicks: Boolean = false,
    onHideGuestQuickPicksChange: (Boolean) -> Unit = {},
    hideDuplicateShelves: Boolean = false,
    onHideDuplicateShelvesChange: (Boolean) -> Unit = {},
    hideSignInBanner: Boolean = false,
    onHideSignInBannerChange: (Boolean) -> Unit = {},
    showSpotifyInFeed: Boolean = false,
    onShowSpotifyInFeedChange: (Boolean) -> Unit = {},
    equalizerEnabled: Boolean = false,
    onEqualizerEnabledChange: (Boolean) -> Unit = {},
    equalizerPreset: EqualizerPreset = EqualizerPreset.FLAT,
    onEqualizerPresetChange: (EqualizerPreset) -> Unit = {},
    spatialAudio: Boolean = false,
    onSpatialAudioChange: (Boolean) -> Unit = {},
    loudnessNormalization: Boolean = true,
    onLoudnessNormalizationChange: (Boolean) -> Unit = {},
    loudnessOffOnSpeaker: Boolean = false,
    onLoudnessOffOnSpeakerChange: (Boolean) -> Unit = {},
    listenBrainzEnabled: Boolean = false,
    onListenBrainzEnabledChange: (Boolean) -> Unit = {},
    listenBrainzToken: String = "",
    onListenBrainzTokenChange: (String) -> Unit = {},
    lastFmEnabled: Boolean = false,
    onLastFmEnabledChange: (Boolean) -> Unit = {},
    lastFmPrimaryArtistOnly: Boolean = false,
    onLastFmPrimaryArtistOnlyChange: (Boolean) -> Unit = {},
    lastFmSession: LastFmSession? = null,
    onSaveLastFmSession: (LastFmSession) -> Unit = {},
    onSignOutLastFm: () -> Unit = {},
    audioCacheLimitBytes: Long = 512L * 1024 * 1024,
    onAudioCacheLimitBytesChange: (Long) -> Unit = {},
    audioCacheUsedBytes: Long = 0L,
    onClearAudioCache: () -> Unit = {},
    filterNonMusicAudio: Boolean = false,
    onFilterNonMusicAudioChange: (Boolean) -> Unit = {},
    filterAiContent: Boolean = false,
    onFilterAiContentChange: (Boolean) -> Unit = {},
    hideYouTubeUploads: Boolean = false,
    onHideYouTubeUploadsChange: (Boolean) -> Unit = {},
    incognitoMode: Boolean = false,
    onIncognitoModeChange: (Boolean) -> Unit = {},
    autoplay: Boolean = true,
    onAutoplayChange: (Boolean) -> Unit = {},
    crossfadeSeconds: Int = 0,
    onCrossfadeSecondsChange: (Int) -> Unit = {},
    selectedSection: SettingsSection? = null,
    onSectionChange: (SettingsSection?) -> Unit = {},
    handleBack: Boolean = true,
    listState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    sectionListState: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(start = 14.dp, end = 14.dp, top = 20.dp, bottom = 140.dp),
    onOpenRemoteSources: () -> Unit = {},
    isCheckingUpdate: Boolean = false,
    updateStatusMessage: String? = null,
    updateStatusIsError: Boolean = false,
    hasAvailableUpdate: Boolean = false,
    autoUpdateCheck: Boolean = true,
    onAutoUpdateCheckChange: (Boolean) -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    onOpenAvailableUpdate: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    var internalSection by remember { mutableStateOf<SettingsSection?>(null) }
    val effectiveSection = selectedSection ?: internalSection

    LaunchedEffect(selectedSection) {
        if (selectedSection == null) {
            internalSection = null
        }
    }

    var savedLandingIndex by rememberSaveable { mutableIntStateOf(0) }
    var savedLandingOffset by rememberSaveable { mutableIntStateOf(0) }

    val updateSection: (SettingsSection?) -> Unit = { section ->
        if (section != null && effectiveSection == null) {
            savedLandingIndex = listState.firstVisibleItemIndex
            savedLandingOffset = listState.firstVisibleItemScrollOffset
        }
        internalSection = section
        onSectionChange(section)
    }

    if (effectiveSection == null) {
        LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
            savedLandingIndex = listState.firstVisibleItemIndex
            savedLandingOffset = listState.firstVisibleItemScrollOffset
        }
    }

    LaunchedEffect(effectiveSection) {
        if (effectiveSection != null) {
            sectionListState.scrollToItem(0, 0)
        } else if (savedLandingIndex > 0 || savedLandingOffset > 0) {
            if (listState.firstVisibleItemIndex != savedLandingIndex || listState.firstVisibleItemScrollOffset != savedLandingOffset) {
                listState.scrollToItem(savedLandingIndex, savedLandingOffset)
            }
        }
    }

    var settingsQuery by remember { mutableStateOf("") }
    var showYouTubeLogin by remember { mutableStateOf(false) }
    var showAccountPicker by remember { mutableStateOf(false) }
    var showSignOutConfirmation by remember { mutableStateOf(false) }
    var showSpotifyLogin by remember { mutableStateOf(false) }
    var switchYouTubeProfile by remember { mutableStateOf(false) }
    var showManualYouTubeLogin by remember { mutableStateOf(false) }
    var manualYouTubeCookie by remember { mutableStateOf("") }
    var manualYouTubeName by remember { mutableStateOf("") }

    val isAnySettingsDialogActive = showYouTubeLogin ||
            showAccountPicker ||
            showSignOutConfirmation ||
            showSpotifyLogin ||
            showManualYouTubeLogin

    BackHandler(enabled = handleBack && effectiveSection != null && !isAnySettingsDialogActive) { updateSection(null) }
    BackHandler(enabled = handleBack && effectiveSection == null && !isAnySettingsDialogActive && onBack != null) { onBack?.invoke() }

    val layoutDirection = LocalLayoutDirection.current
    val rawStart = contentPadding.calculateStartPadding(layoutDirection)
    val rawEnd = contentPadding.calculateEndPadding(layoutDirection)
    val startPadding = if (rawStart > 0.dp) rawStart else 16.dp
    val endPadding = if (rawEnd > 0.dp) rawEnd else 16.dp

    MusxLiquidWashLayer(
        washColor = Color.Transparent,
        isDark = MusxTheme.colors.isDark,
        listState = if (effectiveSection == null) listState else sectionListState,
        modifier = modifier,
    ) {
    AnimatedContent(
        targetState = effectiveSection,
        transitionSpec = { musxDrillInTransition(forward = targetState != null) },
        label = "settingsSectionTransition",
        modifier = Modifier.fillMaxSize(),
    ) { activeSection ->
        if (activeSection == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
            if (onBack != null) {
                MusxOverlayHeader(
                    title = stringResource(R.string.action_settings),
                    onBack = onBack,
                    nav = MusxHeaderNav.BACK,
                    inset = startPadding,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 6.dp, bottom = 4.dp),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = startPadding,
                    end = endPadding,
                    top = if (onBack != null) 8.dp else contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp }
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (onBack == null) {
                    item(key = "settings_header") {
                        MusxPageTitle(
                            title = stringResource(R.string.action_settings),
                            inset = 0.dp,
                        )
                    }
                }

                item(key = "settings_search") {
                    com.musx.player.ui.component.MusxSearchField(
                        query = settingsQuery,
                        onQueryChange = { settingsQuery = it },
                        placeholder = stringResource(R.string.settings_search_hint),
                        cornerRadius = 12.dp,
                        containerColor = MusxTheme.colors.surface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                item(key = "settings_landing") {
                    SettingsLanding(
                        query = settingsQuery,
                        account = youtubeAccount,
                        onOpenSection = { updateSection(it) }
                    )
                }
            }
        }
    } else if (activeSection == SettingsSection.ABOUT) {
        AboutScreen(
            onBack = { updateSection(null) },
            title = stringResource(R.string.settings_section_about),
            contentPadding = contentPadding,
            isCheckingUpdate = isCheckingUpdate,
            updateStatusMessage = updateStatusMessage,
            updateStatusIsError = updateStatusIsError,
            hasAvailableUpdate = hasAvailableUpdate,
            autoUpdateCheck = autoUpdateCheck,
            onAutoUpdateCheckChange = onAutoUpdateCheckChange,
            onCheckUpdate = onCheckUpdate,
            onOpenAvailableUpdate = onOpenAvailableUpdate,
            appIconType = currentAppIcon,
        )
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
        ) {
            MusxOverlayHeader(
                title = stringResource(activeSection.titleRes),
                onBack = { updateSection(null) },
                nav = MusxHeaderNav.BACK,
                inset = startPadding,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 6.dp, bottom = 4.dp),
            )

            LazyColumn(
                state = sectionListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = startPadding,
                    end = endPadding,
                    top = 8.dp,
                    bottom = contentPadding.calculateBottomPadding().let { if (it > 0.dp) it else 32.dp }
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

            // =========================================================================
            // 1. HUB CATEGORY: ACCOUNT & SERVICES
            // =========================================================================
            if (activeSection == SettingsSection.ACCOUNT) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusxSettingsGroup(title = stringResource(R.string.settings_account_group)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            SettingsProfileAvatar(profilePhotoUrl = youtubeAccount?.avatarUrl?.takeIf(String::isNotBlank) ?: profilePhotoUrl, size = 48.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    text = youtubeAccount?.name.takeIf { !it.isNullOrBlank() } ?: stringResource(R.string.action_sign_in),
                                    style = MusxTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = MusxTheme.colors.textPrimary)
                                )
                                BasicText(
                                    text = stringResource(if (youtubeAccount != null) R.string.account_youtube_logged_in else R.string.settings_youtube_login),
                                    style = MusxTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp, color = MusxTheme.colors.textSecondary)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (youtubeAccount == null) {
                            BasicText(stringResource(R.string.settings_sign_in_description), style = MusxTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp, color = MusxTheme.colors.textSecondary))
                            Spacer(Modifier.height(14.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MusxButton(text = stringResource(R.string.youtube_sign_in_with_youtube), onClick = { showYouTubeLogin = true }, variant = MusxButtonVariant.FILLED)
                                if (youtubeAccounts.isNotEmpty()) MusxButton(text = stringResource(R.string.account_switch), onClick = { showAccountPicker = true }, variant = MusxButtonVariant.CONTAINER)
                                MusxButton(text = stringResource(R.string.settings_connect_account_cookie), onClick = { showManualYouTubeLogin = true }, variant = MusxButtonVariant.CONTAINER)
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MusxButton(text = stringResource(R.string.action_sign_out), onClick = { showSignOutConfirmation = true }, variant = MusxButtonVariant.CONTAINER)
                                if (youtubeAccounts.size > 1) MusxButton(text = stringResource(R.string.account_switch), onClick = { showAccountPicker = true }, variant = MusxButtonVariant.CONTAINER)
                                MusxButton(text = stringResource(R.string.account_switch_profile), onClick = { switchYouTubeProfile = true; showYouTubeLogin = true }, variant = MusxButtonVariant.CONTAINER)
                                MusxButton(text = stringResource(R.string.account_add), onClick = { showYouTubeLogin = true }, variant = MusxButtonVariant.CONTAINER)
                            }
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_connections)) {
                        MusxSettingsRow(stringResource(R.string.settings_youtube_login), stringResource(if (youtubeAccount == null) R.string.settings_youtube_session_description else R.string.settings_youtube_signed_in, youtubeAccount?.email?.takeIf(String::isNotBlank)?.let { " as $it" }.orEmpty())) {
                            Box(
                                modifier = Modifier
                                    .clip(ContinuousCornerShape(50))
                                    .background(MusxTheme.colors.surfaceElevated)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                BasicText(
                                    text = stringResource(if (youtubeAccount == null) R.string.settings_guest else R.string.settings_connected),
                                    style = MusxTheme.typography.labelSmall.copy(
                                        color = if (youtubeAccount == null) MusxTheme.colors.textSecondary else MusxTheme.colors.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                    )
                                )
                            }
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_spotify), stringResource(if (spotifyConnected) R.string.settings_spotify_connected else R.string.settings_spotify_sign_in)) {
                            MusxButton(
                                text = stringResource(if (spotifyConnected) R.string.action_disconnect else R.string.action_connect),
                                onClick = { if (spotifyConnected) onSpotifyDisconnect() else showSpotifyLogin = true },
                                variant = MusxButtonVariant.CONTAINER,
                            )
                        }
                    }

                    // ListenBrainz Scrobbling
                    var verifyingToken by remember { mutableStateOf(false) }
                    var verifyStatusText by remember { mutableStateOf<String?>(null) }
                    MusxSettingsGroup(title = stringResource(R.string.settings_listenbrainz)) {
                        MusxSettingsRow(stringResource(R.string.settings_submit_listenbrainz), stringResource(R.string.settings_submit_listenbrainz_description)) {
                            IosSwitch(checked = listenBrainzEnabled, onCheckedChange = onListenBrainzEnabledChange)
                        }
                        if (listenBrainzEnabled) {
                            MusxSettingsDivider()
                            BasicText(stringResource(R.string.settings_user_token), style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary))
                            Spacer(Modifier.height(6.dp))
                            BasicTextField(
                                value = listenBrainzToken,
                                onValueChange = {
                                    verifyStatusText = null
                                    onListenBrainzTokenChange(it)
                                },
                                singleLine = true,
                                cursorBrush = SolidColor(MusxTheme.colors.textPrimary),
                                textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                                modifier = Modifier.fillMaxWidth()
                                    .background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(8.dp))
                                    .padding(10.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MusxButton(
                                    text = if (verifyingToken) "Checking…" else stringResource(R.string.settings_listenbrainz_verify),
                                    onClick = {
                                        if (!verifyingToken) {
                                            verifyingToken = true
                                            verifyStatusText = null
                                            coroutineScope.launch {
                                                val result = ListenBrainzManager.validateToken(listenBrainzToken)
                                                verifyingToken = false
                                                verifyStatusText = result.fold(
                                                    onSuccess = { user -> "Verified as $user" },
                                                    onFailure = { err -> err.message ?: "Verification failed" }
                                                )
                                            }
                                        }
                                    },
                                    variant = MusxButtonVariant.CONTAINER
                                )
                                verifyStatusText?.let { status ->
                                    BasicText(
                                        text = status,
                                        style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(start = 10.dp)
                                    )
                                }
                            }
                            if (incognitoMode) {
                                Spacer(Modifier.height(8.dp))
                                BasicText(
                                    text = "Incognito Mode is active — scrobbling is paused.",
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary)
                                )
                            }
                        }
                    }

                    // Last.fm / Libre.fm Scrobbling
                    var lastFmEndpoint by remember(lastFmSession?.endpoint) {
                        mutableStateOf(lastFmSession?.endpoint?.ifBlank { LastFM.DEFAULT_API_ENDPOINT } ?: LastFM.DEFAULT_API_ENDPOINT)
                    }
                    var lastFmApiKey by remember(lastFmSession?.apiKey) {
                        mutableStateOf(lastFmSession?.apiKey?.ifBlank { BuildConfig.LASTFM_API_KEY } ?: BuildConfig.LASTFM_API_KEY)
                    }
                    var lastFmApiSecret by remember(lastFmSession?.apiSecret) {
                        mutableStateOf(lastFmSession?.apiSecret?.ifBlank { BuildConfig.LASTFM_API_SECRET } ?: BuildConfig.LASTFM_API_SECRET)
                    }
                    var lastFmUsernameInput by remember { mutableStateOf("") }
                    var lastFmPasswordInput by remember { mutableStateOf("") }
                    var lastFmPendingToken by remember { mutableStateOf<String?>(null) }
                    var lastFmBusy by remember { mutableStateOf(false) }
                    var lastFmStatusText by remember { mutableStateOf<String?>(null) }

                    MusxSettingsGroup(title = stringResource(R.string.settings_lastfm)) {
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_submit_lastfm),
                            subtitle = stringResource(R.string.settings_submit_lastfm_description),
                        ) {
                            IosSwitch(checked = lastFmEnabled, onCheckedChange = onLastFmEnabledChange)
                        }
                        if (lastFmEnabled) {
                            MusxSettingsDivider()
                            if (lastFmSession?.isSignedIn == true) {
                                val serviceLabel = if (lastFmSession.endpoint == LastFM.LIBREFM_API_ENDPOINT) "Libre.fm" else "Last.fm"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(
                                            text = "Connected as ${lastFmSession.username.ifBlank { serviceLabel }}",
                                            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary, fontWeight = FontWeight.Medium),
                                        )
                                        BasicText(
                                            text = "$serviceLabel session active",
                                            style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
                                        )
                                    }
                                    MusxButton(
                                        text = stringResource(R.string.action_disconnect),
                                        onClick = {
                                            lastFmPendingToken = null
                                            lastFmStatusText = null
                                            onSignOutLastFm()
                                        },
                                        variant = MusxButtonVariant.CONTAINER,
                                    )
                                }
                                MusxSettingsDivider()
                                MusxSettingsRow(
                                    title = stringResource(R.string.settings_scrobble_primary_artist),
                                    subtitle = stringResource(R.string.settings_scrobble_primary_artist_description),
                                ) {
                                    IosSwitch(checked = lastFmPrimaryArtistOnly, onCheckedChange = onLastFmPrimaryArtistOnlyChange)
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        LastFM.DEFAULT_API_ENDPOINT to "Last.fm",
                                        LastFM.LIBREFM_API_ENDPOINT to "Libre.fm",
                                    ).forEach { (url, label) ->
                                        val selected = lastFmEndpoint == url
                                        Surface(
                                            onClick = {
                                                lastFmEndpoint = url
                                                lastFmPendingToken = null
                                                lastFmStatusText = null
                                            },
                                            shape = ContinuousCornerShape(10.dp),
                                            color = if (selected) MusxTheme.colors.accent else MusxTheme.colors.surfaceElevated,
                                        ) {
                                            BasicText(
                                                text = label,
                                                style = MusxTheme.typography.labelLarge.copy(
                                                    color = if (selected) MusxTheme.colors.onAccent else MusxTheme.colors.textPrimary,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            )
                                        }
                                    }
                                }

                                if (BuildConfig.LASTFM_API_KEY.isBlank() || BuildConfig.LASTFM_API_SECRET.isBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    BasicText(
                                        text = "API Credentials (from last.fm/api/account/create)",
                                        style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    BasicTextField(
                                        value = lastFmApiKey,
                                        onValueChange = { lastFmApiKey = it; lastFmStatusText = null },
                                        singleLine = true,
                                        cursorBrush = SolidColor(MusxTheme.colors.textPrimary),
                                        textStyle = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                                        decorationBox = { inner ->
                                            if (lastFmApiKey.isEmpty()) {
                                                BasicText("API Key", style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textTertiary))
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                            .background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(8.dp))
                                            .padding(10.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    BasicTextField(
                                        value = lastFmApiSecret,
                                        onValueChange = { lastFmApiSecret = it; lastFmStatusText = null },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        cursorBrush = SolidColor(MusxTheme.colors.textPrimary),
                                        textStyle = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary),
                                        decorationBox = { inner ->
                                            if (lastFmApiSecret.isEmpty()) {
                                                BasicText("API Secret", style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textTertiary))
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                            .background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(8.dp))
                                            .padding(10.dp),
                                    )
                                }

                                Spacer(Modifier.height(10.dp))
                                BasicTextField(
                                    value = lastFmUsernameInput,
                                    onValueChange = { lastFmUsernameInput = it; lastFmStatusText = null },
                                    singleLine = true,
                                    cursorBrush = SolidColor(MusxTheme.colors.textPrimary),
                                    textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                                    decorationBox = { inner ->
                                        if (lastFmUsernameInput.isEmpty()) {
                                            BasicText("Username", style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary))
                                        }
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                        .background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(8.dp))
                                        .padding(10.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                BasicTextField(
                                    value = lastFmPasswordInput,
                                    onValueChange = { lastFmPasswordInput = it; lastFmStatusText = null },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    cursorBrush = SolidColor(MusxTheme.colors.textPrimary),
                                    textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                                    decorationBox = { inner ->
                                        if (lastFmPasswordInput.isEmpty()) {
                                            BasicText("Password (for direct sign-in)", style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary))
                                        }
                                        inner()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                        .background(MusxTheme.colors.surfaceElevated, ContinuousCornerShape(8.dp))
                                        .padding(10.dp),
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    MusxButton(
                                        text = if (lastFmBusy) "Signing in…" else stringResource(R.string.action_sign_in),
                                        onClick = {
                                            val key = lastFmApiKey.trim()
                                            val secret = lastFmApiSecret.trim()
                                            val user = lastFmUsernameInput.trim()
                                            val pass = lastFmPasswordInput
                                            if (key.isBlank() || secret.isBlank()) {
                                                lastFmStatusText = "Enter API Key and Secret first"
                                                return@MusxButton
                                            }
                                            if (user.isBlank() || pass.isBlank()) {
                                                lastFmStatusText = "Enter username and password, or use Browser"
                                                return@MusxButton
                                            }
                                            if (!lastFmBusy) {
                                                lastFmBusy = true
                                                lastFmStatusText = null
                                                coroutineScope.launch {
                                                    runCatching {
                                                        LastFM.configure(lastFmEndpoint, key, secret, null)
                                                        LastFM.getMobileSession(user, pass).getOrThrow()
                                                    }.onSuccess { auth ->
                                                        lastFmPasswordInput = ""
                                                        lastFmPendingToken = null
                                                        onSaveLastFmSession(
                                                            LastFmSession(
                                                                endpoint = lastFmEndpoint,
                                                                apiKey = key,
                                                                apiSecret = secret,
                                                                sessionKey = auth.session.key,
                                                                username = auth.session.name.ifBlank { user },
                                                            )
                                                        )
                                                        lastFmStatusText = "Connected as ${auth.session.name}"
                                                    }.onFailure { err ->
                                                        lastFmStatusText = err.message ?: "Last.fm sign-in failed"
                                                    }
                                                    lastFmBusy = false
                                                }
                                            }
                                        },
                                        variant = MusxButtonVariant.FILLED,
                                    )
                                    MusxButton(
                                        text = if (lastFmPendingToken == null) "Browser" else "Complete Auth",
                                        onClick = {
                                            val key = lastFmApiKey.trim()
                                            val secret = lastFmApiSecret.trim()
                                            if (key.isBlank() || secret.isBlank()) {
                                                lastFmStatusText = "Enter API Key and Secret first"
                                                return@MusxButton
                                            }
                                            if (!lastFmBusy) {
                                                lastFmBusy = true
                                                lastFmStatusText = null
                                                coroutineScope.launch {
                                                    val token = lastFmPendingToken
                                                    if (token == null) {
                                                        runCatching {
                                                            LastFM.configure(lastFmEndpoint, key, secret, null)
                                                            LastFM.getToken().getOrThrow().token
                                                        }.onSuccess { newToken ->
                                                            lastFmPendingToken = newToken
                                                            runCatching { uriHandler.openUri(LastFM.getAuthUrl(newToken)) }
                                                            lastFmStatusText = "Approve in browser, then tap Complete Auth"
                                                        }.onFailure { err ->
                                                            lastFmStatusText = err.message ?: "Failed to start browser auth"
                                                        }
                                                    } else {
                                                        runCatching {
                                                            LastFM.configure(lastFmEndpoint, key, secret, null)
                                                            LastFM.getSession(token).getOrThrow()
                                                        }.onSuccess { auth ->
                                                            lastFmPendingToken = null
                                                            onSaveLastFmSession(
                                                                LastFmSession(
                                                                    endpoint = lastFmEndpoint,
                                                                    apiKey = key,
                                                                    apiSecret = secret,
                                                                    sessionKey = auth.session.key,
                                                                    username = auth.session.name,
                                                                )
                                                            )
                                                            lastFmStatusText = "Connected as ${auth.session.name}"
                                                        }.onFailure { err ->
                                                            lastFmStatusText = err.message ?: "Approval not completed yet"
                                                        }
                                                    }
                                                    lastFmBusy = false
                                                }
                                            }
                                        },
                                        variant = MusxButtonVariant.CONTAINER,
                                    )
                                }
                            }
                            lastFmStatusText?.let { status ->
                                Spacer(Modifier.height(8.dp))
                                BasicText(
                                    text = status,
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
                                )
                            }
                            if (incognitoMode) {
                                Spacer(Modifier.height(8.dp))
                                BasicText(
                                    text = "Incognito Mode is active — scrobbling is paused.",
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary)
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 2. HUB CATEGORY: APPEARANCE & INTERFACE
            // =========================================================================
            if (activeSection == SettingsSection.APPEARANCE) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusxSettingsGroup(title = stringResource(R.string.settings_appearance_theme)) {
                        // Theme Mode Selector
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicText(
                                text = stringResource(R.string.settings_theme),
                                style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                            )

                            MusxSlidingPill(
                                options = ThemeMode.values().toList(),
                                selected = currentThemeMode,
                                labelOf = { it.displayName },
                                onSelect = onThemeModeChange,
                                fillWidth = true,
                                useGlass = false,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    MusxSettingsGroup(title = "App Icon") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(ContinuousCornerShape(8.dp))
                                .clickable { onOpenAppIcon() }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIconPreview(iconType = currentAppIcon, size = 36.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                BasicText(
                                    text = "App Icon",
                                    style = MusxTheme.typography.rowTitle.copy(color = MusxTheme.colors.textPrimary),
                                )
                                BasicText(
                                    text = "${currentAppIcon.title} · Choose your launcher icon",
                                    style = MusxTheme.typography.bodySmall.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 16.sp,
                                        color = MusxTheme.colors.textSecondary,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MusxTheme.colors.textTertiary,
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(20.dp),
                            )
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_player_style)) {
                        PlayerStyle.values().forEachIndexed { index, style ->
                            MusxSettingsRadioRow(
                                title = style.displayName,
                                subtitle = style.description,
                                selected = currentPlayerStyle == style,
                                onClick = { onPlayerStyleChange(style) },
                            )
                            if (index < PlayerStyle.values().lastIndex) {
                                MusxSettingsDivider()
                            }
                        }
                    }

                    MusxSettingsGroup(title = "Glass & Effects") {
                        MusxSettingsRadioRow(
                            title = stringResource(R.string.settings_glass_haze_title),
                            subtitle = stringResource(R.string.settings_glass_haze_description),
                            selected = !liquidGlass,
                            onClick = { onLiquidGlassChange(false) },
                        )

                        MusxSettingsDivider()

                        MusxSettingsRadioRow(
                            title = stringResource(R.string.settings_liquid_glass_title),
                            subtitle = stringResource(R.string.settings_liquid_glass_description),
                            selected = liquidGlass,
                            onClick = { onLiquidGlassChange(true) },
                        )

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_reduce_blur_title),
                            subtitle = stringResource(R.string.settings_reduce_blur_description)
                        ) {
                            IosSwitch(checked = reduceBlur, onCheckedChange = onReduceBlurChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_home_ambient_gradient_title),
                            subtitle = stringResource(R.string.settings_home_ambient_gradient_description)
                        ) {
                            IosSwitch(checked = homeAmbientGradient, onCheckedChange = onHomeAmbientGradientChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_disable_navbar_shrinking_title),
                            subtitle = stringResource(R.string.settings_disable_navbar_shrinking_description)
                        ) {
                            IosSwitch(checked = disableNavbarShrink, onCheckedChange = onDisableNavbarShrinkChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = "Hide Volume Slider",
                            subtitle = "Hide the volume bar in the Modern player"
                        ) {
                            IosSwitch(checked = hideVolumeBar, onCheckedChange = onHideVolumeBarChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = "Show Song Quality on Player",
                            subtitle = "Display codec and bitrate badge on Now Playing"
                        ) {
                            IosSwitch(checked = showQualityOnPlayer, onCheckedChange = onShowQualityOnPlayerChange)
                        }
                    }

                    MusxSettingsGroup(title = "Artwork & Canvas") {
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_animated_canvas),
                            subtitle = stringResource(R.string.settings_animated_canvas_description)
                        ) {
                            IosSwitch(checked = animatedCanvas, onCheckedChange = onAnimatedCanvasChange)
                        }
                        if (animatedCanvas) {
                            MusxSettingsDivider()
                            MusxSettingsRow(
                                title = stringResource(R.string.settings_canvas_cellular),
                                subtitle = stringResource(R.string.settings_canvas_cellular_description)
                            ) {
                                IosSwitch(checked = canvasOverCellular, onCheckedChange = onCanvasOverCellularChange)
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // 3. HUB CATEGORY: AUDIO & PLAYBACK
            // =========================================================================
            if (activeSection == SettingsSection.PLAYBACK) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusxSettingsGroup(title = stringResource(R.string.settings_audio_quality)) {
                        MusxSettingsNote(
                            text = stringResource(if (dataSaver) R.string.settings_data_saver_overrides_quality else R.string.settings_quality_limit_description),
                        )
                        MusxSettingsDivider()
                        AudioQuality.values().forEachIndexed { index, quality ->
                            MusxSettingsRadioRow(
                                title = quality.title,
                                subtitle = quality.description,
                                selected = audioQuality == quality,
                                onClick = { onAudioQualityChange(quality) },
                            )
                            if (index < AudioQuality.values().lastIndex) {
                                MusxSettingsDivider()
                            }
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_equalizer)) {
                        MusxSettingsRow(stringResource(R.string.settings_enable_equalizer), stringResource(R.string.settings_enable_equalizer_description)) {
                            IosSwitch(checked = equalizerEnabled, onCheckedChange = onEqualizerEnabledChange)
                        }
                        if (equalizerEnabled) {
                            MusxSettingsDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicText(
                                    text = stringResource(R.string.settings_eq_preset),
                                    style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary)
                                )
                                BasicText(
                                    text = equalizerPreset.displayName,
                                    style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EqualizerPreset.ALL.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                                    val selected = equalizerPreset == preset
                                    Box(
                                        modifier = Modifier
                                            .clip(ContinuousCornerShape(10.dp))
                                            .background(if (selected) MusxTheme.colors.accent else MusxTheme.colors.surfaceElevated)
                                            .clickable { onEqualizerPresetChange(preset) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        BasicText(
                                            text = preset.displayName,
                                            style = MusxTheme.typography.labelSmall.copy(
                                                color = if (selected) MusxTheme.colors.onAccent else MusxTheme.colors.textPrimary,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_open_system_eq),
                            subtitle = stringResource(R.string.settings_open_system_eq_description)
                        ) {
                            MusxButton(
                                text = "Open",
                                onClick = {
                                    val eqIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                                        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                                        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                                    }
                                    val resolved = context.packageManager.resolveActivity(eqIntent, 0)
                                    if (resolved != null) {
                                        runCatching { context.startActivity(eqIntent) }
                                    } else {
                                        Toast.makeText(context, "No system equalizer found — use Musx EQ presets above", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                variant = MusxButtonVariant.CONTAINER
                            )
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_spatial_dynamics)) {
                        MusxSettingsRow(stringResource(R.string.settings_spatial_audio), stringResource(R.string.settings_spatial_audio_description)) {
                            IosSwitch(checked = spatialAudio, onCheckedChange = onSpatialAudioChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_loudness_normalization), stringResource(R.string.settings_loudness_normalization_description)) {
                            IosSwitch(checked = loudnessNormalization, onCheckedChange = onLoudnessNormalizationChange)
                        }
                        if (loudnessNormalization) {
                            MusxSettingsDivider()
                            MusxSettingsRow(stringResource(R.string.settings_disable_loudness_speaker), stringResource(R.string.settings_disable_loudness_speaker_description)) {
                                IosSwitch(checked = loudnessOffOnSpeaker, onCheckedChange = onLoudnessOffOnSpeakerChange)
                            }
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_audio_playback)) {
                        // Autoplay toggle
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_autoplay_title),
                            subtitle = stringResource(R.string.settings_autoplay_description)
                        ) {
                            IosSwitch(checked = autoplay, onCheckedChange = onAutoplayChange)
                        }

                        MusxSettingsDivider()

                        // Crossfade Slider (0 to 12s)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                BasicText(stringResource(R.string.settings_crossfade_title), style = MusxTheme.typography.rowTitle.copy(color = MusxTheme.colors.textPrimary))
                                BasicText(if (crossfadeSeconds > 0) "${crossfadeSeconds}s" else stringResource(R.string.player_option_off), style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary))
                            }
                            MusxSlider(
                                value = (crossfadeSeconds / 12f).coerceIn(0f, 1f),
                                onValueChange = { onCrossfadeSecondsChange((it * 12).toInt()) },
                                onValueChangeFinished = {}
                            )
                            BasicText(
                                stringResource(R.string.settings_crossfade_description),
                                style = MusxTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    color = MusxTheme.colors.textSecondary,
                                )
                            )
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_pause_on_disconnect),
                            subtitle = stringResource(R.string.settings_pause_on_disconnect_description)
                        ) {
                            IosSwitch(checked = pauseOnHeadset, onCheckedChange = onPauseOnHeadsetChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_handle_audio_focus),
                            subtitle = stringResource(R.string.settings_handle_audio_focus_description)
                        ) {
                            IosSwitch(checked = handleAudioFocus, onCheckedChange = onHandleAudioFocusChange)
                        }

                        MusxSettingsDivider()

                        // Playback Speed Slider
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                BasicText(stringResource(R.string.settings_playback_speed), style = MusxTheme.typography.rowTitle.copy(color = MusxTheme.colors.textPrimary))
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (kotlin.math.abs(playbackSpeed - 1f) > 0.01f) {
                                        BasicText(
                                            text = "Reset",
                                            style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary),
                                            modifier = Modifier
                                                .clip(ContinuousCornerShape(6.dp))
                                                .background(MusxTheme.colors.surfaceElevated)
                                                .clickable { onPlaybackSpeedChange(1f) }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    BasicText("${"%.2f".format(playbackSpeed)}×", style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary))
                                }
                            }
                            MusxSlider(
                                value = ((playbackSpeed - MIN_PLAYBACK_SPEED) / (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)).coerceIn(0f, 1f),
                                onValueChange = {
                                    val stepped = kotlin.math.round((MIN_PLAYBACK_SPEED + it * (MAX_PLAYBACK_SPEED - MIN_PLAYBACK_SPEED)) * 20f) / 20f
                                    onPlaybackSpeedChange(stepped.coerceIn(MIN_PLAYBACK_SPEED, MAX_PLAYBACK_SPEED))
                                },
                                onValueChangeFinished = {}
                            )
                            BasicText(
                                stringResource(R.string.settings_playback_speed_range),
                                style = MusxTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    color = MusxTheme.colors.textSecondary,
                                )
                            )
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(title = stringResource(R.string.settings_skip_silence), subtitle = stringResource(R.string.settings_skip_silence_description)) {
                            IosSwitch(checked = skipSilence, onCheckedChange = onSkipSilenceChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(title = stringResource(R.string.settings_stop_when_closed), subtitle = stringResource(R.string.settings_stop_when_closed_description)) {
                            IosSwitch(checked = stopOnTaskRemoved, onCheckedChange = onStopOnTaskRemovedChange)
                        }

                        MusxSettingsDivider()

                        MusxButton(text = stringResource(R.string.settings_stop_playback), onClick = onStopPlayback, variant = MusxButtonVariant.CONTAINER)
                    }
                }
            }

            // =========================================================================
            // 4. HUB CATEGORY: CONTENT & PRIVACY
            // =========================================================================
            if (activeSection == SettingsSection.HOME_FEED) item {
                var showClearSearchDialog by remember { mutableStateOf(false) }
                var showClearHistoryDialog by remember { mutableStateOf(false) }
                var showClearSavedDialog by remember { mutableStateOf(false) }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusxSettingsGroup(title = stringResource(R.string.settings_home_content)) {
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_show_spotify_in_feed),
                            subtitle = stringResource(R.string.settings_show_spotify_in_feed_description)
                        ) {
                            IosSwitch(checked = showSpotifyInFeed, onCheckedChange = onShowSpotifyInFeedChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_hide_video_shelves), stringResource(R.string.settings_hide_video_shelves_description)) {
                            IosSwitch(checked = hideHomeVideos, onCheckedChange = onHideHomeVideosChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_hide_recents_shelf), stringResource(R.string.settings_hide_recents_shelf_description)) {
                            IosSwitch(checked = hideRecentsShelf, onCheckedChange = onHideRecentsShelfChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_hide_live_shelves), stringResource(R.string.settings_hide_live_shelves_description)) {
                            IosSwitch(checked = hideLiveShelves, onCheckedChange = onHideLiveShelvesChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_hide_guest_quick_picks), stringResource(R.string.settings_hide_guest_quick_picks_description)) {
                            IosSwitch(checked = hideGuestQuickPicks, onCheckedChange = onHideGuestQuickPicksChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_hide_duplicate_shelves), stringResource(R.string.settings_hide_duplicate_shelves_description)) {
                            IosSwitch(checked = hideDuplicateShelves, onCheckedChange = onHideDuplicateShelvesChange)
                        }
                        if (youtubeAccount == null) {
                            MusxSettingsDivider()
                            MusxSettingsRow(stringResource(R.string.settings_hide_sign_in_banner), stringResource(R.string.settings_hide_sign_in_banner_description)) {
                                IosSwitch(checked = hideSignInBanner, onCheckedChange = onHideSignInBannerChange)
                            }
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_on_device_data)) {
                        MusxSettingsRow(
                            title = stringResource(R.string.settings_incognito_mode),
                            subtitle = stringResource(R.string.settings_incognito_mode_description)
                        ) {
                            IosSwitch(checked = incognitoMode, onCheckedChange = onIncognitoModeChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_filter_non_music),
                            subtitle = stringResource(R.string.settings_filter_non_music_description)
                        ) {
                            IosSwitch(checked = filterNonMusicAudio, onCheckedChange = onFilterNonMusicAudioChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_filter_ai_content),
                            subtitle = stringResource(R.string.settings_filter_ai_content_description)
                        ) {
                            IosSwitch(checked = filterAiContent, onCheckedChange = onFilterAiContentChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_hide_youtube_uploads),
                            subtitle = stringResource(R.string.settings_hide_youtube_uploads_description)
                        ) {
                            IosSwitch(checked = hideYouTubeUploads, onCheckedChange = onHideYouTubeUploadsChange)
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.accessibility_search_history),
                            subtitle = stringResource(R.string.settings_clear_search_queries)
                        ) {
                            MusxButton(
                                text = stringResource(R.string.action_clear),
                                onClick = { showClearSearchDialog = true },
                                variant = MusxButtonVariant.CONTAINER
                            )
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_clear_listening_history),
                            subtitle = stringResource(R.string.settings_clear_listening_history_description)
                        ) {
                            MusxButton(
                                text = stringResource(R.string.action_clear),
                                onClick = { showClearHistoryDialog = true },
                                variant = MusxButtonVariant.CONTAINER
                            )
                        }

                        MusxSettingsDivider()

                        MusxSettingsRow(
                            title = stringResource(R.string.settings_saved_songs),
                            subtitle = stringResource(R.string.settings_saved_songs_description)
                        ) {
                            MusxButton(
                                text = stringResource(R.string.action_clear),
                                onClick = { showClearSavedDialog = true },
                                variant = MusxButtonVariant.CONTAINER
                            )
                        }
                    }
                }

                if (showClearSearchDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearSearchDialog = false },
                        title = { androidx.compose.material3.Text(stringResource(R.string.accessibility_search_history)) },
                        text = { androidx.compose.material3.Text(stringResource(R.string.settings_clear_search_confirmation)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                onClearSearchHistory()
                                Toast.makeText(context, "Search history cleared", Toast.LENGTH_SHORT).show()
                                showClearSearchDialog = false
                            }) { androidx.compose.material3.Text(stringResource(R.string.action_clear)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showClearSearchDialog = false }) {
                                androidx.compose.material3.Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }

                if (showClearHistoryDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearHistoryDialog = false },
                        title = { androidx.compose.material3.Text(stringResource(R.string.history_clear_title)) },
                        text = { androidx.compose.material3.Text(stringResource(R.string.settings_clear_history_confirmation)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                onClearListeningHistory()
                                Toast.makeText(context, "Listening history cleared", Toast.LENGTH_SHORT).show()
                                showClearHistoryDialog = false
                            }) { androidx.compose.material3.Text(stringResource(R.string.action_clear)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showClearHistoryDialog = false }) {
                                androidx.compose.material3.Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }

                if (showClearSavedDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearSavedDialog = false },
                        title = { androidx.compose.material3.Text(stringResource(R.string.settings_saved_songs)) },
                        text = { androidx.compose.material3.Text(stringResource(R.string.settings_clear_saved_confirmation)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                onClearFavorites()
                                Toast.makeText(context, "Saved songs cleared", Toast.LENGTH_SHORT).show()
                                showClearSavedDialog = false
                            }) { androidx.compose.material3.Text(stringResource(R.string.action_clear)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showClearSavedDialog = false }) {
                                androidx.compose.material3.Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }

            // =========================================================================
            // 5. HUB CATEGORY: DATA, STORAGE & BACKUP
            // =========================================================================
            if (activeSection == SettingsSection.STORAGE) item {
                var showClearCacheDialog by remember { mutableStateOf(false) }
                var showClearAudioCacheDialog by remember { mutableStateOf(false) }
                var tempCacheBytes by remember { mutableStateOf<Long?>(null) }

                LaunchedEffect(activeSection) {
                    tempCacheBytes = withContext(Dispatchers.IO) {
                        calculateDirBytes(context.cacheDir) + calculateDirBytes(context.externalCacheDir)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MusxSettingsGroup(title = "Remote libraries") {
                        MusxSettingsRow(
                            title = "SMB & WebDAV Shares",
                            subtitle = "Connect a local network share or WebDAV server to browse and stream"
                        ) {
                            MusxButton(
                                text = "Open",
                                onClick = onOpenRemoteSources,
                                variant = MusxButtonVariant.CONTAINER
                            )
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_streaming)) {
                        MusxSettingsRow(stringResource(R.string.settings_data_saver), stringResource(R.string.settings_data_saver_description)) {
                            IosSwitch(checked = dataSaver, onCheckedChange = onDataSaverChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_wifi_streaming), stringResource(R.string.settings_wifi_streaming_description)) {
                            IosSwitch(checked = wifiOnlyStreaming, onCheckedChange = onWifiOnlyStreamingChange)
                        }
                        MusxSettingsDivider()
                        MusxSettingsRow(stringResource(R.string.settings_show_cache_library), stringResource(R.string.settings_show_cache_library_description)) {
                            IosSwitch(checked = showCacheFolder, onCheckedChange = onShowCacheFolderChange)
                        }
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_temporary_files)) {
                        BasicText(stringResource(R.string.settings_temporary_files_description), style = MusxTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 17.sp, color = MusxTheme.colors.textSecondary))
                        tempCacheBytes?.let { bytes ->
                            Spacer(Modifier.height(10.dp))
                            BasicText(
                                "Using ${formatCacheBytes(bytes)} on device",
                                style = MusxTheme.typography.bodySmall.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 17.sp,
                                    color = MusxTheme.colors.textSecondary
                                )
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        MusxButton(text = stringResource(R.string.settings_clear_cache), onClick = { showClearCacheDialog = true }, variant = MusxButtonVariant.CONTAINER)
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_audio_cache)) {
                        BasicText(
                            stringResource(R.string.settings_audio_cache_description),
                            style = MusxTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                color = MusxTheme.colors.textSecondary
                            )
                        )
                        Spacer(Modifier.height(14.dp))

                        // Storage usage display
                        val usedText = formatCacheBytes(audioCacheUsedBytes)
                        val limitText = formatCacheBytes(audioCacheLimitBytes)
                        BasicText(
                            stringResource(R.string.settings_audio_cache_in_use, usedText, limitText),
                            style = MusxTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                color = MusxTheme.colors.textSecondary
                            )
                        )
                        Spacer(Modifier.height(14.dp))

                        // Cache limit slider
                        BasicText(
                            stringResource(R.string.settings_audio_cache_limit),
                            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textPrimary)
                        )
                        Spacer(Modifier.height(6.dp))

                        // Slider: 128 MB to 8 GB in steps. Map to index.
                        val cacheLimitOptions = listOf(
                            128L * 1024 * 1024,       // 128 MB
                            256L * 1024 * 1024,       // 256 MB
                            512L * 1024 * 1024,       // 512 MB (default)
                            1024L * 1024 * 1024,      // 1 GB
                            2L * 1024 * 1024 * 1024,  // 2 GB
                            4L * 1024 * 1024 * 1024,  // 4 GB
                            8L * 1024 * 1024 * 1024,  // 8 GB
                        )
                        val currentIndex = cacheLimitOptions.indexOfFirst { it >= audioCacheLimitBytes }
                            .coerceAtLeast(0)

                        MusxSlider(
                            value = (currentIndex.toFloat() / cacheLimitOptions.lastIndex.toFloat()).coerceIn(0f, 1f),
                            onValueChange = { frac ->
                                val idx = kotlin.math.round(frac * cacheLimitOptions.lastIndex).toInt().coerceIn(0, cacheLimitOptions.lastIndex)
                                onAudioCacheLimitBytesChange(cacheLimitOptions[idx])
                            },
                            onValueChangeFinished = {}
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            BasicText("128 MB", style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary))
                            BasicText(
                                formatCacheBytes(cacheLimitOptions[currentIndex]),
                                style = MusxTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = MusxTheme.colors.textPrimary,
                                )
                            )
                            BasicText("8 GB", style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary))
                        }

                        Spacer(Modifier.height(14.dp))
                        MusxButton(
                            text = stringResource(R.string.settings_audio_cache_clear),
                            onClick = { showClearAudioCacheDialog = true },
                            variant = MusxButtonVariant.CONTAINER
                        )
                    }

                    MusxSettingsGroup(title = stringResource(R.string.settings_device_backup)) {
                        MusxSettingsNote(
                            text = stringResource(R.string.backup_description),
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MusxButton(
                                text = stringResource(R.string.settings_export_backup),
                                onClick = onExportBackup,
                                variant = MusxButtonVariant.CONTAINER,
                                modifier = Modifier.weight(1f),
                            )
                            MusxButton(
                                text = stringResource(R.string.settings_restore_backup),
                                onClick = onImportBackup,
                                variant = MusxButtonVariant.CONTAINER,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (showClearCacheDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearCacheDialog = false },
                        title = { androidx.compose.material3.Text(stringResource(R.string.settings_clear_cache_title)) },
                        text = { androidx.compose.material3.Text(stringResource(R.string.settings_clear_cache_confirmation)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                showClearCacheDialog = false
                                coroutineScope.launch {
                                    withContext(Dispatchers.IO) {
                                        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                                        context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
                                    }
                                    tempCacheBytes = 0L
                                    Toast.makeText(context, "Temporary cache cleared", Toast.LENGTH_SHORT).show()
                                }
                            }) { androidx.compose.material3.Text(stringResource(R.string.settings_clear_cache)) }
                        },
                        dismissButton = { androidx.compose.material3.TextButton(onClick = { showClearCacheDialog = false }) { androidx.compose.material3.Text(stringResource(R.string.action_cancel)) } }
                    )
                }

                if (showClearAudioCacheDialog) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showClearAudioCacheDialog = false },
                        title = { androidx.compose.material3.Text(stringResource(R.string.settings_audio_cache_clear_title)) },
                        text = { androidx.compose.material3.Text(stringResource(R.string.settings_audio_cache_clear_confirmation)) },
                        confirmButton = {
                            androidx.compose.material3.TextButton(onClick = {
                                onClearAudioCache()
                                coroutineScope.launch {
                                    withContext(Dispatchers.IO) {
                                        context.cacheDir.resolve("artwork_cache").deleteRecursively()
                                    }
                                    tempCacheBytes = withContext(Dispatchers.IO) {
                                        calculateDirBytes(context.cacheDir) + calculateDirBytes(context.externalCacheDir)
                                    }
                                    Toast.makeText(context, "Audio cache cleared", Toast.LENGTH_SHORT).show()
                                }
                                showClearAudioCacheDialog = false
                            }) { androidx.compose.material3.Text(stringResource(R.string.settings_audio_cache_clear)) }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { showClearAudioCacheDialog = false }) {
                                androidx.compose.material3.Text(stringResource(R.string.action_cancel))
                            }
                        }
                    )
                }
            }


        }
        }
    }
    }
    }

    if (showYouTubeLogin) {
        Dialog(onDismissRequest = { showYouTubeLogin = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            YouTubeLoginScreen(
                onClose = { showYouTubeLogin = false },
                initialCookie = if (switchYouTubeProfile) youtubeAccount?.cookie else null,
                onSignedIn = { name, email, handle, avatar, cookie, visitor, sync, pageId, authUser ->
                    onYouTubeLogin(YouTubeAccount(name, email, handle, cookie, visitor, sync, avatar, pageId, authUser))
                    switchYouTubeProfile = false
                    showYouTubeLogin = false
                }
            )
        }
    }
    if (showSpotifyLogin) {
        Dialog(onDismissRequest = { showSpotifyLogin = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            SpotifyLoginScreen(
                onConnected = { cookie -> onSpotifyConnect(cookie); showSpotifyLogin = false },
                onClose = { showSpotifyLogin = false }
            )
        }
    }
    if (showAccountPicker) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAccountPicker = false },
            title = { BasicText(stringResource(R.string.settings_switch_account), style = MusxTheme.typography.titleLarge.copy(color = MusxTheme.colors.textPrimary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    youtubeAccounts.forEach { account ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            BasicText(account.name, Modifier.weight(1f).clickable { onYouTubeSwitchAccount(account); showAccountPicker = false }, style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary))
                            BasicText(stringResource(R.string.account_remove), Modifier.clickable { onYouTubeRemoveAccount(account) }.padding(8.dp), style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.textSecondary))
                        }
                    }
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { showAccountPicker = false }) { androidx.compose.material3.Text(stringResource(R.string.action_done)) } }
        )
    }
    if (showSignOutConfirmation) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSignOutConfirmation = false },
            title = { androidx.compose.material3.Text(stringResource(R.string.settings_sign_out_confirmation_title)) },
            text = { androidx.compose.material3.Text(stringResource(R.string.settings_sign_out_confirmation)) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = { onYouTubeSignOut(); showSignOutConfirmation = false }) { androidx.compose.material3.Text(stringResource(R.string.action_sign_out)) } },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showSignOutConfirmation = false }) { androidx.compose.material3.Text(stringResource(R.string.action_cancel)) } }
        )
    }
    if (showManualYouTubeLogin) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showManualYouTubeLogin = false },
            title = { androidx.compose.material3.Text(stringResource(R.string.settings_advanced_youtube_sign_in)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Text(stringResource(R.string.youtube_cookie_description))
                    androidx.compose.material3.OutlinedTextField(
                        value = manualYouTubeName,
                        onValueChange = { manualYouTubeName = it },
                        label = { androidx.compose.material3.Text(stringResource(R.string.youtube_cookie_account_name)) },
                        singleLine = true
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = manualYouTubeCookie,
                        onValueChange = { manualYouTubeCookie = it },
                        label = { androidx.compose.material3.Text(stringResource(R.string.youtube_cookie_session)) },
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    enabled = isValidYouTubeSessionCookie(manualYouTubeCookie),
                    onClick = {
                        val cleanCookie = manualYouTubeCookie.trim()
                        val givenName = manualYouTubeName.trim().ifBlank { context.getString(R.string.account_youtube) }
                        manualYouTubeCookie = ""
                        manualYouTubeName = ""
                        showManualYouTubeLogin = false
                        coroutineScope.launch {
                            val identity = YouTubeAuthVerifier.verify(cleanCookie, "", "", "", null, null)
                            onYouTubeLogin(
                                YouTubeAccount(
                                    name = identity.name.ifBlank { givenName },
                                    email = identity.email,
                                    channelHandle = "",
                                    cookie = cleanCookie,
                                    visitorData = "",
                                    dataSyncId = "",
                                    avatarUrl = identity.avatarUrl
                                )
                            )
                        }
                    }
                ) { androidx.compose.material3.Text(stringResource(R.string.account_add)) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showManualYouTubeLogin = false }) {
                    androidx.compose.material3.Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}


@Composable
private fun SettingsLanding(
    query: String,
    account: YouTubeAccount?,
    onOpenSection: (SettingsSection) -> Unit
) {
    val context = LocalContext.current
    val visibleSections = SettingsSection.values().filter { section ->
        query.isBlank() || (context.getString(section.titleRes) + " " + context.getString(section.descriptionRes) + " " + section.keywords)
            .contains(query.trim(), ignoreCase = true)
    }.filterNot { query.isBlank() && it == SettingsSection.ACCOUNT }

    if (visibleSections.isEmpty()) {
        BasicText(
            text = stringResource(R.string.settings_no_results, query),
            style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textSecondary),
            modifier = Modifier.padding(vertical = 20.dp)
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (query.isBlank()) {
            val accountShape = ContinuousCornerShape(12.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .musxCardSurface(accountShape)
                    .clickable { onOpenSection(SettingsSection.ACCOUNT) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsProfileAvatar(
                    profilePhotoUrl = account?.avatarUrl?.takeIf(String::isNotBlank),
                    size = 44.dp
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BasicText(
                        text = account?.name.takeIf { !it.isNullOrBlank() } ?: stringResource(R.string.action_sign_in),
                        style = MusxTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MusxTheme.colors.textPrimary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    BasicText(
                        text = stringResource(if (account != null) R.string.account_youtube_logged_in else R.string.settings_youtube_login),
                        style = MusxTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            color = MusxTheme.colors.textSecondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MusxTheme.colors.textTertiary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        MusxSettingsGroup(title = "") {
            visibleSections.forEachIndexed { index, section ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousCornerShape(8.dp))
                        .clickable { onOpenSection(section) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sectionIcon = when (section) {
                        SettingsSection.ACCOUNT -> Icons.Outlined.AccountCircle
                        SettingsSection.APPEARANCE -> Icons.Outlined.Palette
                        SettingsSection.PLAYBACK -> Icons.Outlined.PlayCircle
                        SettingsSection.HOME_FEED -> Icons.Outlined.Shield
                        SettingsSection.STORAGE -> Icons.Outlined.Folder
                        SettingsSection.ABOUT -> Icons.Outlined.Info
                    }
                    Icon(
                        imageVector = sectionIcon,
                        contentDescription = null,
                        tint = MusxTheme.colors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            text = stringResource(section.titleRes),
                            style = MusxTheme.typography.rowTitle.copy(
                                fontSize = 15.sp,
                                color = MusxTheme.colors.textPrimary,
                            )
                        )
                        BasicText(
                            text = stringResource(section.descriptionRes),
                            style = MusxTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 16.sp,
                                color = MusxTheme.colors.textSecondary,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MusxTheme.colors.textTertiary,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(20.dp),
                    )
                }
                if (index < visibleSections.lastIndex) {
                    MusxSettingsDivider()
                }
            }
        }
    }
}

@Composable
private fun SettingsProfileAvatar(profilePhotoUrl: String?, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MusxTheme.colors.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!profilePhotoUrl.isNullOrBlank()) {
            AsyncImage(
                model = profilePhotoUrl,
                contentDescription = stringResource(R.string.settings_profile_photo),
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = MusxTheme.colors.textPrimary,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

private const val MIN_PLAYBACK_SPEED = 0.25f
private const val MAX_PLAYBACK_SPEED = 3f

private fun calculateDirBytes(dir: java.io.File?): Long {
    if (dir == null || !dir.exists()) return 0L
    return runCatching {
        dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }.getOrDefault(0L)
}

private fun formatCacheBytes(bytes: Long): String {
    return when {
        bytes >= 1024L * 1024 * 1024 -> {
            val gb = bytes / (1024.0 * 1024 * 1024)
            if (bytes % (1024L * 1024 * 1024) == 0L) "%.0f GB".format(gb) else "%.1f GB".format(gb)
        }
        bytes >= 1024L * 1024 -> {
            val mb = bytes / (1024.0 * 1024)
            if (bytes % (1024L * 1024) == 0L) "%.0f MB".format(mb) else "%.1f MB".format(mb)
        }
        bytes >= 1024L -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }
}
