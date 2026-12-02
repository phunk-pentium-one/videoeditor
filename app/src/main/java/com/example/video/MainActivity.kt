package com.example.video

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GaussianBlur
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay

// Warna Tema Hitam & Merah
val DarkBg = Color(0xFF0A0A0A)
val DarkSurface = Color(0xFF161616)
val DarkTrack = Color(0xFF222222)
val RedAccent = Color(0xFFE50914)
val RedDark = Color(0xFF7A050B)

data class VideoClip(
    val id: Int,
    val name: String,
    val startMs: Long,
    val endMs: Long
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAppPermissions()

        setContent {
            CapCutDarkRedApp()
        }
    }

    private fun requestAppPermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                permissions.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        val needed = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (needed.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, needed.toTypedArray(), 101)
        }
    }
}

@Composable
fun CapCutDarkRedApp() {
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedVideoUri = uri
        }
    }

    if (selectedVideoUri == null) {
        HomeScreen(onNewProjectClick = { videoPicker.launch("video/*") })
    } else {
        EditorScreen(
            videoUri = selectedVideoUri!!,
            onBackClick = { selectedVideoUri = null }
        )
    }
}

// ==========================================
// 1. LAYAR BERANDA (MIRIP CAPCUT HOME)
// ==========================================
@Composable
fun HomeScreen(onNewProjectClick: () -> Unit) {
    val context = LocalContext.current

    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            NavigationBar(containerColor = DarkSurface, contentColor = Color.White) {
                NavigationBarItem(
                    selected = true,
                    onClick = {},
                    icon = { Icon(Icons.Default.ContentCut, contentDescription = "Edit") },
                    label = { Text("Edit") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.White,
                        selectedTextColor = RedAccent,
                        indicatorColor = RedAccent
                    )
                )
                NavigationBarItem(
                    selected = false,
                    onClick = {},
                    icon = { Icon(Icons.Default.VideoLibrary, contentDescription = "Proyek") },
                    label = { Text("Proyek") },
                    colors = NavigationBarItemDefaults.colors(unselectedIconColor = Color.Gray, unselectedTextColor = Color.Gray)
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("REDCUT STUDIO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = {
                    Toast.makeText(context, "Izin Penyimpanan & Mikrofon Aktif", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Default.Security, contentDescription = "Izin", tint = RedAccent)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Baris Shortcut Fitur Atas (Seperti CapCut: Captions, Blur, Audio)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                ShortcutItem(icon = Icons.Default.ClosedCaption, label = "Captions", onClick = onNewProjectClick)
                ShortcutItem(icon = Icons.Default.BlurOn, label = "Efek Blur", onClick = onNewProjectClick)
                ShortcutItem(icon = Icons.Default.MusicNote, label = "Musik Lokal", onClick = onNewProjectClick)
                ShortcutItem(icon = Icons.Default.FolderOpen, label = "File Lokal", onClick = onNewProjectClick)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Tombol Besar "+ New project" Warna Merah
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(RedAccent)
                    .clickable { onNewProjectClick() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color.White, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Tambah", tint = RedAccent, modifier = Modifier.size(26.dp))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("New project", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("Local Projects", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            // Placeholder Daftar Proyek Kosong
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(DarkSurface, RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFF262626), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("Klik 'New project' untuk memilih video dari HP Anda", color = Color.Gray, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun ShortcutItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .background(DarkSurface, RoundedCornerShape(14.dp))
                .border(1.dp, RedDark, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = RedAccent, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, color = Color.LightGray, fontSize = 12.sp)
    }
}

// ==========================================
// 2. LAYAR EDITOR TIMELINE (MIRIP CAPCUT EDITOR)
// ==========================================
@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(videoUri: Uri, onBackClick: () -> Unit) {
    val context = LocalContext.current

    var isPlaying by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1000L) }
    var activeTool by remember { mutableStateOf("none") } // "blur", "audio", "caption"
    var blurRadius by remember { mutableFloatStateOf(0f) }
    var audioFileName by remember { mutableStateOf<String?>(null) }
    var captionText by remember { mutableStateOf("") }
    var captionMode by remember { mutableStateOf("phrase") } // "word", "phrase", "sentence", "full"
    var captionFontSize by remember { mutableFloatStateOf(18f) }
    var isListening by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(false) }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
        }
    }
    val bgMusicPlayer = remember { MediaPlayer() }
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    var videoClips by remember {
        mutableStateOf(listOf(VideoClip(1, "Klip 1", 0L, 1000L)))
    }
    var selectedClipId by remember { mutableIntStateOf(1) }
    val timelineScrollState = rememberScrollState()

    // Update rentang klip pertama saat durasi video terdeteksi
    LaunchedEffect(durationMs) {
        if (durationMs > 1000L && videoClips.size == 1 && videoClips[0].endMs == 1000L) {
            videoClips = listOf(VideoClip(1, "Klip 1", 0L, durationMs))
        }
    }

    // Geser Timeline -> Mengubah Posisi Frame Video (Seek Player)
    LaunchedEffect(timelineScrollState.isScrollInProgress) {
        if (timelineScrollState.isScrollInProgress && durationMs > 0) {
            val maxScroll = timelineScrollState.maxValue.toFloat().coerceAtLeast(1f)
            val scrollFraction = (timelineScrollState.value / maxScroll).coerceIn(0f, 1f)
            val targetSeek = (scrollFraction * durationMs).toLong()
            exoPlayer.seekTo(targetSeek)
        }
    }

    // Auto-scroll timeline mengikuti posisi playhead saat video diputar
    LaunchedEffect(currentPosMs) {
        if (!timelineScrollState.isScrollInProgress && durationMs > 0) {
            val maxScroll = timelineScrollState.maxValue
            if (maxScroll > 0) {
                val scrollPos = ((currentPosMs.toFloat() / durationMs.toFloat()) * maxScroll).toInt()
                timelineScrollState.scrollTo(scrollPos)
            }
        }
    }

    // Fungsi Potong / Split Klip Video di posisi Playhead
    val splitCurrentClip = {
        val splitPoint = currentPosMs
        val targetIndex = videoClips.indexOfFirst { splitPoint in it.startMs..it.endMs }
        if (targetIndex != -1) {
            val clipToSplit = videoClips[targetIndex]
            if (splitPoint > clipToSplit.startMs + 300L && splitPoint < clipToSplit.endMs - 300L) {
                val clip1 = clipToSplit.copy(endMs = splitPoint)
                val clip2 = VideoClip(
                    id = (videoClips.maxOfOrNull { it.id } ?: 0) + 1,
                    name = "Klip ${videoClips.size + 1}",
                    startMs = splitPoint,
                    endMs = clipToSplit.endMs
                )
                val updated = videoClips.toMutableList()
                updated[targetIndex] = clip1
                updated.add(targetIndex + 1, clip2)
                videoClips = updated
                selectedClipId = clip2.id
                Toast.makeText(context, "Video dipotong di ${formatTime(splitPoint)}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Geser playhead ke posisi tengah klip untuk memotong", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Playhead di luar klip video", Toast.LENGTH_SHORT).show()
        }
    }

    // Fungsi Hapus Klip yang sedang dipilih
    val deleteSelectedClip = {
        if (videoClips.size > 1) {
            val updated = videoClips.filter { it.id != selectedClipId }
            videoClips = updated
            selectedClipId = updated.first().id
            Toast.makeText(context, "Klip video dihapus", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Minimal 1 klip video harus tersisa", Toast.LENGTH_SHORT).show()
        }
    }

    val words = remember(captionText) {
        captionText.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }
    }

    val currentDisplayedCaption = remember(captionText, currentPosMs, captionMode, isPlaying) {
        if (words.isEmpty()) ""
        else when (captionMode) {
            "word" -> {
                val index = if (isPlaying) ((currentPosMs / 400) % words.size).toInt() else 0
                words.getOrElse(index) { words.first() }
            }
            "phrase" -> {
                val chunked = words.chunked(3).map { it.joinToString(" ") }
                val index = if (isPlaying) ((currentPosMs / 1200) % chunked.size).toInt() else 0
                chunked.getOrElse(index) { chunked.first() }
            }
            "sentence" -> {
                val chunked = words.chunked(5).map { it.joinToString(" ") }
                val index = if (isPlaying) ((currentPosMs / 2000) % chunked.size).toInt() else 0
                chunked.getOrElse(index) { chunked.first() }
            }
            else -> captionText
        }
    }
// Update waktu berjalan setiap 200ms
    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0) durationMs = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            delay(200)
        }
    }
    DisposableEffect(Unit) {
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) captionText = matches[0]
                isListening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!partial.isNullOrEmpty()) captionText = partial[0]
            }
            override fun onError(error: Int) { isListening = false }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            exoPlayer.release()
            bgMusicPlayer.release()
            speechRecognizer.destroy()
        }
    }
// Launcher Pilih Musik Lokal
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                bgMusicPlayer.reset()
                bgMusicPlayer.setDataSource(context, it)
                bgMusicPlayer.isLooping = true
                bgMusicPlayer.prepare()
                bgMusicPlayer.start()
                audioFileName = it.lastPathSegment ?: "Musik Lokal.mp3"
                Toast.makeText(context, "Musik ditambahkan ke timeline!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat file audio", Toast.LENGTH_SHORT).show()
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBg)
    ) {
// --- TOP BAR (Close, Resolusi, Tombol Export Merah) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali", tint = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "1080P",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(DarkSurface, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        Toast.makeText(context, "Menyiapkan render video...", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RedAccent),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text("Export", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
// --- AREA PREVIEW VIDEO + GRID + CAPTION ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false // Kita buat kontrol custom mirip CapCut di bawah
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
// Garis Grid 3x3 tipis seperti di CapCut
            Canvas(modifier = Modifier.fillMaxSize()) {
                val thirdW = size.width / 3f
                val thirdH = size.height / 3f
                val gridColor = Color.White.copy(alpha = 0.2f)
                drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1f)
                drawLine(gridColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), 1f)
                drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1f)
                drawLine(gridColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), 1f)
            }
// Teks Auto Caption di atas video
            if (currentDisplayedCaption.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                        .background(Color(0xDD000000), RoundedCornerShape(8.dp))
                        .border(1.dp, RedAccent.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentDisplayedCaption.uppercase(),
                        color = Color.Yellow,
                        fontSize = if (captionMode == "word") 22.sp else 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
// --- BAR KONTROL PLAYBACK (Waktu | Play/Pause | Mute Video) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatTime(currentPosMs)} / ${formatTime(durationMs)}",
                color = Color.LightGray,
                fontSize = 12.sp
            )
            IconButton(onClick = {
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                    if (bgMusicPlayer.isPlaying) bgMusicPlayer.pause()
                } else {
                    exoPlayer.play()
                    if (audioFileName != null) bgMusicPlayer.start()
                }
            }) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = RedAccent,
                    modifier = Modifier.size(32.dp)
                )
            }
            IconButton(onClick = {
                exoPlayer.volume = if (exoPlayer.volume > 0f) 0f else 1f
                Toast.makeText(context, if (exoPlayer.volume == 0f) "Suara asli video di-mute" else "Suara asli aktif", Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Default.VolumeUp, contentDescription = "Volume", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
// --- AREA MULTI-TRACK TIMELINE (MIRIP CAPCUT) ---
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(DarkBg)
                .padding(vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(timelineScrollState)
                    .padding(horizontal = 160.dp), // Ruang agar playhead berada di tengah
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
// Track 1: Klip Video Utama (Dapat Digeser & Dipotong)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    videoClips.forEachIndexed { index, clip ->
                        val isSelected = selectedClipId == clip.id
                        val clipDuration = (clip.endMs - clip.startMs).coerceAtLeast(500L)
                        val clipWidthDp = (clipDuration / 80).toInt().dp.coerceIn(90.dp, 350.dp)

                        Box(
                            modifier = Modifier
                                .width(clipWidthDp)
                                .height(44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) Color(0xFF500F14) else DarkTrack)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) RedAccent else Color(0xFF333333),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    selectedClipId = clip.id
                                    exoPlayer.seekTo(clip.startMs)
                                }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = clip.name,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${formatTime(clip.startMs)} - ${formatTime(clip.endMs)}",
                                        color = Color.LightGray,
                                        fontSize = 9.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ContentCut,
                                    contentDescription = null,
                                    tint = if (isSelected) RedAccent else Color.Gray,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (index < videoClips.size - 1) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(30.dp)
                                    .background(RedAccent)
                            )
                        }
                    }

                    // Tombol "+" di ujung track video seperti CapCut
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(RedAccent, RoundedCornerShape(6.dp))
                            .clickable {
                                Toast.makeText(context, "Tambah Klip Video", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Clip", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
// Track 2: Track Musik / Audio Lokal
                Box(
                    modifier = Modifier
                        .width(260.dp)
                        .height(32.dp)
                        .background(if (audioFileName != null) RedDark else DarkSurface, RoundedCornerShape(6.dp))
                        .clickable { audioPicker.launch("audio/*") }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = audioFileName ?: "+ Tambah Audio / Musik Lokal",
                        color = if (audioFileName != null) Color.White else Color.Gray,
                        fontSize = 11.sp
                    )
                }
// Track 3: Track Teks / Auto Caption
                Box(
                    modifier = Modifier
                        .width(260.dp)
                        .height(32.dp)
                        .background(if (captionText.isNotEmpty()) Color(0xFF3A0D10) else DarkSurface, RoundedCornerShape(6.dp))
                        .clickable { activeTool = "caption" }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val modeLabel = when(captionMode) {
                        "word" -> "[1 Kata]"
                        "phrase" -> "[Frasa]"
                        "sentence" -> "[Kalimat]"
                        else -> "[Semua]"
                    }
                    Text(
                        text = if (captionText.isNotEmpty()) "T $modeLabel: $currentDisplayedCaption" else "+ Auto Caption / Teks",
                        color = if (captionText.isNotEmpty()) Color.White else Color.Gray,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }
// Garis Vertikal Playhead Putih di Tengah (Ciri khas CapCut)
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }
// --- PANEL SUB-ALAT (MUNCUL SAAT IKON DI BAWAH DIKLIK) ---
        if (activeTool != "none") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (activeTool) {
                            "blur" -> "Pengaturan Efek Blur (${blurRadius.toInt()})"
                            "caption" -> "Auto Caption (Suara ke Teks)"
                            else -> "Musik Lokal"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    IconButton(onClick = { activeTool = "none" }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Check, contentDescription = "Selesai", tint = RedAccent)
                    }
                }
                when (activeTool) {
                    "blur" -> {
                        Slider(
                            value = blurRadius,
                            onValueChange = { valBlur ->
                                blurRadius = valBlur
                                if (valBlur > 0f) {
                                    exoPlayer.setVideoEffects(listOf(GaussianBlur(valBlur)))
                                } else {
                                    exoPlayer.setVideoEffects(emptyList())
                                }
                            },
                            valueRange = 0f..25f,
                            colors = SliderDefaults.colors(thumbColor = RedAccent, activeTrackColor = RedAccent)
                        )
                    }
                    "caption" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Pilihan Mode Tampilan Caption (Per Kata, Per Frasa, Per Kalimat, Semua)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mode:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                CaptionModeChip(
                                    label = "Per Kata",
                                    isSelected = captionMode == "word",
                                    onClick = { captionMode = "word" }
                                )
                                CaptionModeChip(
                                    label = "Per Frasa (2-3 Kata)",
                                    isSelected = captionMode == "phrase",
                                    onClick = { captionMode = "phrase" }
                                )
                                CaptionModeChip(
                                    label = "Per Kalimat",
                                    isSelected = captionMode == "sentence",
                                    onClick = { captionMode = "sentence" }
                                )
                                CaptionModeChip(
                                    label = "Semua Teks",
                                    isSelected = captionMode == "full",
                                    onClick = { captionMode = "full" }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!isListening) {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                                            }
                                            isListening = true
                                            speechRecognizer.startListening(intent)
                                        } else {
                                            isListening = false
                                            speechRecognizer.stopListening()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color.Red else RedAccent)
                                ) {
                                    Text(if (isListening) "Stop" else "Rekam Suara", color = Color.White, fontSize = 12.sp)
                                }
                                OutlinedTextField(
                                    value = captionText,
                                    onValueChange = { captionText = it },
                                    placeholder = { Text("Edit teks...", color = Color.Gray, fontSize = 12.sp) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = RedAccent,
                                        unfocusedBorderColor = Color.DarkGray
                                    ),
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }
            }
        }
// --- BOTTOM TOOLBAR (IKON MENU SEPERTI CAPCUT) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111111))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomToolButton(
                icon = Icons.Default.ContentCut,
                label = "Bagi / Cut",
                isActive = false,
                onClick = { splitCurrentClip() }
            )
            BottomToolButton(
                icon = Icons.Default.Delete,
                label = "Hapus Klip",
                isActive = false,
                onClick = { deleteSelectedClip() }
            )
            BottomToolButton(
                icon = Icons.Default.MusicNote,
                label = "Audio",
                isActive = activeTool == "audio",
                onClick = { audioPicker.launch("audio/*") }
            )
            BottomToolButton(
                icon = Icons.Default.ClosedCaption,
                label = "Auto Caption",
                isActive = activeTool == "caption",
                onClick = { activeTool = if (activeTool == "caption") "none" else "caption" }
            )
            BottomToolButton(
                icon = Icons.Default.BlurOn,
                label = "Blur",
                isActive = activeTool == "blur",
                onClick = { activeTool = if (activeTool == "blur") "none" else "blur" }
            )
        }
    }
}
@Composable
fun BottomToolButton(icon: ImageVector, label: String, isActive: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) RedAccent else Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (isActive) RedAccent else Color.LightGray,
            fontSize = 11.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
fun CaptionModeChip(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) RedAccent else DarkTrack)
            .border(1.dp, if (isSelected) RedAccent else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.White else Color.LightGray,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}