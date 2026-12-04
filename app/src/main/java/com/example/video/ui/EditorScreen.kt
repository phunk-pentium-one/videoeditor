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
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
    var isMuted by remember { mutableStateOf(false) }

    var captionText by remember { mutableStateOf("") }
    var captionMode by remember { mutableStateOf("phrase") } // "word", "phrase", "sentence", "full"
    var captionTextColor by remember { mutableStateOf(Color.Yellow) }
    var captionFontSizeSp by remember { mutableFloatStateOf(18f) } // Font size in sp (10sp to 42sp)
    var captionSyncOffsetMs by remember { mutableLongStateOf(0L) } // Timing adjustment offset in ms (-2000ms to +2000ms)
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

    // Sync ExoPlayer playback position & duration smoothly (~30fps)
    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0) durationMs = exoPlayer.duration
            isPlaying = exoPlayer.isPlaying
            delay(33)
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

    // Speech Recognizer setup with Continuous Auto-Listening & Smooth Append
    DisposableEffect(Unit) {
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val recognized = matches[0]
                    if (recognized.isNotBlank()) {
                        captionText = if (captionText.isEmpty()) recognized else "$captionText $recognized"
                    }
                }
                if (isListening) {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        }
                        speechRecognizer.startListening(intent)
                    } catch (e: Exception) {
                        isListening = false
                    }
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!partial.isNullOrEmpty()) {
                    val partialText = partial[0]
                    if (captionText.isEmpty() && partialText.isNotBlank()) {
                        captionText = partialText
                    }
                }
            }
            override fun onError(error: Int) {
                if (isListening && (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_CLIENT)) {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        }
                        speechRecognizer.startListening(intent)
                        return
                    } catch (e: Exception) {
                        isListening = false
                    }
                }
                isListening = false
                val errorMsg = when (error) {
                    SpeechRecognizer.ERROR_AUDIO -> "Kesalahan audio mikrofon"
                    SpeechRecognizer.ERROR_CLIENT -> "Pengenal suara dihentikan"
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Izin mikrofon diperlukan"
                    SpeechRecognizer.ERROR_NETWORK -> "Koneksi jaringan terputus"
                    SpeechRecognizer.ERROR_NO_MATCH -> "Tidak ada suara terdeteksi"
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Layanan pengenal suara sibuk"
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Waktu rekam suara habis"
                    else -> "Rekam suara selesai"
                }
                if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show()
                }
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (isListening) {
                    try {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        }
                        speechRecognizer.startListening(intent)
                    } catch (e: Exception) {
                        isListening = false
                    }
                }
            }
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

    // Generate accurate timed CaptionSegments from text & video duration
    val captionSegments = remember(captionText, captionMode, durationMs, captionSyncOffsetMs) {
        val trimmed = captionText.trim()
        if (trimmed.isEmpty()) emptyList()
        else {
            val words = trimmed.split("\\s+".toRegex()).filter { it.isNotBlank() }
            if (words.isEmpty()) emptyList()
            else {
                val totalMs = durationMs.coerceAtLeast(1000L)
                val chunks = when (captionMode) {
                    "word" -> words
                    "phrase" -> words.chunked(3).map { it.joinToString(" ") }
                    "sentence" -> words.chunked(5).map { it.joinToString(" ") }
                    else -> listOf(trimmed)
                }

                if (chunks.size == 1) {
                    val start = (0L + captionSyncOffsetMs).coerceAtLeast(0L)
                    val end = (totalMs + captionSyncOffsetMs).coerceAtLeast(start + 500L)
                    listOf(com.example.video.model.CaptionSegment("seg_0", chunks[0], start, end))
                } else {
                    val totalWords = words.size.coerceAtLeast(1)
                    var currentStart = 0L

                    chunks.mapIndexed { index, chunkText ->
                        val chunkWordCount = chunkText.split("\\s+".toRegex()).size
                        val proportion = chunkWordCount.toFloat() / totalWords.toFloat()
                        val rawDuration = (totalMs * proportion).toLong()

                        val speechDuration = (rawDuration * 0.82f).toLong().coerceAtLeast(250L)
                        val start = (currentStart + captionSyncOffsetMs).coerceAtLeast(0L)
                        val end = (start + speechDuration).coerceAtLeast(start + 150L)

                        currentStart += rawDuration
                        com.example.video.model.CaptionSegment("seg_$index", chunkText, start, end)
                    }
                }
            }
        }
    }

    // Determine exact displayed caption for current playhead position currentPosMs
    val currentDisplayedCaption = remember(captionSegments, currentPosMs) {
        captionSegments.firstOrNull { currentPosMs in it.startMs..it.endMs }?.text ?: ""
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
                                            color = captionTextColor,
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

                // --- 3. MULTI-TRACK TIMELINE ENGINE matching Screenshot 1 & 2 ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(DarkBg)
                ) {
                    // 3A. Fixed Left Header Column (Mute, Cover, Audio icon 'd', Text icon 'T' - CIRCLED IN RED IN SCREENSHOT!)
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .background(DarkSurface)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Header Row 1: Mute Sound Button & Cover Box ("New")
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(46.dp)
                        ) {
                            // Mute Sound Icon Button
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isMuted) Color(0xFF33333E) else DarkTrack)
                                    .clickable {
                                        isMuted = !isMuted
                                        exoPlayer.volume = if (isMuted) 0f else 1f
                                        Toast.makeText(context, if (isMuted) "Suara Diheningkan" else "Suara Diaktifkan", Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Mute",
                                    tint = if (isMuted) TextSecondary else TextPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            // Cover Box Thumbnail ("New")
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF003840))
                                    .border(1.dp, CyanAccent, RoundedCornerShape(4.dp))
                                    .clickable { Toast.makeText(context, "Sampul Video", Toast.LENGTH_SHORT).show() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("New", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(10.dp))
                                }
                            }
                        }

                        // Header Row 2: Audio Track Left Icon Button ('d')
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (activeTool == "audio" || audioFileName != null) CyanDark else DarkTrack)
                                .clickable {
                                    activeTool = "audio"
                                    audioPicker.launch("audio/*")
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = "Audio Icon",
                                tint = if (audioFileName != null) Color.White else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Header Row 3: Text Track Left Icon Button ('T' - CIRCLED IN RED IN SCREENSHOT!)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (activeTool == "caption" || captionText.isNotEmpty()) Color(0xFF004D54) else DarkTrack)
                                .border(
                                    width = if (activeTool == "caption") 1.5.dp else 0.dp,
                                    color = CyanAccent,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable {
                                    activeTool = if (activeTool == "caption") "none" else "caption"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "T",
                                color = if (captionText.isNotEmpty() || activeTool == "caption") CyanAccent else TextSecondary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(DarkBorder)
                    )

                    // 3B. Scrollable Timeline Engine + Center Playhead Line
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(DarkBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .horizontalScroll(timelineScrollState)
                                .padding(horizontal = 140.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Track 1: Main Video Track Clips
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

                                // "+" Button to add clips from gallery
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
                                    .width(280.dp)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (audioFileName != null) CyanDark else DarkSurface)
                                    .clickable { audioPicker.launch("audio/*") }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (audioFileName != null) Color.White else CyanAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = audioFileName ?: "Tambahkan audio",
                                        color = if (audioFileName != null) Color.White else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            // Track 3: Text / Subtitle Track with Precision Timed Segments
                            if (captionSegments.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .width(280.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(DarkSurface)
                                        .border(
                                            width = if (activeTool == "caption") 1.5.dp else 1.dp,
                                            color = if (activeTool == "caption") CyanAccent else DarkBorder,
                                            shape = RoundedCornerShape(6.dp)
                                        )
                                        .clickable { activeTool = "caption" }
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            tint = CyanAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Tambahkan teks",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    captionSegments.forEach { segment ->
                                        val segDuration = (segment.endMs - segment.startMs).coerceAtLeast(300L)
                                        val segWidthDp = (segDuration / 80).toInt().dp.coerceIn(70.dp, 280.dp)
                                        val isActive = currentPosMs in segment.startMs..segment.endMs

                                        Box(
                                            modifier = Modifier
                                                .width(segWidthDp)
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isActive) CyanDark else Color(0xFF004D54))
                                                .border(
                                                    width = if (isActive) 2.dp else 1.dp,
                                                    color = if (isActive) CyanAccent else Color(0xFF007A87),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    activeTool = "caption"
                                                    exoPlayer.seekTo(segment.startMs)
                                                }
                                                .padding(horizontal = 8.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "T: ${segment.text}",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isActive) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(6.dp)
                                                            .background(CyanAccent, CircleShape)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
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

                                    // Subtitle Timing Offset Control Row (Penyelarasan Waktu Subtitle Precision)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Atur Timing:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        CaptionModeChip(
                                            label = "⏪ -0.5s",
                                            isSelected = false,
                                            onClick = {
                                                captionSyncOffsetMs -= 500L
                                                Toast.makeText(context, "Subtitle dimajukan 0.5s", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        CaptionModeChip(
                                            label = "⏩ +0.5s",
                                            isSelected = false,
                                            onClick = {
                                                captionSyncOffsetMs += 500L
                                                Toast.makeText(context, "Subtitle dimundurkan 0.5s", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        CaptionModeChip(
                                            label = "🔄 Reset",
                                            isSelected = captionSyncOffsetMs == 0L,
                                            onClick = {
                                                captionSyncOffsetMs = 0L
                                                Toast.makeText(context, "Timing subtitle di-reset", Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                        Text(
                                            text = "Offset: ${if (captionSyncOffsetMs >= 0) "+" else ""}${captionSyncOffsetMs / 1000f}s",
                                            color = CyanAccent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    // Color Picker Row for Subtitle Text
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Warna Teks:", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        val colorOptions = listOf(
                                            Color.Yellow to "Kuning",
                                            Color.White to "Putih",
                                            Color.Cyan to "Sian",
                                            Color.Red to "Merah",
                                            Color.Green to "Hijau"
                                        )
                                        colorOptions.forEach { (color, label) ->
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .border(
                                                        width = if (captionTextColor == color) 2.dp else 1.dp,
                                                        color = if (captionTextColor == color) Color.White else Color.Gray,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        captionTextColor = color
                                                        Toast.makeText(context, "Warna teks: $label", Toast.LENGTH_SHORT).show()
                                                    }
                                            )
                                        }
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
                                                        Toast.makeText(context, "Izin Mikrofon belum diberikan. Silakan izinkan di Pengaturan.", Toast.LENGTH_LONG).show()
                                                    } else if (!isRecognitionAvailable) {
                                                        Toast.makeText(context, "Pengenal Suara tidak tersedia di perangkat ini. Silakan ketik teks manual.", Toast.LENGTH_SHORT).show()
                                                    } else {
                                                        try {
                                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
                                                                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                                                            }
                                                            isListening = true
                                                            speechRecognizer.startListening(intent)
                                                            Toast.makeText(context, "Mulai merekam suara... Bicara sekarang!", Toast.LENGTH_SHORT).show()
                                                        } catch (e: Exception) {
                                                            isListening = false
                                                            Toast.makeText(context, "Gagal memulai rekam suara. Silakan ketik teks manual.", Toast.LENGTH_SHORT).show()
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
                                            placeholder = { Text("+ Tambahkan teks...", color = TextSecondary, fontSize = 12.sp) },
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


