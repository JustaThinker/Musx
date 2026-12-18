package com.musx.player.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musx.player.data.model.RemoteSource
import com.musx.player.data.sources.RemoteSources
import com.musx.player.data.smb.SmbRepository
import com.musx.player.data.webdav.WebDavRepository
import com.musx.player.ui.component.ContinuousCornerShape
import com.musx.player.ui.component.MusxButton
import com.musx.player.ui.component.MusxButtonVariant
import com.musx.player.ui.component.MusxBottomInset
import com.musx.player.ui.component.MusxHeaderNav
import com.musx.player.ui.component.MusxIconClose
import com.musx.player.ui.component.MusxOverlayHeader
import com.musx.player.ui.component.MusxScreenInset
import com.musx.player.ui.component.topBarStatusInset
import com.musx.player.ui.theme.MusxTheme
import kotlinx.coroutines.launch

/**
 * Credentials for the remote libraries, and the way into their contents.
 *
 * Everything typed here lands in [RemoteSources], which is the single writer
 * behind `SmbAuth` / `WebDavAuth` — so a saved server is live for the player
 * the moment it is saved, with no restart and no second place to keep in sync.
 *
 * The test buttons exist because a wrong SMB share and a wrong password look
 * identical from the browse page: both come back as an empty list.
 */
@Composable
fun RemoteSourcesScreen(
    onBack: () -> Unit,
    onBrowse: (RemoteSource) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: androidx.compose.ui.unit.Dp = MusxBottomInset,
) {
    val smb by RemoteSources.smb.collectAsStateWithLifecycle()
    val webdav by RemoteSources.webdav.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var smbHost by remember(smb.host) { mutableStateOf(smb.host) }
    var smbShare by remember(smb.share) { mutableStateOf(smb.share) }
    var smbBase by remember(smb.basePath) { mutableStateOf(smb.basePath) }
    var smbUser by remember(smb.username) { mutableStateOf(smb.username) }
    var smbPass by remember(smb.password) { mutableStateOf(smb.password) }
    var smbStatus by remember { mutableStateOf<String?>(null) }
    var smbBusy by remember { mutableStateOf(false) }

    var davUrl by remember(webdav.url) { mutableStateOf(webdav.url) }
    var davUser by remember(webdav.username) { mutableStateOf(webdav.username) }
    var davPass by remember(webdav.password) { mutableStateOf(webdav.password) }
    var davSelfSigned by remember(webdav.allowSelfSigned) { mutableStateOf(webdav.allowSelfSigned) }
    var davStatus by remember { mutableStateOf<String?>(null) }
    var davBusy by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MusxTheme.colors.background),
        contentPadding = PaddingValues(
            start = MusxScreenInset,
            end = MusxScreenInset,
            top = topBarStatusInset(),
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            MusxOverlayHeader(
                title = "Remote Sources",
                subtitle = "SMB, WebDAV and JioSaavn",
                onBack = onBack,
                nav = MusxHeaderNav.CLOSE,
            )
        }

        item {
            SourceCard(title = "SMB Share", subtitle = "A folder on a NAS or PC") {
                SourceField("Server", smbHost, { smbHost = it }, "192.168.1.20 or nas.local:445")
                SourceField("Share", smbShare, { smbShare = it }, "Music")
                SourceField("Base folder", smbBase, { smbBase = it }, "optional, e.g. Library/Albums")
                SourceField("Username", smbUser, { smbUser = it }, "leave blank for guest")
                SourceField("Password", smbPass, { smbPass = it }, "••••••", secret = true)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusxButton(
                        text = if (smbBusy) "Testing…" else "Save & test",
                        onClick = {
                            smbBusy = true
                            smbStatus = null
                            RemoteSources.saveSmb(
                                RemoteSources.SmbSettings(smbHost, smbShare, smbBase, smbUser, smbPass)
                            )
                            scope.launch {
                                val result = SmbRepository.testConnection(
                                    host = smbHost,
                                    share = smbShare,
                                    basePath = smbBase,
                                    username = smbUser,
                                    password = smbPass,
                                )
                                smbStatus = result.fold(
                                    onSuccess = { "Connected" },
                                    onFailure = { it.message ?: "Connection failed" },
                                )
                                smbBusy = false
                            }
                        },
                        variant = MusxButtonVariant.CONTAINER,
                        modifier = Modifier.weight(1f),
                    )
                    MusxButton(
                        text = "Browse",
                        onClick = { onBrowse(RemoteSource.SMB) },
                        variant = MusxButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f),
                    )
                }
                StatusLine(smbStatus)
            }
        }

        item {
            SourceCard(title = "WebDAV Server", subtitle = "Nextcloud, ownCloud or any WebDAV folder") {
                SourceField("Server URL", davUrl, { davUrl = it }, "https://cloud.example.com/remote.php/dav/files/me")
                SourceField("Username", davUser, { davUser = it }, "your username")
                SourceField("Password", davPass, { davPass = it }, "••••••", secret = true)

                // Off by default, and a deliberate second tap to turn on: it
                // disables the only check that stops someone impersonating
                // the server you are typing credentials into.
                MusxButton(
                    text = if (davSelfSigned) "Self-signed certificate: trusted" else "Trust a self-signed certificate",
                    onClick = { davSelfSigned = !davSelfSigned },
                    variant = if (davSelfSigned) MusxButtonVariant.CONTAINER else MusxButtonVariant.OUTLINED,
                    modifier = Modifier.fillMaxWidth(),
                )
                BasicText(
                    text = "Only for a server you run yourself. Save below to apply it.",
                    style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textTertiary),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusxButton(
                        text = if (davBusy) "Testing…" else "Save & test",
                        onClick = {
                            davBusy = true
                            davStatus = null
                            RemoteSources.saveWebDav(
                                RemoteSources.WebDavSettings(davUrl, davUser, davPass, davSelfSigned)
                            )
                            scope.launch {
                                val result = WebDavRepository.testConnection(davUrl, davUser, davPass)
                                davStatus = result.fold(
                                    onSuccess = { "Connected" },
                                    onFailure = { it.message ?: "Connection failed" },
                                )
                                davBusy = false
                            }
                        },
                        variant = MusxButtonVariant.CONTAINER,
                        modifier = Modifier.weight(1f),
                    )
                    MusxButton(
                        text = "Browse",
                        onClick = { onBrowse(RemoteSource.WEBDAV) },
                        variant = MusxButtonVariant.OUTLINED,
                        modifier = Modifier.weight(1f),
                    )
                }
                StatusLine(davStatus)
            }
        }

        item {
            SourceCard(title = "JioSaavn", subtitle = "No account needed — searches the public catalogue") {
                MusxButton(
                    text = "Search JioSaavn",
                    onClick = { onBrowse(RemoteSource.JIOSAAVN) },
                    variant = MusxButtonVariant.CONTAINER,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SourceCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit,
) {
    val shape = ContinuousCornerShape(18.dp)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BasicText(
            text = title.uppercase(),
            style = MusxTheme.typography.labelSmall.copy(color = MusxTheme.colors.accent),
            modifier = Modifier.padding(start = 6.dp),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MusxTheme.colors.surface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BasicText(
                text = subtitle,
                style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
            )
            content()
        }
    }
}

@Composable
private fun StatusLine(status: String?) {
    if (status != null) {
        BasicText(
            text = status,
            style = MusxTheme.typography.bodyMedium.copy(color = MusxTheme.colors.textSecondary),
        )
    }
}

@Composable
private fun SourceField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    secret: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BasicText(
            text = label,
            style = MusxTheme.typography.labelLarge.copy(color = MusxTheme.colors.textPrimary),
        )
        val shape = ContinuousCornerShape(10.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MusxTheme.colors.surfaceElevated)
                .border(0.75.dp, MusxTheme.colors.surfaceBorder, shape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            if (value.isEmpty()) {
                BasicText(
                    text = placeholder,
                    style = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textTertiary),
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(MusxTheme.colors.accent),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                textStyle = MusxTheme.typography.bodyLarge.copy(color = MusxTheme.colors.textPrimary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
