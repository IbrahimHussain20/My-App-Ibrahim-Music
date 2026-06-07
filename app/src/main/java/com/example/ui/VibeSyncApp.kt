package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import coil.compose.AsyncImage
import com.example.MusicViewModel
import com.example.RecommendationState
import com.example.data.SongEntity
import com.example.data.SyncLog
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.draw.scale
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.DarkRed
import com.example.ui.theme.SoftGrey
import com.example.ui.theme.CharcoalBlack
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibeSyncApp(viewModel: MusicViewModel) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf(0) }
    var isPlayerExpanded by remember { mutableStateOf(false) }

    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
                // Mini Player Bar (Grows above bottom tabs if track is chosen)
                currentTrack?.let { track ->
                    AnimatedVisibility(
                        visible = !isPlayerExpanded,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        MiniPlayerBar(
                            track = track,
                            isPlaying = isPlaying,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.skipNext() },
                            onExpand = { isPlayerExpanded = true }
                        )
                    }
                }

                // Standard YouTube Music styled bottom navigation bar
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Home", fontSize = 11.sp) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Home tab button"
                            )
                        }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("AI recommendations", fontSize = 11.sp) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                                contentDescription = "AI recommended mood tunes"
                            )
                        },
                        modifier = Modifier.testTag("nav_ai_tunes")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Library", fontSize = 11.sp) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic,
                                contentDescription = "Offline cached tracks"
                            )
                        },
                        modifier = Modifier.testTag("nav_offline_cache")
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        label = { Text("Sync Hub", fontSize = 11.sp) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == 3) Icons.Filled.SyncAlt else Icons.Outlined.SyncAlt,
                                contentDescription = "Website synchronization transitions browser"
                            )
                        },
                        modifier = Modifier.testTag("nav_sync_hub")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface,
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        ) {
            // Screen router
            when (selectedTab) {
                0 -> HomeScreen(viewModel)
                1 -> AiCuratorScreen(viewModel)
                2 -> LibraryScreen(viewModel)
                3 -> SyncHubScreen(viewModel)
            }

            // In-app Snackbar-like temporary status overlay
            toastMessage?.let { msg ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 80.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xE01E1E1E))
                        .border(1.dp, CrimsonRed.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Notification indicator",
                            tint = CrimsonRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Expands into standard gorgeous YouTube-inspired overlay sheet player!
            AnimatedVisibility(
                visible = isPlayerExpanded,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                ExpandedPlayerScreen(
                    viewModel = viewModel,
                    onCollapse = { isPlayerExpanded = false }
                )
            }
        }
    }
}

// ==================== HOME TAB SCREEN ====================
@Composable
fun HomeScreen(viewModel: MusicViewModel) {
    val allSongs by viewModel.allSongs.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val downloadProgressMap by viewModel.downloadProgressMap.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
    ) {
        item {
            // Core Branding Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(CrimsonRed),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Logo icon",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VibeSync",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = (-0.5).sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Offline Mode",
                        fontSize = 12.sp,
                        color = SoftGrey,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Switch(
                        checked = isOfflineMode,
                        onCheckedChange = { viewModel.setOfflineMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CrimsonRed,
                            checkedTrackColor = CrimsonRed.copy(alpha = 0.4f),
                            uncheckedThumbColor = Color.DarkGray,
                            uncheckedTrackColor = Color.Black
                        ),
                        modifier = Modifier
                            .scale(0.85f)
                            .testTag("offline_mode_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Carousel Section Title
            Text(
                text = "Listen Again",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Horizontal Carousel
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(allSongs.take(4)) { song ->
                    HomeCarouselItem(
                        song = song,
                        isDownloading = downloadProgressMap.containsKey(song.id),
                        downloadProgress = downloadProgressMap[song.id] ?: 0f,
                        onClick = { viewModel.selectTrack(song) },
                        onDownload = { viewModel.downloadSong(song) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Vertical list Section Title
            Text(
                text = "Quick Streaming Dashboard",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Display items matching categories
        items(allSongs) { song ->
            SongListItem(
                song = song,
                isDownloading = downloadProgressMap.containsKey(song.id),
                downloadProgress = downloadProgressMap[song.id] ?: 0f,
                onPlay = { viewModel.selectTrack(song) },
                onDownload = { viewModel.downloadSong(song) },
                onRemove = { viewModel.removeOfflineSong(song) }
            )
        }
    }
}

@Composable
fun HomeCarouselItem(
    song: SongEntity,
    isDownloading: Boolean,
    downloadProgress: Float,
    onClick: () -> Unit,
    onDownload: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                AsyncImage(
                    model = song.artworkUrl,
                    contentDescription = "Artwork image for ${song.title}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Downloader badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.7f))
                        .clickable { if (!song.isDownloaded && !isDownloading) onDownload() },
                    contentAlignment = Alignment.Center
                ) {
                    if (song.isDownloaded) {
                        Icon(
                            imageVector = Icons.Default.OfflinePin,
                            contentDescription = "offline cached",
                            tint = CrimsonRed,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isDownloading) {
                        CircularProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.size(16.dp),
                            color = CrimsonRed,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download song to cache",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = song.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = song.artist,
                fontSize = 11.sp,
                color = SoftGrey,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SongListItem(
    song: SongEntity,
    isDownloading: Boolean,
    downloadProgress: Float,
    onPlay: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onPlay() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = song.artworkUrl,
            contentDescription = "List artwork for ${song.title}",
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (song.isDownloaded) {
                    Icon(
                        imageVector = Icons.Default.OfflinePin,
                        contentDescription = "Cached badge",
                        tint = CrimsonRed,
                        modifier = Modifier
                            .size(14.dp)
                            .padding(end = 4.dp)
                    )
                }
                Text(
                    text = "${song.artist} • ${song.album}",
                    fontSize = 12.sp,
                    color = SoftGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Actions
        if (song.isDownloaded) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Remove cached file",
                    tint = SoftGrey
                )
            }
        } else if (isDownloading) {
            CircularProgressIndicator(
                progress = { downloadProgress },
                modifier = Modifier
                    .size(24.dp)
                    .padding(4.dp),
                color = CrimsonRed,
                strokeWidth = 2.dp,
            )
        } else {
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Cache track offline",
                    tint = SoftGrey
                )
            }
        }
    }
}

// ==================== MINI PLAYER COMPONENT ====================
@Composable
fun MiniPlayerBar(
    track: SongEntity,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onExpand: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable { onExpand() }
            .border(0.5.dp, Color.DarkGray.copy(alpha = 0.3f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        tonalElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = "mini artwork",
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    fontSize = 11.sp,
                    color = SoftGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Chromecast Sync simulator icon
                IconButton(onClick = onExpand) {
                    Icon(
                        imageVector = Icons.Default.CastConnected,
                        contentDescription = "Cast options",
                        tint = CrimsonRed,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.testTag("play_pause_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("next_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = "Skip track forward",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

// ==================== AI CURATOR TAB ====================
@Composable
fun AiCuratorScreen(viewModel: MusicViewModel) {
    val selectedMood by viewModel.selectedMood.collectAsState()
    val recommendationState by viewModel.recommendationState.collectAsState()
    val downloadProgressMap by viewModel.downloadProgressMap.collectAsState()

    val moods = listOf("Chill", "Study", "Energetic", "Relax", "Dreamy")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = "Gemini AI Curator",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Tailored recommendations formulated live on your criteria",
                fontSize = 13.sp,
                color = SoftGrey,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            // Select active Mood
            Text(
                text = "Choose Vibe Mood",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(moods) { mood ->
                    val isSelected = selectedMood == mood
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.fetchPersonalizedRecommendations(mood) },
                        label = { Text(mood) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonRed,
                            selectedLabelColor = Color.White,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            labelColor = SoftGrey
                        )
                    )
                }
            }

            Button(
                onClick = { viewModel.fetchPersonalizedRecommendations(selectedMood) },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gemini_recommend_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = "Sparkle")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generate AI Recommendations", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(30.dp))

            Text(
                text = "Your Smart Vibe Recommendation Feed",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // Handle states
        when (val state = recommendationState) {
            is RecommendationState.Idle -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = "music logo",
                            tint = SoftGrey.copy(alpha = 0.3f),
                            modifier = Modifier.size(60.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tap generate to load tailored songs!\nPowered directly by Gemini 3.5.",
                            fontSize = 13.sp,
                            color = SoftGrey,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is RecommendationState.Loading -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 60.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = CrimsonRed,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Consulting Gemini music experts...",
                            fontSize = 13.sp,
                            color = CrimsonRed,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            is RecommendationState.Success -> {
                if (state.songs.isEmpty()) {
                    item {
                        Text(
                            text = "No songs recommended. Try a different mood.",
                            color = SoftGrey,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(state.songs) { song ->
                        SongListItem(
                            song = song,
                            isDownloading = downloadProgressMap.containsKey(song.id),
                            downloadProgress = downloadProgressMap[song.id] ?: 0f,
                            onPlay = { viewModel.selectTrack(song) },
                            onDownload = { viewModel.downloadSong(song) },
                            onRemove = { viewModel.removeOfflineSong(song) }
                        )
                    }
                }
            }
            is RecommendationState.Error -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Gemini load error: ${state.message}",
                            color = CrimsonRed,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.fetchPersonalizedRecommendations(selectedMood) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                        ) {
                            Text("Retry Connection")
                        }
                    }
                }
            }
        }
    }
}

// ==================== OFFLINE LIBRARY TAB ====================
@Composable
fun LibraryScreen(viewModel: MusicViewModel) {
    val downloadedSongs by viewModel.downloadedSongs.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = "Cached Library",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Offline-cached collection available without internet connectivity",
                fontSize = 13.sp,
                color = SoftGrey,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            // Huge offline mode testing panel CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isOfflineMode) DarkRed.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isOfflineMode) CrimsonRed else Color.Transparent
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOfflineMode) Icons.Default.SignalWifiOff else Icons.Default.Wifi,
                        contentDescription = "Wifi indicator",
                        tint = if (isOfflineMode) CrimsonRed else Color.Green,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isOfflineMode) "Offline Mode Enabled" else "Online Streams Active",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isOfflineMode) "App is locked to local caching database." else "App streams via normal network connections.",
                            fontSize = 12.sp,
                            color = SoftGrey
                        )
                    }

                    Switch(
                        checked = isOfflineMode,
                        onCheckedChange = { viewModel.setOfflineMode(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = CrimsonRed)
                    )
                }
            }

            Text(
                text = "Local Cached Songs (${downloadedSongs.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (downloadedSongs.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 60.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = "Empty downloads spacer",
                        tint = SoftGrey.copy(alpha = 0.2f),
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Your offline library is empty!",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Browse Home or AI Curator, and hit the download icon on your favorite tracks to cache them locally for offline travel.",
                        fontSize = 12.sp,
                        color = SoftGrey,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            items(downloadedSongs) { song ->
                SongListItem(
                    song = song,
                    isDownloading = false,
                    downloadProgress = 0f,
                    onPlay = { viewModel.selectTrack(song) },
                    onDownload = {},
                    onRemove = { viewModel.removeOfflineSong(song) }
                )
            }
        }
    }
}

// ==================== SYNC HUB TAB (TRANSITIONS) ====================
@Composable
fun SyncHubScreen(viewModel: MusicViewModel) {
    var webUrlInput by remember { mutableStateOf("") }
    val syncLogs by viewModel.syncLogs.collectAsState()
    val connectedDesktopName by viewModel.connectedDesktopName.collectAsState()
    val currentTrack by viewModel.currentTrack.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = "Desktop Sync Hub",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = "Cross-platform state synchronizations for active plays",
                fontSize = 13.sp,
                color = SoftGrey,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            // Import YouTube Music State Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Desktop ➔ Mobile Sync Portal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Paste any active YouTube video URL from your desktop browser to import and resume playing right here!",
                        fontSize = 12.sp,
                        color = SoftGrey,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )

                    OutlinedTextField(
                        value = webUrlInput,
                        onValueChange = { webUrlInput = it },
                        label = { Text("https://www.youtube.com/watch?v=...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CrimsonRed,
                            cursorColor = CrimsonRed
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            viewModel.importTrackFromYoutubeUrl(webUrlInput)
                            webUrlInput = ""
                        })
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            viewModel.importTrackFromYoutubeUrl(webUrlInput)
                            webUrlInput = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("youtube_import_button")
                    ) {
                        Icon(imageVector = Icons.Default.Sync, contentDescription = "Sync capture icon")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Capture & Cast to Device")
                    }
                }
            }

            // Sync transitions setup card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Active Desktop Sync Target",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CrimsonRed.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Computer,
                                contentDescription = "Active desktop device",
                                tint = CrimsonRed
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = connectedDesktopName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "Paired sync token valid until tomorrow",
                                fontSize = 11.sp,
                                color = SoftGrey
                            )
                        }
                    }

                    currentTrack?.let {
                        Button(
                            onClick = {
                                viewModel.triggerSyncTransition("Mobile ➔ Desktop")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sync_desktop_button")
                        ) {
                            Icon(imageVector = Icons.Default.CompareArrows, contentDescription = "Transfer icon")
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Simulate Transition to Desktop")
                        }
                    }
                }
            }

            // Real WebView mini frame simulating synced state!
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .padding(bottom = 24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.4f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Globe Icon",
                                tint = CrimsonRed,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Embedded Sync Companion Portal",
                                fontSize = 11.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "https://youtube.com/music",
                            fontSize = 11.sp,
                            color = SoftGrey
                        )
                    }

                    // Native android web view loaded
                    AndroidView(
                        factory = { context ->
                            WebView(context).apply {
                                webViewClient = WebViewClient()
                                settings.javaScriptEnabled = true
                                // Enable standard YouTube loads
                                loadUrl("https://www.youtube.com")
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Sync Timeline Logs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Transfer Transitions History",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (syncLogs.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearLogHistory() }) {
                        Text("Clear", color = CrimsonRed)
                    }
                }
            }
        }

        if (syncLogs.isEmpty()) {
            item {
                Text(
                    text = "No sync transitions registered yet. Initiate cast transfers or import URLs to record activity logs.",
                    fontSize = 12.sp,
                    color = SoftGrey,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        } else {
            items(syncLogs) { log ->
                SyncLogItem(log = log)
            }
        }
    }
}

@Composable
fun SyncLogItem(log: SyncLog) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (log.direction.contains("Mobile")) Icons.Default.ArrowOutward else Icons.Default.SubdirectoryArrowLeft,
                contentDescription = "Sync arrow indicator",
                tint = if (log.direction.contains("Mobile")) CrimsonRed else Color.Cyan,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.songTitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${log.direction} • ${log.platform}",
                    fontSize = 11.sp,
                    color = SoftGrey
                )
            }

            Text(
                text = android.text.format.DateFormat.format("HH:mm:ss", log.timestamp).toString(),
                fontSize = 11.sp,
                color = SoftGrey
            )
        }
    }
}

// ==================== FULL OVERLAY EXPANDED PLAYER SCREEN ====================
@Composable
fun ExpandedPlayerScreen(
    viewModel: MusicViewModel,
    onCollapse: () -> Unit
) {
    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val playbackPercent by viewModel.playbackPercent.collectAsState()
    val currentPosMs by viewModel.currentPositionMs.collectAsState()
    val durationMs by viewModel.durationMs.collectAsState()
    val isOfflineMode by viewModel.isOfflineMode.collectAsState()
    val connectedDesktopName by viewModel.connectedDesktopName.collectAsState()

    var playerTabSelected by remember { mutableStateOf(0) } // 0: Player Controls, 1: Lyrics Sync, 2: Sync Share

    val displayPos = formatMs(currentPosMs)
    val displayDuration = formatMs(durationMs)

    currentTrack?.let { track ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
        ) {
            // Blurred background radial gradient effect for premium atmosphere as per design guidelines!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                DarkRed.copy(alpha = 0.35f),
                                Color.Black,
                                Color.Black
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCollapse) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Collapse full player screen",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "PLAYING FROM",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SoftGrey,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = if (isOfflineMode) "Offline Session Cache" else "Cloud Music Stream",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    IconButton(onClick = { playerTabSelected = 2 }) {
                        Icon(
                            imageVector = Icons.Default.CastConnected,
                            contentDescription = "Initiate cast synchronization settings",
                            tint = if (playerTabSelected == 2) CrimsonRed else Color.White
                        )
                    }
                }

                // Inner player contents
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    when (playerTabSelected) {
                        0 -> { // Default Player Art
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Card(
                                    modifier = Modifier
                                        .size(280.dp)
                                        .aspectRatio(1f),
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = CardDefaults.cardElevation(16.dp)
                                ) {
                                    Box {
                                        AsyncImage(
                                            model = track.artworkUrl,
                                            contentDescription = "Current track album artwork",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )

                                        if (track.isDownloaded) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(12.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color.Black.copy(alpha = 0.6f))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = Icons.Default.OfflinePin,
                                                        contentDescription = "offline verified badge",
                                                        tint = CrimsonRed,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "CACHED",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(32.dp))

                                Text(
                                    text = track.title,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "${track.artist} — ${track.album}",
                                    fontSize = 15.sp,
                                    color = SoftGrey,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        1 -> { // Synced Lyrics View with scrollable lines
                            Column(modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)) {
                                Text(
                                    text = "Synced Karaoke Lyrics",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonRed,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                        .padding(16.dp)
                                ) {
                                    val lyrics = track.lyrics.lines()
                                    // Identify current active lyric line based on track playhead
                                    val activeLineIndex = lyrics.indexOfLast { line ->
                                        if (line.startsWith("[")) {
                                            val timeStr = line.substring(1, 6)
                                            val parts = timeStr.split(":")
                                            if (parts.size == 2) {
                                                val m = parts[0].toIntOrNull() ?: 0
                                                val s = parts[1].toIntOrNull() ?: 0
                                                val lyricSec = (m * 60) + s
                                                (currentPosMs / 1000) >= lyricSec
                                            } else false
                                        } else false
                                    }

                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        items(lyrics.size) { i ->
                                            val line = lyrics[i]
                                            val cleanText = if (line.length > 8 && line.startsWith("[")) line.substring(8) else line
                                            val isActive = activeLineIndex == i

                                            Text(
                                                text = cleanText,
                                                fontSize = if (isActive) 18.sp else 15.sp,
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isActive) Color.White else SoftGrey.copy(alpha = 0.6f),
                                                lineHeight = 24.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        2 -> { // Synchronization Share Transfer View
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp)
                            ) {
                                Text(
                                    text = "Seamless Seamless Sync",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "Resume this current play session on your desktop browser automatically.",
                                    fontSize = 12.sp,
                                    color = SoftGrey,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )

                                Spacer(modifier = Modifier.height(20.dp))

                                // QR Code placeholder graphics as required
                                Box(
                                    modifier = Modifier
                                        .size(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Generate a custom grid representation of QR code patterns matching the selected song for extreme fidelity!
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        for (r in 0..7) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                for (c in 0..7) {
                                                    val isDark = (r == 0 && c == 0) || (r == 0 && c == 7) || (r == 7 && c == 0) ||
                                                            ((r + c) % 3 == 0) || (r == 2 && c == 4) || (r == 4 && c == 2)
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .background(if (isDark) CharcoalBlack else Color.White)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Sync Device Target",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CrimsonRed
                                        )
                                        Text(
                                            text = connectedDesktopName,
                                            fontSize = 13.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = { viewModel.triggerSyncTransition("Mobile ➔ Desktop") },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                                ) {
                                    Icon(imageVector = Icons.Default.Transform, contentDescription = "transfer link share")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Transition Play to Desktop")
                                }
                            }
                        }
                    }
                }

                // Mini-Tab Selector directly above controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    TextButton(onClick = { playerTabSelected = 0 }) {
                        Text(
                            text = "CONTROLS",
                            color = if (playerTabSelected == 0) Color.White else SoftGrey,
                            fontWeight = if (playerTabSelected == 0) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = { playerTabSelected = 1 }) {
                        Text(
                            text = "SYNC LYRICS",
                            color = if (playerTabSelected == 1) Color.White else SoftGrey,
                            fontWeight = if (playerTabSelected == 1) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = { playerTabSelected = 2 }) {
                        Text(
                            text = "WEB SYNC",
                            color = if (playerTabSelected == 2) Color.White else SoftGrey,
                            fontWeight = if (playerTabSelected == 2) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }

                // Interactive Progress Slider and playhead times
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = playbackPercent,
                        onValueChange = { viewModel.seekTo(it) },
                        colors = SliderDefaults.colors(
                            thumbColor = CrimsonRed,
                            activeTrackColor = CrimsonRed,
                            inactiveTrackColor = Color.DarkGray
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("music_progress_slider")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = displayPos,
                            fontSize = 12.sp,
                            color = SoftGrey
                        )
                        Text(
                            text = displayDuration,
                            fontSize = 12.sp,
                            color = SoftGrey
                        )
                    }
                }

                // Bottom Core Play/Pause controls row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Loop Mode indicator
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Shuffle toggle",
                            tint = SoftGrey,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Prev track button
                    IconButton(
                        onClick = { viewModel.skipPrev() },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // Main big play pause button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { viewModel.togglePlayPause() }
                            .testTag("play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = "Center play control",
                            tint = Color.Black,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    // Next track button
                    IconButton(
                        onClick = { viewModel.skipNext() },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Skip current track",
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    // Sound queue
                    IconButton(onClick = {}) {
                        Icon(
                            imageVector = Icons.Default.QueueMusic,
                            contentDescription = "Sound Playlist queue",
                            tint = SoftGrey,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

// Format media Milliseconds to clock string (02:45)
private fun formatMs(ms: Int): String {
    val totalSec = ms / 1000
    val minutes = totalSec / 60
    val seconds = totalSec % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
