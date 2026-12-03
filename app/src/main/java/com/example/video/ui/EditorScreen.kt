package com.example.video.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.GaussianBlur
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.video.model.ExportSettings
import com.example.video.model.VideoClip
import com.example.video.ui.theme.*
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    videoUri: Uri,
    onBackClick: () -> Unit,
    onAddClipFromGalleryClick: () -> Unit
) {
    val context = LocalContext.current

    // State Variables
    var isPlaying by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(1000L) }

    var activeTool by remember { mutableStateOf("none") } // "edit", "audio", "caption", "blur", "speed", "canvas", "ratio", "ai_magic"
    var showExportSheet by remember { mutableStateOf(false) }
    var exportSettings by remember { mutableStateOf(ExportSettings()) }

    var blurRadius by remember { mutableFloatStateOf(0f) }
    var audioFileName by remember { mutableStateOf<String?>(null) }

    var captionText by remember { mutableStateOf("CARA BPS MATIIN RAKYAT MISKIN!!") }
    var captionMode by remember { mutableStateOf("phrase") } // "word", "phrase", "sentence", "full"
    var isListening by remember { mutableStateOf(false) }

    // Text Interactive Transform Gestures State (Move & Pinch Zoom)
    var captionScale by remember { mutableFloatStateOf(1.0f) }
    var captionOffsetX by remember { mutableFloatStateOf(0f) }
    var captionOffsetY by remember { mutableFloatStateOf(0f) }
    var isCaptionSelected by remember { mutableStateOf(false) }

    var selectedAspectRatio by remember { mutableStateOf("9:16") } // "9:16", "16:9", "1:1", "4:5"
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    // ExoPlayer & Audio Players
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            prepare()
            playWhenReady = true
        }
    }
    val bgMusicPlayer = remember { MediaPlayer() }
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    // Clips list on timeline track 1
    var videoClips by remember {
        mutableStateOf(listOf(VideoClip("clip_1", "Klip Utama 1", videoUri, 0L, 1000L)))
    }
    var selectedClipId by remember { mutableStateOf("clip_1") }
    val timelineScrollState = rememberScrollState()

    // Sync ExoPlayer playback position & duration
    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0) durationMs = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            delay(150)
        }
    }

    // Sync timeline scroll to position
    LaunchedEffect(currentPosMs) {
        if (!timelineScrollState.isScrollInProgress && durationMs > 0) {
            val maxScroll = timelineScrollState.maxValue
            if (maxScroll > 0) {
                val scrollPos = ((currentPosMs.toFloat() / durationMs.toFloat()) * maxScroll).toInt()
                timelineScrollState.scrollTo(scrollPos)
            }
        }
    }

    // Seek player when dragging timeline manually
    LaunchedEffect(timelineScrollState.isScrollInProgress) {
        if (timelineScrollState.isScrollInProgress && durationMs > 0) {
            val maxScroll = timelineScrollState.maxValue.toFloat().coerceAtLeast(1f)
            val scrollFraction = (timelineScrollState.value / maxScroll).coerceIn(0f, 1f)
            val targetSeek = (scrollFraction * durationMs).toLong()
            exoPlayer.seekTo(targetSeek)
        }
    }

    // Update first clip duration when ExoPlayer detects duration
    LaunchedEffect(durationMs) {
        if (durationMs > 1000L && videoClips.size == 1 && videoClips[0].endMs == 1000L) {
            videoClips = listOf(videoClips[0].copy(endMs = durationMs))
        }
    }

    // Speech Recognizer setup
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
            override fun onError(error: Int) {
                isListening = false
                val errorMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Kesalahan audio mikrofon"
                    SpeechRecognizer.ERROR_CLIENT -> "Kesalahan layanan pengenal suara"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon diperlukan"
                    SpeechRecognizer.ERROR_NETWORK -> "Kesalahan jaringan koneksi"
                    SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada suara terdeteksi"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Layanan pengenal suara sedang sibuk"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waktu rekam suara habis"
                    else -> "Gagal memproses pengenalan suara"
                }
                Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
            }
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

    // Audio Picker Launcher
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                bgMusicPlayer.reset()
                bgMusicPlayer.setDataSource(context, it)
                bgMusicPlayer.isLooping = true
                bgMusicPlayer.prepare()
                bgMusicPlayer.start()
                audioFileName = it.lastPathSegment ?: "Musik Lokal.mp3"
                Toast.makeText(context, "Musik lokal ditambahkan ke timeline!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memuat file audio", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Split / Cut Clip action
    val splitClipAction = {
        val splitPoint = currentPosMs
        val targetIndex = videoClips.indexOfFirst { splitPoint in it.startMs..it.endMs }
        if (targetIndex != -1) {
            val clipToSplit = videoClips[targetIndex]
            if (splitPoint > clipToSplit.startMs + 300L && splitPoint < clipToSplit.endMs - 300L) {
                val clip1 = clipToSplit.copy(endMs = splitPoint)
                val clip2 = VideoClip(
                    id = "clip_${System.currentTimeMillis()}",
                    name = "Klip ${videoClips.size + 1}",
                    uri = videoUri,
                    startMs = splitPoint,
                    endMs = clipToSplit.endMs
                )
                val updated = videoClips.toMutableList()
                updated[targetIndex] = clip1
                updated.add(targetIndex + 1, clip2)
                videoClips = updated
                selectedClipId = clip2.id
                Toast.makeText(context, "Klip dipotong pada ${formatTime(splitPoint)}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Geser playhead ke tengah klip untuk memotong", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Delete selected clip action
    val deleteClipAction = {
        if (videoClips.size > 1) {
            val updated = videoClips.filter { it.id != selectedClipId }
            videoClips = updated
            selectedClipId = updated.first().id
            Toast.makeText(context, "Klip video dihapus", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Minimal 1 klip video harus tersisa", Toast.LENGTH_SHORT).show()
        }
    }

    // Caption mode display words logic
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

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            // --- TOP ACTION BAR matching Screenshot 1 & 2 ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup Editor", tint = TextPrimary)
                    }
                    IconButton(onClick = {
                        Toast.makeText(context, "Cari Efek & Media", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextPrimary)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // "UHD AI v" Dropdown Badge (Triggers Export Settings Sheet!)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurfaceVariant)
                            .clickable { showExportSheet = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "UHD AI",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Cyan "Ekspor" Button matching Screenshot 1 & 2
                    Button(
                        onClick = { showExportSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("Ekspor", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // --- 1. VIDEO PREVIEW AREA + DASHED BOUNDING BOX + AUTO CAPTIONS ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    // ExoPlayer PlayerView with Dynamic Aspect Ratio
                    val aspectRatioModifier = when (selectedAspectRatio) {
                        "16:9" -> Modifier.aspectRatio(16f / 9f)
                        "1:1" -> Modifier.aspectRatio(1f)
                        "4:5" -> Modifier.aspectRatio(4f / 5f)
                        else -> Modifier.aspectRatio(9f / 16f) // 9:16
                    }

                    Box(
                        modifier = aspectRatioModifier
                            .fillMaxHeight()
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Render rich video scene matching Screenshot 2 if URI is sample/mock or fallback
                        if (videoUri.scheme != "content" && videoUri.scheme != "file") {
                            SampleVideoSceneRenderer(
                                isPlaying = isPlaying,
                                currentPosMs = currentPosMs
                            )
                        }

                        // Rule of Thirds Grid overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val thirdW = size.width / 3f
                            val thirdH = size.height / 3f
                            val gridColor = Color.White.copy(alpha = 0.15f)
                            drawLine(gridColor, Offset(thirdW, 0f), Offset(thirdW, size.height), 1f)
                            drawLine(gridColor, Offset(thirdW * 2, 0f), Offset(thirdW * 2, size.height), 1f)
                            drawLine(gridColor, Offset(0f, thirdH), Offset(size.width, thirdH), 1f)
                            drawLine(gridColor, Offset(0f, thirdH * 2), Offset(size.width, thirdH * 2), 1f)
                        }

                        // Dashed Bounding Box Overlay matching Screenshot 2!
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(
                                width = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                            )
                            drawRect(
                                color = Color.White.copy(alpha = 0.6f),
                                topLeft = Offset(16.dp.toPx(), 16.dp.toPx()),
                                size = androidx.compose.ui.geometry.Size(
                                    size.width - 32.dp.toPx(),
                                    size.height - 32.dp.toPx()
                                ),
                                style = stroke
                            )
                        }

                        // Auto Caption Subtitle Overlay over Video Preview with Pinch to Zoom & Drag to Move
                        if (currentDisplayedCaption.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .offset { IntOffset(captionOffsetX.roundToInt(), captionOffsetY.roundToInt()) }
                                    .graphicsLayer(
                                        scaleX = captionScale,
                                        scaleY = captionScale
                                    )
                                    .pointerInput(Unit) {
                                        detectTransformGestures { _, pan, zoom, _ ->
                                            captionScale = (captionScale * zoom).coerceIn(0.4f, 4.0f)
                                            captionOffsetX += pan.x
                                            captionOffsetY += pan.y
                                            isCaptionSelected = true
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onLongPress = {
                                                isCaptionSelected = true
                                                Toast.makeText(context, "Teks Dipilih: Geser untuk memindahkan, jepit untuk zoom!", Toast.LENGTH_SHORT).show()
                                            },
                                            onTap = {
                                                isCaptionSelected = !isCaptionSelected
                                            }
                                        )
                                    }
                                    .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                                    .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                                    .border(
                                        width = if (isCaptionSelected) 2.dp else 1.dp,
                                        color = if (isCaptionSelected) CyanAccent else CyanAccent.copy(alpha = 0.8f),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(top = if (isCaptionSelected) 4.dp else 0.dp)
                                    ) {
                                        if (isCaptionSelected) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(bottom = 4.dp, end = 20.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.OpenWith,
                                                    contentDescription = "Pindah",
                                                    tint = CyanAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Hold & Geser | Jepit Zoom",
                                                    color = CyanAccent,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Icon(
                                                    Icons.Default.ZoomIn,
                                                    contentDescription = "Zoom",
                                                    tint = CyanAccent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }

                                        Text(
                                            text = currentDisplayedCaption.uppercase(),
                                            color = Color.Yellow,
                                            fontSize = if (captionMode == "word") 22.sp else 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        )
                                    }

                                    // Top-Right Corner Close/Delete Button when selected
                                    if (isCaptionSelected) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 10.dp, y = (-10).dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFE50914))
                                                .clickable {
                                                    captionText = ""
                                                    isCaptionSelected = false
                                                    Toast.makeText(context, "Auto Caption dihapus", Toast.LENGTH_SHORT).show()
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Hapus Caption",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // --- 2. PREVIEW CONTROL BAR (Expand, Timecode, Play/Pause, Undo, Redo) ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface)
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                selectedAspectRatio = when (selectedAspectRatio) {
                                    "9:16" -> "16:9"
                                    "16:9" -> "1:1"
                                    "1:1" -> "4:5"
                                    else -> "9:16"
                                }
                                Toast.makeText(context, "Rasio Layar: $selectedAspectRatio", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.AspectRatio, contentDescription = "Rasio", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${formatTime(currentPosMs)} / ${formatTime(durationMs)}",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Play/Pause center control
                    IconButton(
                        onClick = {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                if (bgMusicPlayer.isPlaying) bgMusicPlayer.pause()
                            } else {
                                exoPlayer.play()
                                if (audioFileName != null) bgMusicPlayer.start()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = CyanAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { Toast.makeText(context, "Undo", Toast.LENGTH_SHORT).show() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }

                        IconButton(
                            onClick = { Toast.makeText(context, "Redo", Toast.LENGTH_SHORT).show() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo", tint = TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // --- 3. MULTI-TRACK TIMELINE ENGINE matching Screenshot 2 ---
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(DarkBg)
                        .padding(vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(timelineScrollState)
                            .padding(horizontal = 160.dp), // Keeps playhead in middle
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Track 1: Main Video Track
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
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) Color(0xFF003840) else DarkTrack)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) CyanAccent else DarkBorder,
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
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${formatTime(clip.startMs)} - ${formatTime(clip.endMs)}",
                                                color = TextSecondary,
                                                fontSize = 9.sp
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ContentCut,
                                            contentDescription = null,
                                            tint = if (isSelected) CyanAccent else TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                if (index < videoClips.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(30.dp)
                                            .background(CyanAccent)
                                    )
                                }
                            }

                            // "+" Button to add clips from gallery (matching Screenshot 2!)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(CyanAccent, RoundedCornerShape(8.dp))
                                    .clickable { onAddClipFromGalleryClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Tambah Klip", tint = Color.Black, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Track 2: Audio Track
                        Box(
                            modifier = Modifier
                                .width(260.dp)
                                .height(32.dp)
                                .background(if (audioFileName != null) CyanDark else DarkSurface, RoundedCornerShape(6.dp))
                                .clickable { audioPicker.launch("audio/*") }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = audioFileName ?: "+ Tambahkan audio",
                                color = if (audioFileName != null) Color.White else TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Track 3: Text / Subtitle Track
                        Box(
                            modifier = Modifier
                                .width(260.dp)
                                .height(32.dp)
                                .background(if (captionText.isNotEmpty()) Color(0xFF004D54) else DarkSurface, RoundedCornerShape(6.dp))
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
                                text = if (captionText.isNotEmpty()) "T $modeLabel: $currentDisplayedCaption" else "+ Tambahkan teks",
                                color = if (captionText.isNotEmpty()) Color.White else TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }

                    // Vertical White Playhead Line at Center
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(Color.White)
                    )
                }

                // --- 4. SUB-PANEL CONTROLS (Active when clicking a tool button) ---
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
                                    "caption" -> "Auto Caption (Suara ke Teks AI)"
                                    "speed" -> "Sesuaikan Kecepatan (${playbackSpeed}x)"
                                    "ai_magic" -> "Asisten AI Magic CapCut"
                                    else -> "Pengaturan Alat"
                                },
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            IconButton(onClick = { activeTool = "none" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Check, contentDescription = "Selesai", tint = CyanAccent)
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
                                    colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                                )
                            }
                            "speed" -> {
                                Slider(
                                    value = playbackSpeed,
                                    onValueChange = { speed ->
                                        playbackSpeed = speed
                                        exoPlayer.setPlaybackSpeed(speed)
                                    },
                                    valueRange = 0.25f..3.0f,
                                    steps = 10,
                                    colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                                )
                            }
                            "caption" -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Mode:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        CaptionModeChip(label = "Per Kata", isSelected = captionMode == "word", onClick = { captionMode = "word" })
                                        CaptionModeChip(label = "Per Frasa", isSelected = captionMode == "phrase", onClick = { captionMode = "phrase" })
                                        CaptionModeChip(label = "Per Kalimat", isSelected = captionMode == "sentence", onClick = { captionMode = "sentence" })
                                        CaptionModeChip(label = "Semua Teks", isSelected = captionMode == "full", onClick = { captionMode = "full" })
                                    }

                                    // Preset Captions Row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Preset:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        CaptionModeChip(
                                            label = "⚡ Generate AI Subtitle",
                                            isSelected = true,
                                            onClick = {
                                                captionText = "CARA BPS MATIIN RAKYAT MISKIN!! JAHAT BANGET KELAKUAN MEREKA!!"
                                                Toast.makeText(context, "Berhasil Hasilkan Subtitle AI", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        CaptionModeChip(
                                            label = "PERINGATAN PENTING !!",
                                            isSelected = false,
                                            onClick = { captionText = "PERINGATAN PENTING !! KETIDAKADILAN HARUS DIHENTIKAN" }
                                        )
                                        CaptionModeChip(
                                            label = "EDISI VLOG KULINER",
                                            isSelected = false,
                                            onClick = { captionText = "VLOG KULINER HITS SANGAT LEZAT DAN MANTAP" }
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
                                                    val hasAudioPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                                    val isRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context)

                                                    if (!hasAudioPermission) {
                                                        Toast.makeText(context, "Izin Mikrofon belum diberikan. Silakan izinkan mikrofon di HP Anda.", Toast.LENGTH_LONG).show()
                                                    } else if (!isRecognitionAvailable) {
                                                        Toast.makeText(context, "Pengenal Suara Google tidak tersedia. Menggunakan AI Caption...", Toast.LENGTH_SHORT).show()
                                                        captionText = "CARA BPS MATIIN RAKYAT MISKIN!!"
                                                    } else {
                                                        try {
                                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                                                            }
                                                            isListening = true
                                                            speechRecognizer.startListening(intent)
                                                            Toast.makeText(context, "Mulai mendengarkan suara Anda...", Toast.LENGTH_SHORT).show()
                                                        } catch (e: Exception) {
                                                            isListening = false
                                                            captionText = "CARA BPS MATIIN RAKYAT MISKIN!!"
                                                            Toast.makeText(context, "Gagal memulai rekam suara, menggunakan teks preset", Toast.LENGTH_SHORT).show()
                                                        }
                                                    }
                                                } else {
                                                    isListening = false
                                                    try { speechRecognizer.stopListening() } catch (e: Exception) {}
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = if (isListening) Color.Red else CyanAccent)
                                        ) {
                                            Text(if (isListening) "Stop" else "Rekam Suara", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedTextField(
                                            value = captionText,
                                            onValueChange = { captionText = it },
                                            placeholder = { Text("Edit teks...", color = TextSecondary, fontSize = 12.sp) },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = TextPrimary,
                                                unfocusedTextColor = TextPrimary,
                                                focusedBorderColor = CyanAccent,
                                                unfocusedBorderColor = DarkBorder
                                            ),
                                            modifier = Modifier.weight(1f).height(50.dp),
                                            singleLine = true
                                        )
                                    }

                                    // Zoom Scale, Reset Position & Hapus Caption Controls
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Ukuran Zoom (${(captionScale * 100).toInt()}%)",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Reset Posisi",
                                                color = CyanAccent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.clickable {
                                                    captionScale = 1.0f
                                                    captionOffsetX = 0f
                                                    captionOffsetY = 0f
                                                    Toast.makeText(context, "Posisi & ukuran teks di-reset", Toast.LENGTH_SHORT).show()
                                                }
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable {
                                                    captionText = ""
                                                    isCaptionSelected = false
                                                    Toast.makeText(context, "Auto Caption dihapus", Toast.LENGTH_SHORT).show()
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Hapus Caption",
                                                    tint = Color(0xFFE50914),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Hapus",
                                                    color = Color(0xFFE50914),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    Slider(
                                        value = captionScale,
                                        onValueChange = { captionScale = it },
                                        valueRange = 0.5f..3.5f,
                                        colors = SliderDefaults.colors(thumbColor = CyanAccent, activeTrackColor = CyanAccent)
                                    )
                                }
                            }
                            "ai_magic" -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { Toast.makeText(context, "Meningkatkan Kualitas Video AI", Toast.LENGTH_SHORT).show() },
                                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent)
                                    ) {
                                        Text("Enhance Quality", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { Toast.makeText(context, "Hapus Background AI", Toast.LENGTH_SHORT).show() },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant)
                                    ) {
                                        Text("Remove BG", color = TextPrimary, fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { Toast.makeText(context, "Isolasi Suara Vokal AI", Toast.LENGTH_SHORT).show() },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkSurfaceVariant)
                                    ) {
                                        Text("Voice Isolator", color = TextPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // --- 5. BOTTOM TOOLBAR (EDIT, AUDIO, TEKS, EFEK, OVERLAY, KANVAS) matching Screenshots 1 & 2 ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface)
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorBottomToolButton(
                        icon = Icons.Default.ContentCut,
                        label = "Edit / Bagi",
                        isActive = false,
                        onClick = { splitClipAction() }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.Delete,
                        label = "Hapus",
                        isActive = false,
                        onClick = { deleteClipAction() }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.MusicNote,
                        label = "Audio",
                        isActive = activeTool == "audio",
                        onClick = { audioPicker.launch("audio/*") }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.ClosedCaption,
                        label = "Teks",
                        isActive = activeTool == "caption",
                        onClick = { activeTool = if (activeTool == "caption") "none" else "caption" }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.BlurOn,
                        label = "Efek Blur",
                        isActive = activeTool == "blur",
                        onClick = { activeTool = if (activeTool == "blur") "none" else "blur" }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.Speed,
                        label = "Kecepatan",
                        isActive = activeTool == "speed",
                        onClick = { activeTool = if (activeTool == "speed") "none" else "speed" }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.Layers,
                        label = "Overlay",
                        isActive = false,
                        onClick = { onAddClipFromGalleryClick() }
                    )
                    EditorBottomToolButton(
                        icon = Icons.Default.Crop,
                        label = "Kanvas",
                        isActive = false,
                        onClick = {
                            selectedAspectRatio = if (selectedAspectRatio == "9:16") "16:9" else "9:16"
                        }
                    )
                }
            }

            // --- FLOATING CYAN AI MAGIC BUTTON (Bottom Left matching Screenshot 1 & 2!) ---
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 70.dp)
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(CyanAccent)
                    .clickable { activeTool = if (activeTool == "ai_magic") "none" else "ai_magic" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Magic Studio",
                    tint = Color.Black,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // --- EXPORT SHEET DIALOG (WHEN UHD AI / EKSPOR IS CLICKED matching Screenshot 1!) ---
        if (showExportSheet) {
            ExportSheetDialog(
                exportSettings = exportSettings,
                onSettingsChanged = { exportSettings = it },
                onExportClick = {
                    showExportSheet = false
                    Toast.makeText(context, "Mulai merekam dan mengekspor video ${exportSettings.resolution} ${exportSettings.frameRate}fps...", Toast.LENGTH_LONG).show()
                },
                onCloseClick = { showExportSheet = false },
                videoDurationSeconds = durationMs / 1000L
            )
        }
    }
}

@Composable
fun EditorBottomToolButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isActive) CyanAccent else TextPrimary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = if (isActive) CyanAccent else TextSecondary,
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
            .background(if (isSelected) CyanAccent else DarkTrack)
            .border(1.dp, if (isSelected) CyanAccent else DarkBorder, RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isSelected) Color.Black else TextSecondary,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(java.util.Locale.getDefault(), "%02d:%02d", minutes, seconds)
}

@Composable
fun SampleVideoSceneRenderer(
    isPlaying: Boolean,
    currentPosMs: Long
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (isPlaying && (currentPosMs / 400) % 2 == 0L) 1.015f else 1.0f,
        animationSpec = tween(durationMillis = 400),
        label = "videoMotion"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F12))
            .graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E1E24), RoundedCornerShape(12.dp))
                .border(1.dp, Color(0xFF33333E), RoundedCornerShape(12.dp))
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Card: PERINGATAN !! with Red Pushpin
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .border(1.5.dp, Color.White, RoundedCornerShape(6.dp))
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color.Red, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PERINGATAN !!",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Main News Poster Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(Color(0xFFEDE7D9), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(
                            text = "CARA BPS\n\"MATIIN\"\nRAKYAT\nMISKIN!!",
                            color = Color.Black,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider(color = Color.Black, thickness = 1.dp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "JAHAT BANGET\nKELAKUAN MEREKA!!",
                            color = Color.Black,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Avatar / Presenter Side Image Frame
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(80.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2A2A35)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Presenter",
                            tint = Color.LightGray,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "@didilionrich",
                        color = Color.LightGray,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom Warning Text Banner matching Screenshot 2
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .border(1.dp, Color.Gray, RoundedCornerShape(6.dp))
                    .padding(6.dp)
            ) {
                Text(
                    text = "KETIDAKADILAN DAPAT MENYEBABKAN :\nKEHILANGAN DAYA BELI, KEHILANGAN TABUNGAN, KEHILANGAN AKAL SEHAT, KEHILANGAN PENGHASILAN, KEHILANGAN HARAPAN, TAPI TIDAK PERNAH KEHILANGAN TAGIHAN PAJAK!!",
                    color = Color.White,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 10.sp
                )
            }
        }
    }
}


