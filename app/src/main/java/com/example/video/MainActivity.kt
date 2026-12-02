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
    var isListening by remember { mutableStateOf(false) }
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
        }
    }
    val bgMusicPlayer = remember { MediaPlayer() }
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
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
            if (captionText.isNotEmpty()) {
                Text(
                    text = captionText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
                        .background(Color(0xCC000000), RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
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
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 160.dp), // Ruang agar playhead berada di tengah
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
// Track 1: Klip Video Utama
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(260.dp)
                            .height(42.dp)
                            .background(DarkTrack, RoundedCornerShape(6.dp))
                            .border(1.5.dp, RedAccent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text("Video Track Utama", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
// Tombol "+" di ujung track video seperti CapCut
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(RedAccent, RoundedCornerShape(6.dp)),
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
                    Text(
                        text = if (captionText.isNotEmpty()) "T: $captionText" else "+ Auto Caption / Teks",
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
                                colors = ButtonDefaults.buttonColors(containerColor = RedAccent)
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
// --- BOTTOM TOOLBAR (IKON MENU SEPERTI CAPCUT) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111111))
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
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
fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%02d:%02d", minutes, seconds)
}