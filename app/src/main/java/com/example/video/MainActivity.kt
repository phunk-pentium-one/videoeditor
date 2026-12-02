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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAppPermissions()

        setContent {
            VideoEditorScreen()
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

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen() {
    val context = LocalContext.current
    val redButtonColor = Color(0xFFE50914)
    val darkBackground = Color(0xFF0A0A0A)

    var blurRadius by remember { mutableFloatStateOf(0f) }
    var captionText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    // ExoPlayer untuk Android 7.0+
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    // MediaPlayer untuk Musik Lokal
    val bgMusicPlayer = remember { MediaPlayer() }

    // SpeechRecognizer untuk Auto Caption
    val speechRecognizer = remember {
        SpeechRecognizer.createSpeechRecognizer(context)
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

    // Pemilih Video Lokal
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            exoPlayer.setMediaItem(MediaItem.fromUri(it))
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    // Pemilih Audio/Musik Lokal
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            try {
                bgMusicPlayer.reset()
                bgMusicPlayer.setDataSource(context, it)
                bgMusicPlayer.isLooping = true
                bgMusicPlayer.prepare()
                bgMusicPlayer.start()
                Toast.makeText(context, "Musik latar diputar!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memutar audio", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(darkBackground)
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "REDCUT STUDIO",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Area Preview Video + Overlay Caption
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(Color.Black, RoundedCornerShape(8.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            if (captionText.isNotEmpty()) {
                Text(
                    text = captionText,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 45.dp, start = 16.dp, end = 16.dp)
                        .background(Color(0xB3000000), RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tombol Pilih Video & Musik Lokal
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { videoPicker.launch("video/*") },
                colors = ButtonDefaults.buttonColors(containerColor = redButtonColor),
                modifier = Modifier.weight(1f)
            ) {
                Text("Pilih Video", color = Color.White, fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { audioPicker.launch("audio/*") },
                colors = ButtonDefaults.buttonColors(containerColor = redButtonColor),
                modifier = Modifier.weight(1f)
            ) {
                Text("Tambah Musik", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Kontrol Efek Blur (GPU GaussianBlur Android 7.0+)
        Text(
            text = "Intensitas Blur: ${blurRadius.toInt()}",
            color = Color.LightGray,
            fontSize = 14.sp
        )
        Slider(
            value = blurRadius,
            onValueChange = { newValue ->
                blurRadius = newValue
                if (newValue > 0f) {
                    exoPlayer.setVideoEffects(listOf<Effect>(GaussianBlur(newValue)))
                } else {
                    exoPlayer.setVideoEffects(emptyList())
                }
            },
            valueRange = 0f..25f,
            colors = SliderDefaults.colors(
                thumbColor = redButtonColor,
                activeTrackColor = redButtonColor
            )
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Tombol Auto Caption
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
            colors = ButtonDefaults.buttonColors(containerColor = redButtonColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isListening) "Mendengarkan... (Klik Berhenti)" else "Mulai Auto Caption",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
