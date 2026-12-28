/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import moe.rukamori.archivetune.ui.component.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.ListThumbnailSize
import moe.rukamori.archivetune.constants.ThumbnailCornerRadius
import moe.rukamori.archivetune.spotify.SpotifyAccountViewModel
import moe.rukamori.archivetune.spotify.SpotifyLibraryViewModel
import moe.rukamori.archivetune.spotify.SpotifyMapper
import moe.rukamori.archivetune.spotify.models.SpotifyPlaylist
import moe.rukamori.archivetune.ui.component.ExpressivePullToRefreshBox
import moe.rukamori.archivetune.ui.component.ItemThumbnail
import moe.rukamori.archivetune.ui.component.ListItem
import moe.rukamori.archivetune.ui.component.SpotifyLoginSheet
import moe.rukamori.archivetune.utils.joinByBullet

@Composable
fun LibrarySpotifyPlaylistsScreen(
    navController: NavController,
    accountViewModel: SpotifyAccountViewModel = hiltViewModel(),
    libraryViewModel: SpotifyLibraryViewModel = hiltViewModel(),
) {
    val accountState by accountViewModel.uiState.collectAsStateWithLifecycle()
    val playlists by libraryViewModel.playlists.collectAsStateWithLifecycle()
    val isRefreshing by libraryViewModel.isRefreshing.collectAsStateWithLifecycle()
    val repositoryError by libraryViewModel.errorMessage.collectAsStateWithLifecycle()
    var showLogin by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val errorMessage = accountState.errorMessage ?: repositoryError
    val syncFailedMessage = stringResource(R.string.library_spotify_sync_failed)
    val playerAwareBottomPadding =
        LocalPlayerAwareWindowInsets.current
            .only(WindowInsetsSides.Bottom)
            .asPaddingValues()
            .calculateBottomPadding()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!accountState.isAuthenticated && !accountState.isLoading) {
            accountViewModel.restoreSession()
        }
    }

    LaunchedEffect(accountState.isAuthenticated) {
        if (accountState.isAuthenticated) showLogin = false
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage != null && accountState.isAuthenticated) {
            snackbarHostState.showSnackbar(syncFailedMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            accountState.isLoading && playlists.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularWavyProgressIndicator()
                }
            }

            !accountState.isAuthenticated -> {
                SpotifyLoggedOutPrompt(
                    errorMessage = accountState.errorMessage,
                    onConnect = { showLogin = true },
                )
            }

            else -> {
                ExpressivePullToRefreshBox(
                    isRefreshing = isRefreshing || accountState.isLoading,
                    onRefresh = accountViewModel::reloadPlaylists,
                    modifier = Modifier.fillMaxSize(),
                    indicatorOffset = LibraryPullToRefreshIndicatorOffset,
                ) {
                    LazyColumn(
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                top = LibraryHeaderContentPadding + 8.dp,
                                end = 16.dp,
                                bottom = playerAwareBottomPadding + 16.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "spotify_controls") {
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.spotify_playlists),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = accountViewModel::reloadPlaylists,
                                    onLongClick = {},
                                    enabled = !accountState.isLoading,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.sync),
                                        contentDescription = stringResource(R.string.refresh),
                                    )
                                }
                                IconButton(
                                    onClick = accountViewModel::logout,
                                    onLongClick = {},
                                    enabled = !accountState.isLoading,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.logout),
                                        contentDescription = stringResource(R.string.action_logout),
                                    )
                                }
                            }
                        }

                        item(key = "liked_songs") {
                            ListItem(
                                title = stringResource(R.string.liked_songs),
                                thumbnailContent = {
                                    ItemThumbnail(
                                        thumbnailUrl = null,
                                        isActive = false,
                                        isPlaying = false,
                                        shape = RoundedCornerShape(ThumbnailCornerRadius),
                                        placeholderIconRes = R.drawable.favorite,
                                        modifier = Modifier.size(ListThumbnailSize),
                                    )
                                },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable {
                                            navController.navigate("spotify_liked_songs")
                                        },
                            )
                        }

                        if (playlists.isEmpty() && !isRefreshing && !accountState.isLoading) {
                            item(key = "spotify_empty") {
                                Text(
                                    text = stringResource(R.string.spotify_no_sources),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                                )
                            }
                        }

                        items(
                            items = playlists,
                            key = { playlist -> playlist.id },
                        ) { playlist ->
                            SpotifyPlaylistRow(
                                playlist = playlist,
                                onClick = {
                                    navController.navigate("spotify_playlist/${playlist.id}")
                                },
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = playerAwareBottomPadding),
        )
    }

    if (showLogin) {
        SpotifyLoginSheet(
            onDismiss = { showLogin = false },
            onCookiesCaptured = { spDc, spKey ->
                showLogin = false
                accountViewModel.connectWithCookies(spDc = spDc, spKey = spKey)
            },
        )
    }
}

@Composable
private fun SpotifyLoggedOutPrompt(
    errorMessage: String?,
    onConnect: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.spotify),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp),
            )
            Text(
                text = stringResource(R.string.spotify_not_connected),
                style = MaterialTheme.typography.titleMedium,
            )
            errorMessage?.takeIf(String::isNotBlank)?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(onClick = onConnect) {
                Text(stringResource(R.string.spotify_connect))
            }
        }
    }
}

@Composable
private fun SpotifyPlaylistRow(
    playlist: SpotifyPlaylist,
    onClick: () -> Unit,
) {
    val thumbnailUrl = remember(playlist) { SpotifyMapper.getPlaylistThumbnail(playlist) }
    val trackCount = playlist.tracks?.total ?: 0
    val subtitle =
        joinByBullet(
            playlist.owner?.displayName?.takeIf(String::isNotBlank),
            pluralStringResource(R.plurals.n_song, trackCount, trackCount),
        )

    ListItem(
        title = playlist.name,
        subtitle = subtitle,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = thumbnailUrl,
                isActive = false,
                isPlaying = false,
                shape = RoundedCornerShape(ThumbnailCornerRadius),
                placeholderIconRes = R.drawable.queue_music,
                modifier = Modifier.size(ListThumbnailSize),
            )
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClick = onClick),
    )
}
