package com.example.video.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.video.model.AiToolItem
import com.example.video.ui.theme.*

@Composable
fun LabAIScreen(
    onToolClick: (String) -> Unit
) {
    val context = LocalContext.current

    val toolsList = remember {
        listOf(
            AiToolItem("photo_tools", "Alat foto", "photo"),
            AiToolItem("teleprompter", "Papan rekam", "video_call"),
            AiToolItem("enhance", "Sempurnakan", "auto_fix"),
            AiToolItem("cover_maker", "Pembuat sampul", "crop_original"),
            AiToolItem("auto_captions", "Keterangan otomatis", "subtitles"),
            AiToolItem("ai_clipper", "Pemotong klip AI", "content_cut"),
            AiToolItem("remove_bg", "Hapus latar belakang", "person_remove"),
            AiToolItem("photo_editor", "Editor foto AI", "edit"),
            AiToolItem("cloud_space", "Ruang", "cloud"),
            AiToolItem("speed_adjust", "Sesuaikan kecepatan", "speed"),
            AiToolItem("marketing_tools", "Alat pemasaran", "shopping_bag"),
            AiToolItem("audio_tools", "Alat audio", "graphic_eq"),
            AiToolItem("avatar_tools", "Alat avatar", "person_pin"),
            AiToolItem("gen_media", "Hasilkan media", "auto_awesome"),
            AiToolItem("all_tools", "Semua alat (31)", "grid_view")
        )
    }

    Scaffold(
        containerColor = DarkBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lab AI",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = {
                        Toast.makeText(context, "Pencarian Fitur AI", Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextPrimary)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Top Promo Card in Lab AI
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkSurface)
                    .border(1.dp, CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                    .clickable {
                        Toast.makeText(context, "Membuka Studio Generator AI", Toast.LENGTH_SHORT).show()
                    }
                    .padding(16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CapCut AI Magic Studio", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Jelajahi 30+ fitur AI pengeditan otomatis", color = TextSecondary, fontSize = 12.sp)
                    }

                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = CyanAccent)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text("Semua Fitur & Alat AI", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            // AI Tools Grid (3 columns)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(toolsList) { tool ->
                    LabAIToolCard(
                        tool = tool,
                        onClick = { onToolClick(tool.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun LabAIToolCard(
    tool: AiToolItem,
    onClick: () -> Unit
) {
    val iconVector: ImageVector = when (tool.iconName) {
        "photo" -> Icons.Default.CropOriginal
        "video_call" -> Icons.Default.VideoCall
        "auto_fix" -> Icons.Default.AutoFixHigh
        "crop_original" -> Icons.Default.CropOriginal
        "subtitles" -> Icons.Default.Subtitles
        "content_cut" -> Icons.Default.ContentCut
        "person_remove" -> Icons.Default.PersonRemove
        "edit" -> Icons.Default.Edit
        "cloud" -> Icons.Default.Cloud
        "speed" -> Icons.Default.Speed
        "shopping_bag" -> Icons.Default.ShoppingBag
        "graphic_eq" -> Icons.Default.GraphicEq
        "person_pin" -> Icons.Default.PersonPin
        "auto_awesome" -> Icons.Default.AutoAwesome
        else -> Icons.Default.GridView
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .background(DarkSurface, RoundedCornerShape(16.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = tool.title,
                tint = CyanAccent,
                modifier = Modifier.size(26.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = tool.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 15.sp
        )
    }
}
