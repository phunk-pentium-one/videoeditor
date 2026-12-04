package com.example.video.model

import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector

data class VideoClip(
    val id: String,
    val name: String,
    val uri: Uri? = null,
    val startMs: Long = 0L,
    val endMs: Long = 1000L
)

data class CaptionSegment(
    val id: String,
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class MediaItemData(
    val id: String,
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val durationFormatted: String,
    val isVideo: Boolean = true,
    val dateAdded: Long = 0L
)

data class ExportSettings(
    val isUhdAi: Boolean = true,
    val resolution: String = "1080p", // 480p, 720p, 1080p, 2k, 4k
    val frameRate: Int = 25,          // 24, 25, 30, 50, 60
    val bitrateMbps: Int = 10,         // 5, 10, 20, 50, 100
    val isGifMode: Boolean = false
) {
    fun calculateEstimatedSizeMb(durationSeconds: Long): Long {
        val seconds = if (durationSeconds <= 0) 123L else durationSeconds
        val resMultiplier = when (resolution) {
            "480p" -> 0.4f
            "720p" -> 0.7f
            "1080p" -> 1.0f
            "2k" -> 1.8f
            "4k" -> 3.2f
            else -> 1.0f
        }
        val rateMultiplier = frameRate / 25f
        val calculated = ((bitrateMbps * seconds / 8.0f) * resMultiplier * rateMultiplier).toLong()
        return calculated.coerceAtLeast(15L)
    }
}

data class EditingProject(
    val id: String,
    val title: String,
    val date: String,
    val durationFormatted: String,
    val uri: Uri? = null
)

data class AiToolItem(
    val id: String,
    val title: String,
    val iconName: String,
    val category: String = "Popular",
    val isNew: Boolean = false,
    val isPro: Boolean = false
)
