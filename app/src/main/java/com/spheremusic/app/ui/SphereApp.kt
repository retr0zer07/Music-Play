package com.spheremusic.app.ui

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spheremusic.app.MusicState
import com.spheremusic.app.R
import com.spheremusic.app.data.OnlineTrack
import com.spheremusic.app.data.Song
import com.spheremusic.app.data.SongOrder
import com.spheremusic.app.data.Playlist
import com.spheremusic.app.data.ProfileStore
import com.spheremusic.app.data.musicStyle
import com.spheremusic.app.data.toSong
import coil.compose.rememberAsyncImagePainter
import kotlinx.coroutines.flow.Flow

@Composable
private fun ExploreTabs(
    streaming: Boolean,
    accent: Color,
    onLocal: () -> Unit,
    onStreaming: () -> Unit,
) {
    TabRow(
        selectedTabIndex = if (streaming) 1 else 0,
        containerColor = Color.Transparent,
        contentColor = accent,
        modifier = Modifier.padding(bottom = 12.dp),
    ) {
        Tab(
            selected = !streaming,
            onClick = onLocal,
            text = { Text(stringResource(R.string.explore_local)) },
        )
        Tab(
            selected = streaming,
            onClick = onStreaming,
            text = { Text(stringResource(R.string.explore_streaming)) },
        )
    }
}

@Composable
internal fun rememberLibraryState(playbackState: State<MusicState>): State<MusicState> =
    remember(playbackState) {
        derivedStateOf(structuralEqualityPolicy()) { playbackState.value.copy(positionMs = 0) }
    }

@Composable
fun SphereApp(
    visualSettings: VisualSettings = VisualSettings(),
    onVisualSettings: (VisualSettings) -> Unit = {},
    state: MusicState,
    notices: Flow<Int>,
    permission: Boolean,
    denied: Boolean,
    onPermission: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onPlay: (List<Song>, Song, Boolean) -> Unit,
    onFavorite: (Song) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onQueuePlay: (Int) -> Unit,
    onLinkLyrics: (Song) -> Unit,
    onQueueMove: (Long, Long) -> Unit,
    onSongOrder: (SongOrder) -> Unit,
    onSongStyle: (Song, String?) -> Unit = { _, _ -> },
    onLyricsFolder: () -> Unit,
    onCreatePlaylist: (String, Long?) -> Unit,
    onRenamePlaylist: (String, String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (String, Long) -> Unit,
    onRemoveFromPlaylist: (String, Long) -> Unit,
    onDeleteSong: (Song) -> Unit,
    onSearchLyrics: (Song) -> Unit = {},
    onPasteLyrics: () -> String? = { null },
    onSaveCopiedLyrics: (String) -> Unit = {},
    onCancelLyricsImport: () -> Unit = {},
    onAddManyToPlaylist: (String, List<Long>) -> Unit = { _, _ -> },
    onCreateManyPlaylist: (String, List<Long>) -> Unit = { _, _ -> },
    onDeleteSongs: (List<Song>) -> Unit = {},
    onPlayNext: (Song) -> Unit = {},
    onShare: (Song) -> Unit = {},
    onPlayNextSongs: (List<Song>) -> Unit = {},
    onShareSongs: (List<Song>) -> Unit = {},
    onSpotify: () -> Unit = {},
    onDownload: (OnlineTrack) -> Unit = {},
    playbackPosition: () -> Long = { state.positionMs },
) {
    val accent = visualSettings.accent.primary
    val secondary = visualSettings.accent.secondary
    val navigationBackground = androidx.compose.ui.graphics.lerp(
        visualSettings.accent.background,
        MaterialTheme.colorScheme.surface,
        0.68f,
    )
    val navigationMuted = androidx.compose.ui.graphics.lerp(SphereMuted, secondary, 0.18f)
    var section by rememberSaveable { mutableStateOf(0) }
    var search by rememberSaveable { mutableStateOf("") }
    var selectedAlbum by rememberSaveable { mutableStateOf<Long?>(null) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var selectedPlaylist by rememberSaveable { mutableStateOf<String?>(null) }
    var nameDialog by rememberSaveable { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var playlistMenu by remember { mutableStateOf<Playlist?>(null) }
    var deletePlaylist by remember { mutableStateOf<Playlist?>(null) }
    var actionsSong by remember { mutableStateOf<Song?>(null) }
    var styleSong by remember { mutableStateOf<Song?>(null) }
    var styleText by rememberSaveable { mutableStateOf("") }
    var addSong by remember { mutableStateOf<Song?>(null) }
    var createWithSong by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteSong by remember { mutableStateOf<Song?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf(longArrayOf()) }
    var batchPicker by remember { mutableStateOf(false) }
    var batchCreate by remember { mutableStateOf(false) }
    var batchDelete by remember { mutableStateOf(false) }
    var appearanceOpen by rememberSaveable { mutableStateOf(false) }
    var exploreStreaming by rememberSaveable { mutableStateOf(false) }
    var selectedStyle by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedArtist by rememberSaveable { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val profileStore = remember(context) { ProfileStore(context.applicationContext) }
    var profilePhotoUri by remember {
        mutableStateOf(profileStore.snapshot().photoUri)
    }
    LaunchedEffect(section) {
        if (section == 0) profilePhotoUri = profileStore.snapshot().photoUri
    }
    fun selectSong(song: Song) {
        selectedIds = if (song.id in selectedIds) selectedIds.filterNot { it == song.id }.toLongArray() else selectedIds + song.id
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(notices) { notices.collect { snackbar.showSnackbar(context.getString(it)) } }
    val playlist = state.playlists.find { it.id == selectedPlaylist }
    LaunchedEffect(state.playlists, selectedPlaylist) {
        if (selectedPlaylist != null && playlist == null) selectedPlaylist = null
    }
    val collection = remember(state.songs, state.favorites, state.songOrder, section, selectedAlbum, playlist, selectedStyle, selectedArtist, exploreStreaming) {
        if (section == 1 && exploreStreaming) {
            emptyList()
        } else if (section == 2) {
            val byId = state.songs.associateBy { it.id }
            playlist?.songIds?.mapNotNull(byId::get).orEmpty()
        } else state.songOrder.sorted(state.songs.filter {
            (section != 3 || it.id in state.favorites) &&
                (section != 1 || selectedStyle == null || musicStyle(it.genre) == selectedStyle) &&
                (selectedArtist == null || it.artist.equals(selectedArtist, true)) &&
                (selectedAlbum == null || it.albumId == selectedAlbum)
        })
    }
    val filtered = remember(collection, search) {
        val query = search.trim()
        collection.filter {
            query.isEmpty() || it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true)
        }
    }
    val selection = remember(selectedIds) { selectedIds.toSet() }
    val selectedSongs = remember(collection, selection) { collection.filter { it.id in selection } }
    val songsById = remember(state.songs) { state.songs.associateBy { it.id } }
    val albums = remember(filtered) { filtered.groupBy { it.albumId }.values.toList() }
    val visiblePlaylists = remember(state.playlists, search) {
        state.playlists.filter { search.isBlank() || it.name.contains(search.trim(), true) }
    }
    val playlistCounts = remember(state.playlists, songsById) {
        state.playlists.associate { it.id to it.songIds.count(songsById::containsKey) }
    }
    val savedStyles = remember(state.songs) {
        state.songs.map { musicStyle(it.genre) }
            .filterNot { it == "Sin clasificar" }
            .distinctBy(String::lowercase)
            .sortedBy(String::lowercase)
    }
    LaunchedEffect(collection) {
        val availableIds = collection.map { it.id }.toSet()
        selectedIds = selectedIds.filter { it in availableIds }.toLongArray()
    }
    Scaffold(
        containerColor = LocalArtworkBackground.current,
        contentColor = MaterialTheme.colorScheme.onSurface,
        snackbarHost = { if (!playerOpen) SnackbarHost(snackbar) },
        bottomBar = {
            if (permission && !appearanceOpen) {
                Column {
                    state.current?.let { song ->
                        MiniPlayer(song, state.playing, playbackPosition, state.durationMs, { playerOpen = true }, onToggle, onNext)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                            .clip(visualSettings.surfaceShape(20))
                            .border(1.dp, accent.copy(alpha = 0.16f), visualSettings.surfaceShape(20))
                            .background(navigationBackground.copy(alpha = 0.98f))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val labels = listOf(R.string.home, R.string.explore, R.string.collections, R.string.favorites, R.string.profile)
                        val icons = listOf(Icons.Rounded.Home, Icons.Rounded.Explore, Icons.Rounded.Collections, Icons.Rounded.FavoriteBorder, Icons.Rounded.Person)
                        labels.forEachIndexed { index, label ->
                            val selected = section == index
                            Column(
                                modifier = Modifier.weight(1f)
                                    .clip(visualSettings.surfaceShape(16))
                                    .clickable {
                                    section = index
                                    selectedAlbum = null
                                    selectedPlaylist = null
                                    selectedIds = longArrayOf()
                                    selectedStyle = null
                                    selectedArtist = null
                                    if (index != 1) search = ""
                                    }
                                    .padding(top = 5.dp, bottom = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier.width(56.dp).height(32.dp)
                                        .clip(visualSettings.surfaceShape(15))
                                        .background(if (selected) accent else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        icons[index],
                                        null,
                                        tint = if (selected) visualSettings.accent.background else navigationMuted,
                                    )
                                }
                                Text(
                                    stringResource(label),
                                    Modifier.padding(top = 2.dp),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (selected) accent else navigationMuted,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (appearanceOpen) {
            SettingsScreen(
                visualSettings,
                state.current ?: state.songs.firstOrNull(),
                state.songs.size,
                state.favorites.size,
                state.playlists.size,
                onVisualSettings,
                { appearanceOpen = false },
                { section = 4; appearanceOpen = false },
                onRefresh,
                onLyricsFolder,
            )
        } else Column(
            Modifier.fillMaxSize()
                .background(visualSettings.accent.background)
                .padding(padding).padding(horizontal = 16.dp),
        ) {
            if (section == 0) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(15.dp)).background(accent), contentAlignment = Alignment.Center) {
                        Text("S", color = visualSettings.accent.background, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    }
                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                        Text(stringResource(R.string.local_playback).uppercase(), color = accent, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                        Text(stringResource(R.string.app_name), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton({ section = 4 }) {
                        val photo = profilePhotoUri
                        if (photo != null) {
                            Image(
                                rememberAsyncImagePainter(Uri.parse(photo)),
                                contentDescription = stringResource(R.string.profile),
                                modifier = Modifier.size(34.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Icon(Icons.Rounded.Person, stringResource(R.string.profile))
                        }
                    }
                    IconButton({ appearanceOpen = true }) {
                        Icon(Icons.Rounded.Settings, stringResource(R.string.settings_title), tint = accent)
                    }
                }
            } else Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.app_name), Modifier.weight(1f), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                if (permission) IconButton(onLyricsFolder) {
                    Icon(Icons.Rounded.FolderOpen, stringResource(R.string.lyrics_folder), tint = accent)
                }
                if (permission) IconButton(onRefresh, enabled = !state.loading) {
                    Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh), tint = SphereMuted)
                }
                IconButton({ appearanceOpen = true }) {
                    Icon(Icons.Rounded.Settings, stringResource(R.string.settings_title), tint = accent)
                }
            }
            if (!permission) {
                EmptyState(
                    R.string.permission_title,
                    if (denied) R.string.permission_denied else R.string.permission_body,
                    Modifier.weight(1f),
                ) {
                    Button(if (denied) onSettings else onPermission) {
                        Text(stringResource(if (denied) R.string.open_settings else R.string.grant_permission))
                    }
                }
            } else if (section == 0) {
                NeonHome(
                    songs = state.songs,
                    playlists = state.playlists,
                    favorites = state.favorites,
                    onPlay = { song ->
                        if (state.ready) {
                            onPlay(state.songs, song, false)
                            playerOpen = true
                        }
                    },
                    onFavorite = onFavorite,
                    onExplore = { selectedStyle = null; selectedArtist = null; search = ""; exploreStreaming = false; section = 1 },
                    onStyle = { style -> selectedStyle = style; selectedArtist = null; search = ""; exploreStreaming = false; section = 1 },
                    onArtist = { artist -> selectedArtist = artist; selectedStyle = null; search = ""; exploreStreaming = false; section = 1 },
                    onCollections = { selectedPlaylist = null; selectedStyle = null; selectedArtist = null; section = 2 },
                    onPlaylist = { playlist ->
                        selectedPlaylist = playlist.id
                        selectedStyle = null
                        selectedArtist = null
                        search = ""
                        section = 2
                    },
                )
            } else if (section == 4) {
                NeonProfile(
                    visualSettings,
                    state.songs.size,
                    state.favorites.size,
                    state.playlists.size,
                    { appearanceOpen = true },
                )
            } else if (section == 1 && exploreStreaming) {
                ExploreTabs(
                    streaming = true,
                    accent = accent,
                    onLocal = { exploreStreaming = false },
                    onStreaming = { exploreStreaming = true },
                )
                key("streaming-exclusive") {
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        color = visualSettings.accent.background,
                    ) {
                        OnlineExplore(
                            onPlay = { track, results ->
                                val selected = track.toSong()
                                if (state.ready && selected != null) {
                                    // Previews play alone so 30-second clips never interrupt a queue of full songs.
                                    val queue = if (track.fullTrack) {
                                        results.filter { it.fullTrack }.mapNotNull { it.toSong() }
                                    } else listOf(selected)
                                    onPlay(queue, selected, false)
                                }
                            },
                            onDownload = onDownload,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                if (section == 1) {
                    ExploreTabs(
                        streaming = false,
                        accent = accent,
                        onLocal = { exploreStreaming = false },
                        onStreaming = { exploreStreaming = true },
                    )
                }
                TextField(
                    value = search, onValueChange = { search = it },
                    modifier = Modifier.fillMaxWidth(), shape = visualSettings.surfaceShape(14), singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SphereElevated,
                        unfocusedContainerColor = SphereSurface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = accent,
                        focusedLeadingIconColor = accent,
                        unfocusedLeadingIconColor = SphereMuted,
                    ),
                    placeholder = { Text(stringResource(R.string.search), style = MaterialTheme.typography.bodySmall) },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) IconButton({ search = "" }) { Icon(Icons.Rounded.Close, stringResource(R.string.clear_search)) }
                    },
                )
                Spacer(Modifier.height(8.dp))
                if (selectedIds.isNotEmpty()) Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ selectedIds = longArrayOf() }) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel)) }
                        Text(selectedSongs.size.toString(), Modifier.weight(1f))
                        IconButton({ selectedIds = filtered.map { it.id }.toLongArray() }) {
                            Icon(Icons.Rounded.DoneAll, stringResource(R.string.select_all))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        IconButton({
                            onPlayNextSongs(selectedSongs); selectedIds = longArrayOf()
                        }, enabled = state.ready && selectedSongs.any { it.id != state.current?.id }) {
                            Icon(Icons.Rounded.PlaylistPlay, stringResource(R.string.play_next))
                        }
                        IconButton({ batchPicker = true }) { Icon(Icons.Rounded.PlaylistAdd, stringResource(R.string.playlist_add)) }
                        IconButton({ onShareSongs(selectedSongs) }, enabled = selectedSongs.isNotEmpty()) {
                            Icon(Icons.Rounded.Share, stringResource(R.string.share_song))
                        }
                        IconButton({ batchDelete = true }) { Icon(Icons.Rounded.Delete, stringResource(R.string.delete_song)) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if ((section == 2 && playlist != null) || (section == 1 && (selectedArtist != null || selectedStyle != null))) IconButton({
                        selectedAlbum = null; selectedPlaylist = null; selectedArtist = null; selectedStyle = null; selectedIds = longArrayOf()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(
                            when {
                                selectedAlbum != null -> filtered.firstOrNull()?.album ?: stringResource(R.string.albums)
                                section == 1 -> selectedArtist ?: selectedStyle ?: stringResource(R.string.explore)
                                section == 3 -> stringResource(R.string.on_repeat)
                                section == 2 -> playlist?.name ?: stringResource(R.string.collections)
                                else -> stringResource(R.string.songs)
                            },
                            Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            when {
                                section == 2 && playlist == null -> pluralStringResource(R.plurals.playlist_count, visiblePlaylists.size, visiblePlaylists.size)
                                else -> pluralStringResource(R.plurals.song_count, filtered.size, filtered.size)
                            },
                            color = SphereMuted, style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (section == 1 || (section == 2 && playlist != null)) IconButton(
                        onClick = { filtered.randomOrNull()?.let { onPlay(filtered, it, true); playerOpen = true } },
                        enabled = state.ready && filtered.isNotEmpty(),
                        modifier = Modifier.padding(horizontal = 6.dp).clip(visualSettings.surfaceShape(99))
                            .background(if (state.ready && filtered.isNotEmpty()) secondary else SphereSurface),
                    ) {
                        Icon(Icons.Rounded.Shuffle, stringResource(R.string.shuffle_all),
                            tint = if (state.ready && filtered.isNotEmpty()) SphereBackground else SphereMuted)
                    }
                    if (section == 2) IconButton({
                        renameTarget = null; createWithSong = null; nameDialog = true
                    }) { Icon(Icons.Rounded.Add, stringResource(R.string.playlist_create)) }
                    if (section != 2) Box {
                        IconButton({ sortOpen = true }) { Icon(Icons.Rounded.Sort, stringResource(R.string.sort)) }
                        DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                            SongOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(if (order == SongOrder.RECENT) R.string.sort_recent else R.string.sort_title)) },
                                    onClick = { onSongOrder(order); sortOpen = false },
                                    trailingIcon = {
                                        if (order == state.songOrder) Text("✓", color = accent)
                                    },
                                )
                            }
                        }
                        }
                    }
                    if (state.loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                when {
                    // Streaming draws its own results and empty states above.
                    section == 1 && exploreStreaming -> Unit
                    section == 2 && playlist == null -> {
                        Column {
                            Text(
                                stringResource(
                                    if (com.spheremusic.app.BuildConfig.SPOTIFY_CLIENT_ID.isBlank())
                                        R.string.spotify_configure else R.string.spotify_import
                                ),
                                color = SphereMuted,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (com.spheremusic.app.BuildConfig.SPOTIFY_CLIENT_ID.isNotBlank()) {
                                Button(onSpotify, Modifier.padding(vertical = 10.dp)) {
                                    Text(stringResource(R.string.spotify_import))
                                }
                            }
                        if (state.playlists.isEmpty()) {
                            EmptyState(R.string.empty_playlists, R.string.empty_playlists_body, Modifier.weight(1f)) {
                                Button({ renameTarget = null; createWithSong = null; nameDialog = true }) {
                                    Text(stringResource(R.string.playlist_create))
                                }
                            }
                        } else if (visiblePlaylists.isEmpty()) {
                            EmptyState(R.string.no_playlist_results, R.string.no_playlist_results_body, Modifier.weight(1f))
                        } else LazyColumn(Modifier.weight(1f)) {
                            items(visiblePlaylists, key = { it.id }) { item ->
                                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(visualSettings.surfaceShape(14))
                                    .background(SphereSurface).clickable { selectedPlaylist = item.id }.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Artwork(item.songIds.firstNotNullOfOrNull(songsById::get), Modifier.size(56.dp))
                                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val count = playlistCounts[item.id] ?: 0
                                        Text(pluralStringResource(R.plurals.playlist_tracks, count, count),
                                            color = SphereMuted, style = MaterialTheme.typography.bodySmall)
                                    }
                                    IconButton({ playlistMenu = item }) {
                                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.playlist_actions, item.name))
                                    }
                                    }
                                }
                            }
                        }
                    }
                    state.loading && state.songs.isEmpty() -> EmptyState(R.string.loading, null, Modifier.weight(1f))
                    filtered.isEmpty() -> EmptyState(
                        when {
                            search.isNotBlank() -> R.string.no_results
                            section == 3 -> R.string.empty_favorites
                            section == 2 -> R.string.empty_playlist
                            else -> R.string.empty_title
                        },
                        when {
                            search.isNotBlank() -> R.string.no_results_body
                            section == 3 -> R.string.empty_favorites_body
                            section == 2 -> R.string.empty_playlist_body
                            else -> R.string.empty_body
                        },
                        Modifier.weight(1f),
                    ) { if (section != 3) OutlinedButton(onRefresh) { Text(stringResource(R.string.refresh)) } }
                    false && section == 1 && selectedAlbum == null -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(140.dp), modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(20.dp),
                            contentPadding = PaddingValues(bottom = 20.dp),
                        ) {
                            items(albums, key = { it.first().albumId }) { songs ->
                                val song = songs.first()
                                Column(Modifier.clip(visualSettings.surfaceShape(16)).background(SphereSurface)
                                    .clickable { selectedAlbum = song.albumId }.padding(10.dp)) {
                                    Artwork(song, Modifier.fillMaxWidth().aspectRatio(1f), visualSettings.surfaceShape(12))
                                    Text(song.album, Modifier.padding(top = 10.dp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(song.artist, color = SphereMuted, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    else -> LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 18.dp)) {
                        items(filtered, key = { it.id }) { song ->
                            SongRow(
                                song, song.id in state.favorites, song.id == state.current?.id,
                                onPlay = {
                                    if (selectedIds.isNotEmpty()) selectSong(song)
                                    else if (state.ready) { onPlay(collection, song, state.shuffle); playerOpen = true }
                                },
                                onFavorite = { onFavorite(song) },
                                onMore = { actionsSong = song },
                                playing = state.playing && song.id == state.current?.id,
                                batchSelected = if (selection.isNotEmpty()) song.id in selection else null,
                                onLongPress = { selectSong(song) },
                            )
                        }
                    }
                }
            }
        }
    if (playerOpen && state.current != null) {
        PlayerScreen(
            state, snackbar, { playerOpen = false }, onFavorite, onToggle, onNext,
            onPrevious, onSeek, onShuffle, onRepeat, onQueuePlay, onLinkLyrics,
            onQueueMove, onLyricsFolder, onSongActions = { actionsSong = it }, onSearchLyrics = onSearchLyrics,
            playbackPosition = playbackPosition,
        )
    }
    if (nameDialog) PlaylistNameDialog(renameTarget, { nameDialog = false; batchCreate = false }) { name ->
        val target = renameTarget
        if (batchCreate) { onCreateManyPlaylist(name, selectedSongs.map { it.id }); selectedIds = longArrayOf() }
        else if (target == null) onCreatePlaylist(name, createWithSong) else onRenamePlaylist(target.id, name)
        nameDialog = false; createWithSong = null; batchCreate = false
    }
    addSong?.let { song ->
        PlaylistPicker(state.playlists, { addSong = null }, {
            createWithSong = song.id; renameTarget = null; addSong = null; nameDialog = true
        }) { id -> onAddToPlaylist(id, song.id); addSong = null }
    }
    actionsSong?.let { song ->
        SongActionsDialog(song, section == 2 && playlist?.songIds?.contains(song.id) == true,
            { actionsSong = null },
            { addSong = song; actionsSong = null },
            { playlist?.let { onRemoveFromPlaylist(it.id, song.id) }; actionsSong = null },
            { deleteSong = song; actionsSong = null },
            { onLinkLyrics(song); actionsSong = null },
            { onSearchLyrics(song); actionsSong = null },
            { onPlayNext(song); actionsSong = null },
            { onShare(song); actionsSong = null },
            { selectSong(song); actionsSong = null; playerOpen = false },
            { styleText = musicStyle(song.genre); styleSong = song; actionsSong = null },
            canPlayNext = song.id != state.current?.id,
        )
    }
    styleSong?.let { song ->
        AlertDialog(
            onDismissRequest = { styleSong = null },
            title = { Text(stringResource(R.string.style_edit)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        stringResource(R.string.style_edit_help),
                        color = SphereMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextField(
                        value = styleText,
                        onValueChange = { styleText = it.take(40) },
                        singleLine = true,
                        label = { Text(stringResource(R.string.style_name)) },
                    )
                    if (savedStyles.isNotEmpty()) {
                        Text(
                            stringResource(R.string.saved_styles),
                            color = SphereMuted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedStyles, key = { it }) { style ->
                                Text(
                                    style,
                                    Modifier.clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (style.equals(styleText, true))
                                                MaterialTheme.colorScheme.primary
                                            else Color.White.copy(alpha = 0.055f),
                                        )
                                        .clickable { styleText = style }
                                        .padding(horizontal = 13.dp, vertical = 9.dp),
                                    color = if (style.equals(styleText, true))
                                        MaterialTheme.colorScheme.background
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (style.equals(styleText, true))
                                        FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = styleText.trim().isNotEmpty(),
                    onClick = {
                        onSongStyle(song, styleText)
                        styleSong = null
                    },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { styleSong = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    playlistMenu?.let { item ->
        AlertDialog(onDismissRequest = { playlistMenu = null }, title = { Text(item.name) },
            text = {
                Column {
                    TextButton({ renameTarget = item; nameDialog = true; playlistMenu = null }) { Text(stringResource(R.string.playlist_rename)) }
                    TextButton({ deletePlaylist = item; playlistMenu = null }) { Text(stringResource(R.string.playlist_delete)) }
                }
            }, confirmButton = { TextButton({ playlistMenu = null }) { Text(stringResource(R.string.close)) } })
    }
    deletePlaylist?.let { item ->
        AlertDialog(onDismissRequest = { deletePlaylist = null }, title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_body, item.name)) },
            confirmButton = { TextButton({ onDeletePlaylist(item.id); deletePlaylist = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deletePlaylist = null }) { Text(stringResource(R.string.cancel)) } })
    }
    deleteSong?.let { song ->
        AlertDialog(onDismissRequest = { deleteSong = null }, title = { Text(stringResource(R.string.delete_song)) },
            text = { Text(stringResource(R.string.delete_song_body, song.title)) },
            confirmButton = { TextButton({ onDeleteSong(song); deleteSong = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton({ deleteSong = null }) { Text(stringResource(R.string.cancel)) } })
    }
    state.lyricsImport?.let { target ->
        CopiedLyricsDialog(target, state.lyricsSaving, onCancelLyricsImport, onPasteLyrics, onSaveCopiedLyrics)
    }
    if (batchPicker) PlaylistPicker(state.playlists, { batchPicker = false }, {
        batchPicker = false; batchCreate = true; renameTarget = null; nameDialog = true
    }) { id ->
        onAddManyToPlaylist(id, selectedSongs.map { it.id }); selectedIds = longArrayOf(); batchPicker = false
    }
    if (batchDelete) AlertDialog(
        onDismissRequest = { batchDelete = false },
        title = { Text(stringResource(R.string.delete_song)) },
        text = { Text(stringResource(R.string.delete_many_confirm, selectedSongs.size)) },
        confirmButton = { TextButton({
            onDeleteSongs(selectedSongs); batchDelete = false; selectedIds = longArrayOf()
        }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ batchDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun EmptyState(title: Int, body: Int?, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Column(
        modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.MusicNote, null, Modifier.size(60.dp), tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (body != null) Text(stringResource(body), color = SphereMuted, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        action()
    }
}

@Composable
private fun LibraryShowcase(
    song: Song,
    continuing: Boolean,
    songCount: Int,
    favoriteCount: Int,
    playlistCount: Int,
    onPlay: (Song) -> Unit,
    onFavorites: () -> Unit,
    onPlaylists: () -> Unit,
) {
    val settings = LocalVisualSettings.current
    val panelShape = if (settings.surfaceStyle == SurfaceStyle.SOFT) {
        RoundedCornerShape(30.dp)
    } else {
        CutCornerShape(topStart = 0.dp, topEnd = 28.dp, bottomEnd = 0.dp, bottomStart = 28.dp)
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.fillMaxWidth().height(170.dp).clip(panelShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            SphereBackground,
                            settings.accent.primary.copy(alpha = 0.34f),
                            settings.accent.secondary.copy(alpha = 0.12f),
                        ),
                    ),
                )
                .border(1.dp, settings.accent.primary.copy(alpha = 0.65f), panelShape),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawLine(
                    settings.accent.primary.copy(alpha = 0.28f),
                    Offset(0f, size.height),
                    Offset(size.width, 0f),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).padding(start = 18.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        stringResource(if (continuing) R.string.continue_listening else R.string.ready_to_play),
                        color = settings.accent.secondary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Text(
                        song.title,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        song.artist,
                        color = SphereMuted,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        Modifier.padding(top = 6.dp).clip(settings.surfaceShape(12, true))
                            .background(settings.accent.secondary).clickable { onPlay(song) }
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp), tint = SphereBackground)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.play).uppercase(), color = SphereBackground, fontWeight = FontWeight.Black)
                    }
                }
                Artwork(
                    song,
                    Modifier.size(146.dp).padding(end = 10.dp).graphicsLayer {
                        rotationZ = 5f
                        shadowElevation = 20.dp.toPx()
                    },
                    settings.surfaceShape(18, true),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            QuickCollection(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.FavoriteBorder,
                title = stringResource(R.string.favorites),
                count = pluralStringResource(R.plurals.song_count_short, favoriteCount, favoriteCount),
                onClick = onFavorites,
            )
            QuickCollection(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.PlaylistPlay,
                title = stringResource(R.string.playlists),
                count = pluralStringResource(R.plurals.playlist_count_short, playlistCount, playlistCount),
                onClick = onPlaylists,
            )
        }
        Text(
            stringResource(R.string.collection_title, songCount),
            style = MaterialTheme.typography.labelLarge,
            color = SphereMuted,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun QuickCollection(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: String,
    onClick: () -> Unit,
) {
    Row(
        modifier.height(62.dp).clip(LocalVisualSettings.current.surfaceShape(16, true))
            .background(SphereSurface)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), LocalVisualSettings.current.surfaceShape(16, true))
            .clickable(onClick = onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(count, style = MaterialTheme.typography.bodySmall, color = SphereMuted, maxLines = 1)
        }
        Icon(Icons.Rounded.ArrowForward, null, Modifier.size(18.dp), tint = SphereMuted)
    }
}

@Composable
private fun MiniPlayer(song: Song, playing: Boolean, position: () -> Long, duration: Long, onOpen: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val settings = LocalVisualSettings.current
    val accent = settings.accent.primary
    val openDescription = stringResource(R.string.open_player)
    val shape = settings.surfaceShape(18)
    Column(
        Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(shape)
            .background(SphereSurface)
            .clickable(onClickLabel = openDescription, onClick = onOpen)
            .semantics { contentDescription = openDescription },
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Artwork(song, Modifier.size(46.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis, color = SphereMuted, style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onToggle, Modifier.clip(settings.surfaceShape(99)).background(settings.accent.secondary)) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    stringResource(if (playing) R.string.pause else R.string.play), tint = SphereBackground)
            }
            IconButton(onNext) { Icon(Icons.Rounded.SkipNext, stringResource(R.string.next)) }
        }
        Canvas(Modifier.fillMaxWidth().height(3.dp)) {
            drawRect(accent.copy(alpha = 0.15f))
            val fraction = if (duration > 0) (position().toFloat() / duration).coerceIn(0f, 1f) else 0f
            drawRect(accent, size = Size(size.width * fraction, size.height))
        }
    }
}
