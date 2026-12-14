package net.kdt.pojavlaunch.astraforge.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import net.kdt.pojavlaunch.R
import net.kdt.pojavlaunch.astraforge.music.AstraForgeMusicController
import net.kdt.pojavlaunch.astraforge.music.AstraForgeMusicDownloader
import net.kdt.pojavlaunch.astraforge.music.AstraForgeMusicStorage
import net.kdt.pojavlaunch.astraforge.music.MusicArtworkImage
import net.kdt.pojavlaunch.astraforge.music.MusicDownloadItem
import net.kdt.pojavlaunch.astraforge.music.MusicDownloadStatus
import net.kdt.pojavlaunch.astraforge.music.MusicPlaybackState
import net.kdt.pojavlaunch.astraforge.music.MusicPlaylist
import net.kdt.pojavlaunch.astraforge.music.MusicSectionTab
import net.kdt.pojavlaunch.astraforge.music.MusicSkipNextIcon
import net.kdt.pojavlaunch.astraforge.music.MusicSkipPreviousIcon
import net.kdt.pojavlaunch.astraforge.music.MusicSortMode
import net.kdt.pojavlaunch.astraforge.music.MusicSpeakerIcon
import net.kdt.pojavlaunch.astraforge.music.MusicTrack
import net.kdt.pojavlaunch.astraforge.music.formatDuration
import net.kdt.pojavlaunch.astraforge.music.formatDurationMs
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSpacing
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeSurface
import net.kdt.pojavlaunch.astraforge.theme.AstraForgeThemeManager

@Composable
fun MusicsScreen(activity: FragmentActivity) {
    val context = LocalContext.current
    val accent = AstraForgeThemeManager.currentAccent()

    LaunchedEffect(Unit) {
        AstraForgeMusicController.attach(context)
    }

    var showSortWindow by remember { mutableStateOf(false) }
    var saveTargetTrack by remember { mutableStateOf<MusicTrack?>(null) }
    var showDownloadsWindow by remember { mutableStateOf(false) }
    var showCreatePlaylistOnly by remember { mutableStateOf(false) }

    val selectedTab = AstraForgeMusicController.selectedTab
    val query = AstraForgeMusicController.searchQuery
    val sortMode = AstraForgeMusicController.sortMode
    val searchPage = AstraForgeMusicController.searchPage
    val isSearching = AstraForgeMusicController.isSearching
    val searchError = AstraForgeMusicController.searchError
    val playback = AstraForgeMusicController.playbackState
    val playlists = AstraForgeMusicController.playlists
    val downloadedTracks = AstraForgeMusicController.downloadedTracks
    val exportedTracks = AstraForgeMusicController.exportedTracks
    val activeDownloadCount = AstraForgeMusicDownloader.activeCount()
    val musicsFolder = remember { AstraForgeMusicStorage.musicsDir(context).absolutePath }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── LEFT PANE: Glassmorphic Library & Search ────────────────────────────────────────────
        Surface(
            modifier = Modifier
                .weight(0.58f)
                .fillMaxHeight(),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                AstraForgeSurface.panel.copy(alpha = 0.84f),
                                AstraForgeSurface.panelTrack.copy(alpha = 0.88f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Header row: Music's + Folder + Downloads / Sort pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Music's",
                            color = AstraForgeSurface.textPrimary,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        Text(
                            "Folder: $musicsFolder",
                            color = AstraForgeSurface.textSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LauncherGlassPillButton(
                        iconRes = R.drawable.astraforge_ic_download,
                        label = if (activeDownloadCount > 0) "Downloads ($activeDownloadCount)" else "Downloads",
                        highlighted = activeDownloadCount > 0,
                        accent = accent,
                        onClick = { showDownloadsWindow = true }
                    )
                    LauncherGlassPillButton(
                        iconRes = R.drawable.astraforge_ic_sort,
                        label = "Sort: ${sortMode.label}",
                        highlighted = false,
                        accent = accent,
                        onClick = { showSortWindow = true }
                    )
                }

                // Pill Search Bar (search query preserved across tab switches)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    color = Color(0x28FFFFFF),
                    border = BorderStroke(1.dp, Color(0x38FFFFFF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.astraforge_ic_search),
                            contentDescription = "Search",
                            tint = Color(0xCCFFFFFF),
                            modifier = Modifier.size(16.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    "Search songs or artists…",
                                    color = Color(0xAAFFFFFF),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { AstraForgeMusicController.searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(color = AstraForgeSurface.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    AstraForgeMusicController.selectedTab = MusicSectionTab.SONGS
                                    AstraForgeMusicController.submitSearch()
                                }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (query.isNotEmpty()) {
                            Text(
                                "Clear",
                                color = Color(0xCCFFFFFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        AstraForgeMusicController.searchQuery = ""
                                        AstraForgeMusicController.submitSearch("")
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent,
                                onClick = {
                                    AstraForgeMusicController.selectedTab = MusicSectionTab.SONGS
                                    AstraForgeMusicController.submitSearch()
                                }
                            ) {
                                Text(
                                    "Search",
                                    color = AstraForgeSurface.onAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Segmented Pill Tabs: Songs | Playlists (N) | Downloaded (N) | Exported (N)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicSectionTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        val label = when (tab) {
                            MusicSectionTab.SONGS -> "Songs"
                            MusicSectionTab.PLAYLISTS -> "Playlists (${playlists.count { !it.isBuiltIn }})"
                            MusicSectionTab.DOWNLOADED -> "Downloaded (${downloadedTracks.size})"
                            MusicSectionTab.EXPORTED -> "Exported (${exportedTracks.size})"
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) accent else Color(0x26FFFFFF),
                            border = if (selected) null else BorderStroke(1.dp, Color(0x36FFFFFF)),
                            onClick = {
                                AstraForgeMusicController.selectedTab = tab
                                if (tab == MusicSectionTab.EXPORTED || tab == MusicSectionTab.DOWNLOADED) {
                                    AstraForgeMusicController.refreshLibrary(context)
                                }
                            }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) AstraForgeSurface.onAccent else AstraForgeSurface.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Main Scrollable Track / Playlist / Offline List
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        MusicSectionTab.SONGS -> {
                            when {
                                isSearching && searchPage.tracks.isEmpty() -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(color = accent)
                                            Text("Loading songs…", color = AstraForgeSurface.textSecondary, fontSize = 12.sp)
                                        }
                                    }
                                }
                                searchError != null && searchPage.tracks.isEmpty() -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(searchError, color = AstraForgeSurface.danger, fontSize = 13.sp, textAlign = TextAlign.Center)
                                            Button(
                                                onClick = { AstraForgeMusicController.loadSearchPage(AstraForgeMusicController.currentPage) },
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent)
                                            ) { Text("Retry", fontWeight = FontWeight.Bold) }
                                        }
                                    }
                                }
                                searchPage.tracks.isEmpty() -> {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("No songs matched that search.", color = AstraForgeSurface.textSecondary, fontSize = 13.sp)
                                    }
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(searchPage.tracks, key = { it.id }) { track ->
                                            LauncherTrackCard(
                                                track = track,
                                                isCurrent = playback.currentTrack?.id == track.id,
                                                isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                                                isDownloaded = AstraForgeMusicController.isTrackDownloaded(track.id),
                                                downloadItem = AstraForgeMusicDownloader.items[track.id],
                                                accent = accent,
                                                onPlay = {
                                                    if (playback.currentTrack?.id == track.id) {
                                                        AstraForgeMusicController.togglePlayPause(context)
                                                    } else {
                                                        AstraForgeMusicController.playTrack(context, track, searchPage.tracks)
                                                    }
                                                },
                                                onAddPlaylist = { saveTargetTrack = track },
                                                onDownload = { AstraForgeMusicController.downloadTrack(context, track) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        MusicSectionTab.PLAYLISTS -> {
                            val opened = playlists.firstOrNull { it.id == AstraForgeMusicController.openedPlaylistId }
                            if (opened != null) {
                                val filteredTracks = filterByQuery(opened.tracks, query)
                                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TextButton(onClick = { AstraForgeMusicController.openedPlaylistId = null }) {
                                            Text("‹ Playlists", color = accent, fontWeight = FontWeight.Bold)
                                        }
                                        Text(
                                            "${opened.name} (${opened.tracks.size})",
                                            color = AstraForgeSurface.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (opened.tracks.isNotEmpty()) {
                                            Button(
                                                onClick = { AstraForgeMusicController.playPlaylist(context, opened) },
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) { Text("Play all", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                        }
                                        if (!opened.isBuiltIn) {
                                            TextButton(onClick = { AstraForgeMusicController.deletePlaylist(context, opened.id) }) {
                                                Text("Delete", color = AstraForgeSurface.danger, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                    if (filteredTracks.isEmpty()) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text("No songs in this playlist yet.", color = AstraForgeSurface.textSecondary, fontSize = 12.sp)
                                        }
                                    } else {
                                        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(filteredTracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                                                LauncherTrackCard(
                                                    track = track,
                                                    isCurrent = playback.currentTrack?.id == track.id,
                                                    isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                                                    isDownloaded = track.localPath != null || AstraForgeMusicController.isTrackDownloaded(track.id),
                                                    downloadItem = AstraForgeMusicDownloader.items[track.id],
                                                    accent = accent,
                                                    onPlay = { AstraForgeMusicController.playPlaylist(context, opened, idx) },
                                                    onAddPlaylist = { saveTargetTrack = track },
                                                    onDownload = if (track.localPath == null) {
                                                        { AstraForgeMusicController.downloadTrack(context, track) }
                                                    } else null,
                                                    onRemoveFromPlaylist = if (!opened.isBuiltIn) {
                                                        { AstraForgeMusicController.removeTrackFromPlaylist(context, opened.id, track.id) }
                                                    } else null
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Your playlists (offline & online)", color = AstraForgeSurface.textSecondary, fontSize = 12.sp)
                                        Button(
                                            onClick = { showCreatePlaylistOnly = true },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) { Text("+ New playlist", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                                    }
                                    val visiblePlaylists = if (query.isBlank()) playlists
                                    else playlists.filter { it.name.contains(query, ignoreCase = true) || it.tracks.any { t -> t.title.contains(query, true) } }
                                    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(visiblePlaylists, key = { it.id }) { pl ->
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0x26FFFFFF),
                                                border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                                                onClick = { AstraForgeMusicController.openedPlaylistId = pl.id }
                                            ) {
                                                Row(
                                                    Modifier.fillMaxWidth().padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    MusicArtworkImage(pl.tracks.firstOrNull()?.artworkUrl, size = 44.dp, radius = 10.dp, tint = accent)
                                                    Column(Modifier.weight(1f)) {
                                                        Text(pl.name, color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        Text(
                                                            "${pl.tracks.size} song${if (pl.tracks.size == 1) "" else "s"}" +
                                                                if (pl.id == MusicPlaylist.ID_DOWNLOADED || pl.id == MusicPlaylist.ID_EXPORTED) " · Offline ready" else "",
                                                            color = AstraForgeSurface.textSecondary,
                                                            fontSize = 11.sp
                                                        )
                                                    }
                                                    if (pl.tracks.isNotEmpty()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(34.dp)
                                                                .clip(CircleShape)
                                                                .background(accent)
                                                                .clickable { AstraForgeMusicController.playPlaylist(context, pl) },
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(R.drawable.astraforge_ic_play_arrow_filled),
                                                                contentDescription = "Play playlist",
                                                                tint = AstraForgeSurface.onAccent,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        MusicSectionTab.DOWNLOADED -> {
                            val items = filterByQuery(downloadedTracks, query)
                            val playlist = playlists.firstOrNull { it.id == MusicPlaylist.ID_DOWNLOADED }
                            OfflineCollectionBody(
                                emptyMessage = "No downloaded songs yet. Tap the download icon on any song to listen offline.",
                                tracks = items,
                                playlist = playlist,
                                playback = playback,
                                accent = accent,
                                onPlay = { idx ->
                                    if (playlist != null) AstraForgeMusicController.playTrack(context, items[idx], items, playlist)
                                    else AstraForgeMusicController.playTrack(context, items[idx], items)
                                },
                                onAddPlaylist = { saveTargetTrack = it },
                                onRefresh = { AstraForgeMusicController.refreshLibrary(context) }
                            )
                        }

                        MusicSectionTab.EXPORTED -> {
                            val items = filterByQuery(exportedTracks, query)
                            val playlist = playlists.firstOrNull { it.id == MusicPlaylist.ID_EXPORTED }
                            OfflineCollectionBody(
                                emptyMessage = "Put .mp3 / .m4a / .ogg / .flac / .wav files into:\n$musicsFolder\nThey will appear here automatically.",
                                tracks = items,
                                playlist = playlist,
                                playback = playback,
                                accent = accent,
                                onPlay = { idx ->
                                    if (playlist != null) AstraForgeMusicController.playTrack(context, items[idx], items, playlist)
                                    else AstraForgeMusicController.playTrack(context, items[idx], items)
                                },
                                onAddPlaylist = { saveTargetTrack = it },
                                onRefresh = { AstraForgeMusicController.refreshLibrary(context) }
                            )
                        }
                    }
                }

                // Slim Left-Aligned Pagination Strip for Songs tab (leaves maximum room for scrolling)
                if (selectedTab == MusicSectionTab.SONGS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (searchPage.hasPrev) Color(0x20FFFFFF) else Color.Transparent)
                                .clickable(enabled = searchPage.hasPrev && !isSearching) {
                                    AstraForgeMusicController.previousPage()
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Previous",
                                color = if (searchPage.hasPrev) accent else AstraForgeSurface.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Page ${AstraForgeMusicController.currentPage}",
                            color = AstraForgeSurface.textSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (searchPage.hasNext) Color(0x20FFFFFF) else Color.Transparent)
                                .clickable(enabled = searchPage.hasNext && !isSearching) {
                                    AstraForgeMusicController.nextPage()
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Next",
                                color = if (searchPage.hasNext) accent else AstraForgeSurface.textMuted,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // ── RIGHT PANE: Obsidian Glass Now Playing Card ─────────────────────────────────────────
        Surface(
            modifier = Modifier
                .weight(0.42f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, Color(0x36FFFFFF))
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xD610202D),
                                Color(0xEA09121A)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val artSize = (maxHeight * 0.30f).coerceIn(66.dp, 128.dp)
                val current = playback.currentTrack

                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top label
                    Text(
                        text = if (playback.isBuffering) "BUFFERING…" else "NOW PLAYING",
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.6.sp
                    )

                    // Centerpiece Artwork with warm ambient glow
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(artSize + 16.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = if (current != null) 0.28f else 0.14f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        MusicArtworkImage(
                            artworkUrl = current?.artworkUrl,
                            size = artSize,
                            radius = 18.dp,
                            tint = accent,
                            targetPx = 320
                        )
                    }

                    // Track Title + Artist
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = current?.title ?: "Nothing Playing",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = current?.artist ?: "Pick a song on the left",
                            color = Color(0xB8FFFFFF),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Isolated Seek Slider + Timestamps (per-second ticks only recompose this row)
                    LauncherNowPlayingSeekBar(current = current, accent = accent)

                    // Transport Row: [-10s / Rewind] [Prev] [Big Play/Pause] [+10s] [Next]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(enabled = current != null) { AstraForgeMusicController.rewind(context) },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.astraforge_ic_refresh),
                                contentDescription = "Rewind 10s",
                                tint = if (current != null) Color.White else Color(0x55FFFFFF),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(enabled = current != null) { AstraForgeMusicController.previousTrack(context) },
                            contentAlignment = Alignment.Center
                        ) {
                            MusicSkipPreviousIcon(
                                tint = if (current != null) Color.White else Color(0x55FFFFFF),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(48.dp),
                            onClick = { AstraForgeMusicController.togglePlayPause(context) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(
                                        if (playback.isPlaying) R.drawable.astraforge_ic_pause else R.drawable.astraforge_ic_play_arrow_filled
                                    ),
                                    contentDescription = if (playback.isPlaying) "Pause" else "Play",
                                    tint = AstraForgeSurface.onAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x28FFFFFF),
                            border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                            onClick = { AstraForgeMusicController.fastForward(context) }
                        ) {
                            Text(
                                "+10s",
                                color = if (current != null) Color.White else Color(0x66FFFFFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(enabled = current != null) { AstraForgeMusicController.nextTrack(context) },
                            contentAlignment = Alignment.Center
                        ) {
                            MusicSkipNextIcon(
                                tint = if (current != null) Color.White else Color(0x55FFFFFF),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Volume Slider Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    AstraForgeMusicController.setVolume(context, if (playback.volume > 0f) 0f else 0.85f)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            MusicSpeakerIcon(
                                muted = playback.volume <= 0f,
                                tint = Color(0xDDFFFFFF),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                "Vol ${(playback.volume * 100).toInt()}%",
                                color = Color(0xDDFFFFFF),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Slider(
                            value = playback.volume,
                            onValueChange = { AstraForgeMusicController.setVolume(context, it) },
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp),
                            colors = SliderDefaults.colors(
                                thumbColor = accent,
                                activeTrackColor = accent,
                                inactiveTrackColor = Color(0x36FFFFFF)
                            )
                        )
                    }

                    // Bottom Action Pills: Download + Share
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val currentDownload = current?.let { AstraForgeMusicDownloader.items[it.id] }
                        val isCurrentDownloaded = current != null &&
                            (current.localPath != null || AstraForgeMusicController.isTrackDownloaded(current.id))
                        val downloadLabel = when {
                            current == null -> "Download"
                            currentDownload?.status == MusicDownloadStatus.DOWNLOADING ||
                                currentDownload?.status == MusicDownloadStatus.QUEUED ->
                                "${(currentDownload.progress * 100).toInt()}%"
                            isCurrentDownloaded -> "Offline"
                            else -> "Download"
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = Color(0x22FFFFFF),
                            border = BorderStroke(1.dp, Color(0x38FFFFFF)),
                            onClick = {
                                val track = current ?: return@Surface
                                if (!isCurrentDownloaded &&
                                    currentDownload?.status != MusicDownloadStatus.DOWNLOADING
                                ) {
                                    AstraForgeMusicController.downloadTrack(context, track)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(
                                        if (isCurrentDownloaded) R.drawable.astraforge_ic_check else R.drawable.astraforge_ic_download
                                    ),
                                    contentDescription = null,
                                    tint = if (isCurrentDownloaded) accent else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    downloadLabel,
                                    color = if (isCurrentDownloaded) accent else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = Color(0x22FFFFFF),
                            border = BorderStroke(1.dp, Color(0x38FFFFFF)),
                            onClick = {
                                val track = current ?: return@Surface
                                val shareText = "Listening to \"${track.title}\" by ${track.artist} on AstraForge Launcher"
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, track.title)
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    activity.startActivity(Intent.createChooser(shareIntent, "Share song"))
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.astraforge_ic_share_filled),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(
                                    "Share",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // ── Dialogs ─────────────────────────────────────────────────────────────────────────────────

    if (showSortWindow) {
        Dialog(onDismissRequest = { showSortWindow = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AstraForgeSurface.panel,
                border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sort by", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                    MusicSortMode.entries.forEach { mode ->
                        val picked = mode == sortMode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) accent.copy(alpha = 0.22f) else AstraForgeSurface.panelRaised,
                            onClick = {
                                showSortWindow = false
                                AstraForgeMusicController.selectedTab = MusicSectionTab.SONGS
                                AstraForgeMusicController.selectSort(mode)
                            }
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(mode.label, color = AstraForgeSurface.textPrimary, fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium)
                                if (picked) Text("Active", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    TextButton(onClick = { showSortWindow = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close", color = AstraForgeSurface.textSecondary)
                    }
                }
            }
        }
    }

    saveTargetTrack?.let { target ->
        SaveToPlaylistDialog(
            track = target,
            playlists = playlists.filterNot { it.isBuiltIn },
            accent = accent,
            onDismiss = { saveTargetTrack = null },
            onSelectPlaylist = { pl ->
                AstraForgeMusicController.addTrackToPlaylist(context, pl.id, target)
                Toast.makeText(context, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                saveTargetTrack = null
            },
            onCreateAndAdd = { name ->
                val created = AstraForgeMusicController.createPlaylistAndAdd(context, name, target)
                Toast.makeText(context, "Created \"${created.name}\" and added song", Toast.LENGTH_SHORT).show()
                saveTargetTrack = null
            }
        )
    }

    if (showCreatePlaylistOnly) {
        CreatePlaylistDialog(
            accent = accent,
            onDismiss = { showCreatePlaylistOnly = false },
            onCreate = { name ->
                val created = AstraForgeMusicController.createPlaylistAndAdd(context, name, null)
                Toast.makeText(context, "Created \"${created.name}\"", Toast.LENGTH_SHORT).show()
                showCreatePlaylistOnly = false
            }
        )
    }

    if (showDownloadsWindow) {
        val downloads = AstraForgeMusicDownloader.allItems()
        Dialog(onDismissRequest = { showDownloadsWindow = false }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = AstraForgeSurface.panel,
                border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Music Downloads", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                        if (downloads.any { it.status == MusicDownloadStatus.COMPLETED || it.status == MusicDownloadStatus.FAILED }) {
                            TextButton(onClick = { AstraForgeMusicDownloader.clearCompleted() }) {
                                Text("Clear finished", color = accent, fontSize = 11.sp)
                            }
                        }
                    }
                    if (downloads.isEmpty()) {
                        Text(
                            "No active or recent downloads. Tap Download on any song to save it to musics/ for offline playback.",
                            color = AstraForgeSurface.textSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(downloads, key = { it.track.id }) { item ->
                                    Surface(shape = RoundedCornerShape(12.dp), color = AstraForgeSurface.panelRaised) {
                                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                MusicArtworkImage(item.track.artworkUrl, size = 34.dp, radius = 8.dp, tint = accent)
                                                Column(Modifier.weight(1f)) {
                                                    Text(item.track.title, color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    val label = when (item.status) {
                                                        MusicDownloadStatus.QUEUED -> "Queued…"
                                                        MusicDownloadStatus.DOWNLOADING -> "Downloading ${(item.progress * 100).toInt()}%"
                                                        MusicDownloadStatus.COMPLETED -> "Saved to Downloaded (offline ready)"
                                                        MusicDownloadStatus.FAILED -> item.error ?: "Failed"
                                                    }
                                                    Text(label, color = if (item.status == MusicDownloadStatus.FAILED) AstraForgeSurface.danger else AstraForgeSurface.textSecondary, fontSize = 10.sp)
                                                }
                                                if (item.status == MusicDownloadStatus.FAILED) {
                                                    TextButton(onClick = { AstraForgeMusicController.downloadTrack(context, item.track) }) {
                                                        Text("Retry", color = accent, fontSize = 11.sp)
                                                    }
                                                }
                                            }
                                            LinearProgressIndicator(
                                                progress = { item.progress.coerceIn(0f, 1f) },
                                                modifier = Modifier.fillMaxWidth(),
                                                color = if (item.status == MusicDownloadStatus.FAILED) AstraForgeSurface.danger else accent,
                                                trackColor = AstraForgeSurface.panelTrack
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    TextButton(onClick = { showDownloadsWindow = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Close", color = AstraForgeSurface.textSecondary)
                    }
                }
            }
        }
    }
}

private fun filterByQuery(tracks: List<MusicTrack>, query: String): List<MusicTrack> {
    val clean = query.trim()
    if (clean.isEmpty()) return tracks
    return tracks.filter {
        it.title.contains(clean, ignoreCase = true) || it.artist.contains(clean, ignoreCase = true)
    }
}

@Composable
private fun LauncherGlassPillButton(
    iconRes: Int,
    label: String,
    highlighted: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) accent.copy(alpha = 0.24f) else Color(0x28FFFFFF),
        border = BorderStroke(1.dp, if (highlighted) accent else Color(0x38FFFFFF)),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = if (highlighted) accent else Color.White,
                modifier = Modifier.size(13.dp)
            )
            Text(
                label,
                color = if (highlighted) accent else Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OfflineCollectionBody(
    emptyMessage: String,
    tracks: List<MusicTrack>,
    playlist: MusicPlaylist?,
    playback: MusicPlaybackState,
    accent: Color,
    onPlay: (Int) -> Unit,
    onAddPlaylist: (MusicTrack) -> Unit,
    onRefresh: () -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                if (tracks.isNotEmpty()) "${tracks.size} offline song${if (tracks.size == 1) "" else "s"}" else "Offline music",
                color = AstraForgeSurface.textSecondary,
                fontSize = 12.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onRefresh) { Text("Refresh folder", color = accent, fontSize = 11.sp) }
                if (tracks.isNotEmpty() && playlist != null) {
                    val context = LocalContext.current
                    Button(
                        onClick = { AstraForgeMusicController.playTrack(context, tracks.first(), tracks, playlist) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("Play all", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (tracks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(emptyMessage, color = AstraForgeSurface.textSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(tracks, key = { idx, t -> "${t.id}_$idx" }) { idx, track ->
                    LauncherTrackCard(
                        track = track,
                        isCurrent = playback.currentTrack?.id == track.id,
                        isPlaying = playback.currentTrack?.id == track.id && playback.isPlaying,
                        isDownloaded = true,
                        downloadItem = null,
                        accent = accent,
                        onPlay = { onPlay(idx) },
                        onAddPlaylist = { onAddPlaylist(track) },
                        onDownload = null
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherTrackCard(
    track: MusicTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    downloadItem: MusicDownloadItem?,
    accent: Color,
    onPlay: () -> Unit,
    onAddPlaylist: () -> Unit,
    onDownload: (() -> Unit)?,
    onRemoveFromPlaylist: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) accent.copy(alpha = 0.18f) else Color(0x28FFFFFF),
        border = BorderStroke(1.dp, if (isCurrent) accent.copy(alpha = 0.72f) else Color(0x2CFFFFFF)),
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MusicArtworkImage(track.artworkUrl, size = 46.dp, radius = 10.dp, tint = accent)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    track.title,
                    color = AstraForgeSurface.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = buildString {
                    append(track.artist)
                    if (track.durationSec > 0) {
                        append(" · ")
                        append(formatDuration(track.durationSec))
                    }
                    if (track.playCount > 0) {
                        append(" · ")
                        append(formatPlays(track.playCount))
                    }
                }
                Text(
                    meta,
                    color = AstraForgeSurface.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // "+" add-to-playlist circular icon
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.22f))
                    .clickable(onClick = onAddPlaylist),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.astraforge_ic_add),
                    contentDescription = "Add to playlist",
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }

            // Download / Offline / Progress circular icon
            if (onDownload != null) {
                when {
                    downloadItem?.status == MusicDownloadStatus.DOWNLOADING ||
                        downloadItem?.status == MusicDownloadStatus.QUEUED -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0x28FFFFFF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${(downloadItem.progress * 100).toInt()}%",
                                color = accent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    isDownloaded -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.astraforge_ic_check),
                                contentDescription = "Offline ready",
                                tint = accent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0x22FFFFFF))
                                .clickable(onClick = onDownload),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.astraforge_ic_download),
                                contentDescription = "Download",
                                tint = Color(0xDDFFFFFF),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (onRemoveFromPlaylist != null) {
                TextButton(
                    onClick = onRemoveFromPlaylist,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("Remove", color = AstraForgeSurface.danger, fontSize = 10.sp)
                }
            }

            // Circular accent Play / Pause button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        if (isPlaying) R.drawable.astraforge_ic_pause else R.drawable.astraforge_ic_play_arrow_filled
                    ),
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = AstraForgeSurface.onAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SaveToPlaylistDialog(
    track: MusicTrack,
    playlists: List<MusicPlaylist>,
    accent: Color,
    onDismiss: () -> Unit,
    onSelectPlaylist: (MusicPlaylist) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var creating by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AstraForgeSurface.panel,
            border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Save to Playlist", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Text("${track.title} · ${track.artist}", color = AstraForgeSurface.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

                if (!creating) {
                    Button(
                        onClick = { creating = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent)
                    ) {
                        Text("+ Make new playlist", fontWeight = FontWeight.Bold)
                    }
                    if (playlists.isEmpty()) {
                        Text("No custom playlists yet.", color = AstraForgeSurface.textSecondary, fontSize = 12.sp)
                    } else {
                        Column(Modifier.fillMaxWidth().heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(playlists, key = { it.id }) { pl ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = AstraForgeSurface.panelRaised,
                                        onClick = { onSelectPlaylist(pl) }
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(pl.name, color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                            Text("${pl.tracks.size} songs", color = AstraForgeSurface.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AstraForgeSurface.panelRaised,
                        border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
                    ) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (newName.isEmpty()) Text("Playlist name…", color = AstraForgeSurface.textSecondary, fontSize = 13.sp)
                            BasicTextField(
                                value = newName,
                                onValueChange = { newName = it.take(60) },
                                singleLine = true,
                                textStyle = TextStyle(color = AstraForgeSurface.textPrimary, fontSize = 13.sp),
                                cursorBrush = SolidColor(accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { creating = false }) { Text("Back", color = AstraForgeSurface.textSecondary) }
                        Button(
                            onClick = { onCreateAndAdd(newName.ifBlank { "My Playlist" }) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent)
                        ) { Text("Create & Add", fontWeight = FontWeight.Bold) }
                    }
                }

                if (!creating) {
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text("Cancel", color = AstraForgeSurface.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePlaylistDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = AstraForgeSurface.panel,
            border = BorderStroke(1.dp, AstraForgeSurface.borderSoft)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create Playlist", color = AstraForgeSurface.textPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AstraForgeSurface.panelRaised,
                    border = BorderStroke(AstraForgeSpacing.hairline, AstraForgeSurface.borderSoft)
                ) {
                    Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)) {
                        if (name.isEmpty()) Text("Playlist name…", color = AstraForgeSurface.textSecondary, fontSize = 13.sp)
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it.take(60) },
                            singleLine = true,
                            textStyle = TextStyle(color = AstraForgeSurface.textPrimary, fontSize = 13.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = AstraForgeSurface.textSecondary) }
                    Button(
                        onClick = { onCreate(name.ifBlank { "My Playlist" }) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = AstraForgeSurface.onAccent)
                    ) { Text("Create", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun LauncherNowPlayingSeekBar(current: MusicTrack?, accent: Color) {
    val context = LocalContext.current
    val posMs = AstraForgeMusicController.playbackPositionMs
    val durMs = AstraForgeMusicController.playbackDurationMs
    val totalMs = (durMs.takeIf { it > 0L } ?: ((current?.durationSec ?: 0) * 1000L)).coerceAtLeast(1L)
    var scrubbingFraction by remember(current?.id) { mutableStateOf<Float?>(null) }
    val progressFraction = scrubbingFraction
        ?: (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val displayPosMs = if (scrubbingFraction != null) {
        (scrubbingFraction!! * totalMs).toLong()
    } else {
        posMs
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (current != null) formatDurationMs(displayPosMs) else "0:00",
                color = Color(0xBBFFFFFF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (current != null) formatDurationMs(totalMs) else "0:00",
                color = Color(0xBBFFFFFF),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Slider(
            value = if (current != null) progressFraction else 0f,
            enabled = current != null,
            onValueChange = { scrubbingFraction = it.coerceIn(0f, 1f) },
            onValueChangeFinished = {
                val target = ((scrubbingFraction ?: progressFraction) * totalMs).toLong()
                scrubbingFraction = null
                AstraForgeMusicController.seekTo(context, target)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color(0x36FFFFFF),
                disabledThumbColor = Color(0x55FFFFFF),
                disabledActiveTrackColor = Color(0x33FFFFFF)
            )
        )
    }
}

private fun formatPlays(plays: Long): String = when {
    plays >= 1_000_000L -> "%.1fM plays".format(plays / 1_000_000.0)
    plays >= 1_000L -> "%.1fK plays".format(plays / 1_000.0)
    else -> "$plays plays"
}
