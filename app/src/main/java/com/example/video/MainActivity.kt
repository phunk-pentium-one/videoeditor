package com.example.video

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.video.ui.MainHomeScreen
import com.example.video.ui.MediaPickerScreen
import com.example.video.ui.VideoEditorScreen
import com.example.video.ui.theme.VideoTheme

enum class ScreenState {
    HOME,
    MEDIA_PICKER,
    EDITOR
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestAppPermissions()

        setContent {
            VideoTheme {
                CapCutAppMainFlow()
            }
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
fun CapCutAppMainFlow() {
    val context = LocalContext.current
    var currentScreen by remember { mutableStateOf(ScreenState.HOME) }
    var selectedTab by remember { mutableStateOf("edit") } // "edit", "template", "lab_ai", "pustaka", "saya"
    var currentVideoUri by remember { mutableStateOf<Uri?>(null) }

    val fallbackUri = remember {
        Uri.parse("android.resource://${context.packageName}/raw/sample_video")
    }

    when (currentScreen) {
        ScreenState.HOME -> {
            MainHomeScreen(
                onNewProjectClick = {
                    currentScreen = ScreenState.MEDIA_PICKER
                },
                onOpenProject = { project ->
                    currentVideoUri = project.uri ?: fallbackUri
                    currentScreen = ScreenState.EDITOR
                },
                onToolClick = { toolId ->
                    Toast.makeText(context, "Membuka Fitur AI: $toolId", Toast.LENGTH_SHORT).show()
                    currentScreen = ScreenState.MEDIA_PICKER
                },
                selectedBottomTab = selectedTab,
                onTabSelected = { selectedTab = it }
            )
        }
        ScreenState.MEDIA_PICKER -> {
            MediaPickerScreen(
                onCloseClick = {
                    currentScreen = ScreenState.HOME
                },
                onMediaSelected = { selectedUris ->
                    if (selectedUris.isNotEmpty()) {
                        currentVideoUri = selectedUris.first()
                        currentScreen = ScreenState.EDITOR
                    }
                }
            )
        }
        ScreenState.EDITOR -> {
            val targetUri = currentVideoUri ?: fallbackUri
            VideoEditorScreen(
                videoUri = targetUri,
                onBackClick = {
                    currentScreen = ScreenState.HOME
                },
                onAddClipFromGalleryClick = {
                    currentScreen = ScreenState.MEDIA_PICKER
                }
            )
        }
    }
}
