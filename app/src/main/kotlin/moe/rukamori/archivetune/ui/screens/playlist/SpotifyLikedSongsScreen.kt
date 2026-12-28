/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package moe.rukamori.archivetune.ui.screens.playlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import moe.rukamori.archivetune.ui.component.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.common.collect.ImmutableList
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.ListThumbnailSize
import moe.rukamori.archivetune.constants.ThumbnailCornerRadius
import moe.rukamori.archivetune.spotify.SpotifyLikedSongUiModel
import moe.rukamori.archivetune.spotify.SpotifyLikedSongsEvent
import moe.rukamori.archivetune.spotify.SpotifyLikedSongsScreenState
import moe.rukamori.archivetune.spotify.SpotifyLikedSongsViewModel
import moe.rukamori.archivetune.ui.component.EmptyPlaceholder
import moe.rukamori.archivetune.ui.component.ItemThumbnail
import moe.rukamori.archivetune.ui.component.ListItem
import moe.rukamori.archivetune.ui.component.SpotifyCollectionHeader
import moe.rukamori.archivetune.ui.utils.backToMain
import moe.rukamori.archivetune.utils.joinByBullet
import moe.rukamori.archivetune.utils.makeTimeString

@Composable
fun SpotifyLikedSongsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: SpotifyLikedSongsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val playerConnection = LocalPlayerConnection.current
    val likedSongsTitle = stringResource(R.string.liked_songs)

    LaunchedEffect(viewModel, playerConnection) {
        viewModel.events.collect { event ->
            when (event) {
                is SpotifyLikedSongsEvent.PlaybackRequested -> {
                    playerConnection?.playQueue(event.queue)
                }
            }
        }
    }

    val songs: ImmutableList<SpotifyLikedSongUiModel> =
        (state as? SpotifyLikedSongsScreenState.Success)?.songs ?: ImmutableList.of()
    val onPlay: (() -> Unit)? =
        remember(songs.isNotEmpty(), viewModel) {
            if (songs.isNotEmpty()) ({ viewModel.playAll(false) }) else null
        }
    val onShuffle: (() -> Unit)? =
        remember(songs.isNotEmpty(), viewModel) {
            if (songs.isNotEmpty()) ({ viewModel.playAll(true) }) else null
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(likedSongsTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = { navController.navigateUp() },
                        onLongClick = { navController.backToMain() },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::reload, onLongClick = {}) {
                        Icon(
                            painter = painterResource(R.drawable.sync),
                            contentDescription = stringResource(R.string.refresh),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding =
                PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom =
                        LocalPlayerAwareWindowInsets.current
                            .asPaddingValues()
                            .calculateBottomPadding(),
                ),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                SpotifyCollectionHeader(
                    title = likedSongsTitle,
                    subtitle = null,
                    metadata =
                        if (state is SpotifyLikedSongsScreenState.Success) {
                            pluralStringResource(R.plurals.n_song, songs.size, songs.size)
                        } else {
                            null
                        },
                    thumbnailUrl = null,
                    fallbackIconRes = R.drawable.favorite,
                    onPlay = onPlay,
                    onShuffle = onShuffle,
                )
            }

            when (state) {
                SpotifyLikedSongsScreenState.Loading -> {
                    item(key = "loading") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                        ) {
                            CircularWavyProgressIndicator()
                        }
                    }
                }

                SpotifyLikedSongsScreenState.Empty -> {
                    item(key = "empty") {
                        Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                            EmptyPlaceholder(
                                icon = R.drawable.music_note,
                                text = stringResource(R.string.spotify_no_tracks),
                            )
                        }
                    }
                }

                SpotifyLikedSongsScreenState.Error -> {
                    item(key = "error") {
                        Box(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                            EmptyPlaceholder(
                                icon = R.drawable.spotify,
                                text = stringResource(R.string.error_unknown),
                            )
                        }
                    }
                }

                is SpotifyLikedSongsScreenState.Success -> {
                    itemsIndexed(
                        items = songs,
                        key = { index, song -> "${song.id}_$index" },
                    ) { index, song ->
                        SpotifyLikedSongRow(
                            song = song,
                            onClick = { viewModel.playSong(index) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLikedSongRow(
    song: SpotifyLikedSongUiModel,
    onClick: () -> Unit,
) {
    val duration =
        remember(song.durationMs) {
            song.durationMs.takeIf { it > 0 }?.toLong()?.let(::makeTimeString)
        }
    val subtitle =
        remember(song.artistNames, duration) {
            joinByBullet(song.artistNames.joinToString(), duration)
        }

    ListItem(
        title = song.title,
        subtitle = subtitle,
        thumbnailContent = {
            ItemThumbnail(
                thumbnailUrl = song.thumbnailUrl,
                isActive = false,
                isPlaying = false,
                shape = RoundedCornerShape(ThumbnailCornerRadius),
                placeholderIconRes = R.drawable.music_note,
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
