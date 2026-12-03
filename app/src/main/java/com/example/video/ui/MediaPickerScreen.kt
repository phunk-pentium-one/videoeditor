package com.example.video.ui

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.video.model.MediaItemData
import com.example.video.ui.theme.*
import java.util.Locale

@Composable
fun MediaPickerScreen(
    onCloseClick: () -> Unit,
    onMediaSelected: (List<Uri>) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Video") } // "Video" or "Foto"
    var showPermissionBanner by remember { mutableStateOf(true) }
    var isHdEnabled by remember { mutableStateOf(true) }

    var mediaList by remember { mutableStateOf<List<MediaItemData>>(emptyList()) }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    // Query media items from device storage with mock fallback
    LaunchedEffect(selectedTab) {
        val loaded = queryDeviceMedia(context, isVideo = selectedTab == "Video")
        mediaList = loaded
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            Column(modifier = Modifier.background(DarkBg)) {
                // Top Action Bar with X and Filter Dropdowns
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCloseClick) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup", tint = TextPrimary)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PickerFilterChip(label = "Terkini v")
                        PickerFilterChip(label = "Dihasilkan")
                        PickerFilterChip(label = "Ruang v")
                    }
                }

                // Sub-tabs: Video vs Foto
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    PickerTabItem(
                        label = "Video",
                        isSelected = selectedTab == "Video",
                        onClick = { selectedTab = "Video" }
                    )
                    Spacer(modifier = Modifier.width(32.dp))
                    PickerTabItem(
                        label = "Foto",
                        isSelected = selectedTab == "Foto",
                        onClick = { selectedTab = "Foto" }
                    )
                }

                HorizontalDivider(color = DarkBorder, thickness = 1.dp, modifier = Modifier.padding(top = 8.dp))
            }
        },
        bottomBar = {
            // Bottom Action Bar: HD Toggle & Cyan "Tambah" Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { isHdEnabled = !isHdEnabled }
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .border(1.5.dp, if (isHdEnabled) CyanAccent else TextSecondary, CircleShape)
                            .background(if (isHdEnabled) CyanAccent else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isHdEnabled) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(Color.Black, CircleShape)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("HD", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        if (selectedUris.isNotEmpty()) {
                            onMediaSelected(selectedUris.toList())
                        } else {
                            Toast.makeText(context, "Pilih minimal 1 file", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selectedUris.isNotEmpty()) CyanAccent else CyanAccent.copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (selectedUris.isEmpty()) "Tambah" else "Tambah (${selectedUris.size})",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Permission Banner matching Screenshot 3
            if (showPermissionBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Klik ",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "\"Pengaturan\"",
                            color = CyanAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable {
                                Toast.makeText(context, "Membuka Pengaturan Izin Galeri", Toast.LENGTH_SHORT).show()
                            }
                        )
                        Text(
                            text = " untuk mengizinkan akses ke semua foto",
                            color = TextPrimary,
                            fontSize = 13.sp
                        )
                    }
                    IconButton(
                        onClick = { showPermissionBanner = false },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup Banner", tint = TextSecondary)
                    }
                }
            }

            // Media Grid (3 Columns)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(mediaList) { item ->
                    val isSelected = selectedUris.contains(item.uri)

                    Box(
                        modifier = Modifier
                            .aspectRatio(1f)
                            .background(DarkSurfaceVariant)
                            .clickable {
                                if (isSelected) selectedUris.remove(item.uri)
                                else selectedUris.add(item.uri)
                            }
                    ) {
                        // Media Thumbnail Box
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        // Top-Right Circle Selection Radio
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(22.dp)
                                .border(1.5.dp, if (isSelected) CyanAccent else Color.White, CircleShape)
                                .background(if (isSelected) CyanAccent else Color.Black.copy(alpha = 0.3f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                val selectIndex = selectedUris.indexOf(item.uri) + 1
                                Text(
                                    text = "$selectIndex",
                                    color = Color.Black,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Bottom Duration overlay
                        if (item.isVideo) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = item.durationFormatted,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PickerTabItem(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            color = if (isSelected) TextPrimary else TextSecondary,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
        if (isSelected) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .width(36.dp)
                    .height(3.dp)
                    .background(CyanAccent, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
fun PickerFilterChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DarkSurfaceVariant)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// Helper to query device media with mock items if no local files found
fun queryDeviceMedia(context: Context, isVideo: Boolean): List<MediaItemData> {
    val items = mutableListOf<MediaItemData>()
    val collection = if (isVideo) {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    } else {
        MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    }

    val projection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        if (isVideo) MediaStore.Video.Media.DURATION else MediaStore.MediaColumns.DATE_ADDED
    )

    try {
        context.contentResolver.query(
            collection,
            projection,
            null,
            null,
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val durationColumn = if (isVideo) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1

            var count = 0
            while (cursor.moveToNext() && count < 30) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn) ?: "Media $id"
                val durationMs = if (durationColumn != -1) cursor.getLong(durationColumn) else 0L

                val contentUri = ContentUris.withAppendedId(collection, id)
                val minutes = (durationMs / 1000) / 60
                val seconds = (durationMs / 1000) % 60
                val formatted = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)

                items.add(
                    MediaItemData(
                        id = id.toString(),
                        uri = contentUri,
                        name = name,
                        durationMs = durationMs,
                        durationFormatted = formatted,
                        isVideo = isVideo
                    )
                )
                count++
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }

    // If device storage returns few or zero items, populate with mock items for a full CapCut UI experience
    if (items.isEmpty()) {
        val mockDurations = listOf("02:02", "00:16", "00:51", "00:51", "00:07", "00:07", "00:06", "00:46", "00:15", "00:27", "05:01", "18:39")
        mockDurations.forEachIndexed { index, dur ->
            val dummyUri = Uri.parse("android.resource://${context.packageName}/raw/sample_$index")
            items.add(
                MediaItemData(
                    id = "mock_$index",
                    uri = dummyUri,
                    name = "Video Klip ${index + 1}",
                    durationMs = (index + 1) * 15000L,
                    durationFormatted = dur,
                    isVideo = isVideo
                )
            )
        }
    }

    return items
}
