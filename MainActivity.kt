package com.xmusic.app

import android.content.ComponentName
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import java.util.UUID

private val Ink = Color(0xFF100A19)
private val Panel = Color(0xFF21172E)
private val Lavender = Color(0xFFC4A7F5)
private val Muted = Color(0xFFB5A8C5)

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ controller = future.get() }, MoreExecutors.directExecutor())

        setContent {
            XMusicApp(
                onAddTracks = { uris ->
                    val items = uris.map { uri ->
                        contentResolver.takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        val name = queryDisplayName(uri)
                        MediaItem.Builder()
                            .setUri(uri)
                            .setMediaId(uri.toString())
                            .setMediaMetadata(
                                MediaMetadata.Builder().setTitle(name).setArtist("ملف من جهازك").build()
                            ).build()
                    }
                    controller?.setMediaItems(items)
                    controller?.prepare()
                    controller?.play()
                },
                player = controller
            )
        }
    }

    private fun queryDisplayName(uri: android.net.Uri): String {
        var name = "مقطع صوتي"
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) name = c.getString(0) ?: name }
        return name.substringBeforeLast('.', name)
    }

    override fun onDestroy() {
        controller?.release()
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun XMusicApp(onAddTracks: (List<android.net.Uri>) -> Unit, player: MediaController?) {
    var welcomeDone by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    var tracks by remember { mutableStateOf(listOf<Track>()) }
    var search by remember { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            tracks = tracks + uris.map { Track(UUID.randomUUID().toString(), it.lastPathSegment ?: "أغنية", uri = it) }
            onAddTracks(uris)
        }
    }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Lavender, background = Ink, surface = Panel,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF29163B), Ink, Color(0xFF130D20)))
        )) {
            Box(Modifier.size(220.dp).offset(x = 230.dp, y = 70.dp).blur(85.dp).background(Color(0x665D2B91), CircleShape))
            if (!welcomeDone) {
                WelcomeScreen(
                    onStart = { welcomeDone = true; picker.launch(arrayOf("audio/*")) },
                    onSkip = { welcomeDone = true }
                )
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(22.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(
                            Brush.linearGradient(listOf(Color(0xFFE5D5FF), Color(0xFF8B5CC7)))
                        ), contentAlignment = Alignment.Center) {
                            Text("X", color = Ink, fontWeight = FontWeight.Black, fontSize = 24.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("X MUSIC", fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
                            Text("YOUR SOUND. YOUR UNIVERSE.", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { picker.launch(arrayOf("audio/*")) }) {
                            Icon(Icons.Default.Add, contentDescription = "إضافة أغاني", tint = Lavender)
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("مساء الموسيقى.", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("اختار إحساسك واسمع اللي بتحبه.", color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                    OutlinedTextField(
                        value = search, onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("ابحث في مكتبتك...", color = Muted) },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = Lavender) },
                        singleLine = true, shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Lavender, unfocusedBorderColor = Color(0x557D6496),
                            focusedTextColor = Color.White, unfocusedTextColor = Color.White
                        )
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("مكتبتك", fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("${tracks.size} مقطع", color = Muted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (tracks.isEmpty()) {
                        EmptyLibrary(onAdd = { picker.launch(arrayOf("audio/*")) })
                    } else {
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(tracks.filter { it.title.contains(search, true) }) { index, track ->
                                TrackRow(track, index) {
                                    val mediaItems = tracks.map { t ->
                                        MediaItem.Builder().setUri(t.uri)
                                            .setMediaMetadata(MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).build())
                                            .build()
                                    }
                                    player?.setMediaItems(mediaItems, tracks.indexOf(track), 0L)
                                    player?.prepare()
                                    player?.play()
                                }
                            }
                        }
                    }
                    PlayerBar(player)
                    NavigationBar(containerColor = Color(0xDD160E21), contentColor = Lavender) {
                        listOf("الرئيسية", "بحث", "مكتبتي").forEachIndexed { i, label ->
                            NavigationBarItem(
                                selected = selectedTab == i,
                                onClick = { selectedTab = i },
                                icon = { Icon(listOf(Icons.Default.Home, Icons.Default.Search, Icons.Default.LibraryMusic)[i], null) },
                                label = { Text(label, fontSize = 9.sp) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeScreen(onStart: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(148.dp).clip(RoundedCornerShape(42.dp)).background(
            Brush.linearGradient(listOf(Color(0xFFE8DDF8), Color(0xFF9B78D0), Color(0xFF49305F)))
        ), contentAlignment = Alignment.Center) {
            Text("♫", fontSize = 76.sp, color = Color(0xFF21152D), fontWeight = FontWeight.Light)
        }
        Spacer(Modifier.height(35.dp))
        Text("X MUSIC", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 5.sp)
        Spacer(Modifier.height(8.dp))
        Text("الموسيقى على مزاجك.", color = Lavender, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text("مساحتك الخاصة لكل الأصوات اللي بتحبها.", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(34.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp)) {
            Text("ابدأ واستورد أغانيك")
        }
        TextButton(onClick = onSkip) { Text("تخطي الآن", color = Muted) }
    }
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(Icons.Default.LibraryMusic, null, tint = Lavender, modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(12.dp))
        Text("مكتبتك لسه فاضية", fontWeight = FontWeight.Bold)
        Text("أضف ملفات الموسيقى الموجودة على جهازك.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(14.dp))
        OutlinedButton(onClick = onAdd) { Text("اختيار أغاني من الهاتف") }
    }
}

@Composable
private fun TrackRow(track: Track, index: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
            .background(Color(0x552C203B)).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x664E3270)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.MusicNote, null, tint = Lavender)
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, fontSize = 9.sp, color = Muted)
        }
        Icon(Icons.Default.PlayArrow, null, tint = Lavender)
    }
}

@Composable
private fun PlayerBar(player: MediaController?) {
    val isPlaying = player?.isPlaying == true
    var playing by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(player) {
        while (true) {
            playing = player?.isPlaying == true
            kotlinx.coroutines.delay(400)
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(18.dp))
            .background(Color(0xDD2A1C3A)).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Album, null, tint = Lavender, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(player?.mediaMetadata?.title?.toString() ?: "اختر أغنية", fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("X Music Player", color = Muted, fontSize = 8.sp)
        }
        IconButton(onClick = { if (player?.isPlaying == true) player.pause() else player?.play() }) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White)
        }
        IconButton(onClick = { player?.seekToNextMediaItem() }) {
            Icon(Icons.Default.SkipNext, null, tint = Lavender)
        }
    }
}
