package com.example.video.ui

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.video.model.ExportSettings
import com.example.video.ui.theme.*

@Composable
fun ExportSheetDialog(
    exportSettings: ExportSettings,
    onSettingsChanged: (ExportSettings) -> Unit,
    onExportClick: () -> Unit,
    onCloseClick: () -> Unit,
    videoDurationSeconds: Long = 123L
) {
    val context = LocalContext.current
    var isUhdAiEnabled by remember { mutableStateOf(exportSettings.isUhdAi) }
    var selectedRes by remember { mutableStateOf(exportSettings.resolution) }
    var selectedFps by remember { mutableIntStateOf(exportSettings.frameRate) }
    var selectedBitrate by remember { mutableIntStateOf(exportSettings.bitrateMbps) }
    var isGifMode by remember { mutableStateOf(exportSettings.isGifMode) }

    val resolutions = listOf("480p", "720p", "1080p", "2k", "4k")
    val frameRates = listOf(24, 25, 30, 50, 60)
    val bitrates = listOf(5, 10, 20, 50, 100)

    val estimatedMb = remember(selectedRes, selectedFps, selectedBitrate, videoDurationSeconds) {
        ExportSettings(isUhdAiEnabled, selectedRes, selectedFps, selectedBitrate, isGifMode)
            .calculateEstimatedSizeMb(videoDurationSeconds)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f))
            .clickable { onCloseClick() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(DarkBg)
                .clickable(enabled = false) {} // Prevent click-through
                .padding(bottom = 12.dp)
        ) {
            // --- TOP HEADER BAR ---
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Video / GIF tabs
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { isGifMode = false }
                    ) {
                        Text(
                            text = "video",
                            color = if (!isGifMode) TextPrimary else TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = if (!isGifMode) FontWeight.Bold else FontWeight.Normal
                        )
                        if (!isGifMode) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(24.dp)
                                    .height(3.dp)
                                    .background(CyanAccent, RoundedCornerShape(2.dp))
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { isGifMode = true }
                    ) {
                        Text(
                            text = "GIF",
                            color = if (isGifMode) TextPrimary else TextSecondary,
                            fontSize = 18.sp,
                            fontWeight = if (isGifMode) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isGifMode) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .width(24.dp)
                                    .height(3.dp)
                                    .background(CyanAccent, RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }

                // Right Actions: UHD AI badge & Cyan Ekspor button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkSurfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "UHD AI",
                                color = TextPrimary,
                                fontSize = 13.sp,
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

                    Button(
                        onClick = {
                            onSettingsChanged(
                                ExportSettings(isUhdAiEnabled, selectedRes, selectedFps, selectedBitrate, isGifMode)
                            )
                            onExportClick()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Ekspor",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkBorder, thickness = 1.dp)

            // --- ULTRA HD AI TOGGLE SECTION ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Ultra HD AI",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyanBadge)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "penggunaan",
                                color = Color.Black,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "| > Contoh",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable {
                                    Toast.makeText(context, "Melihat Pratinjau Ultra HD AI", Toast.LENGTH_SHORT).show()
                                }
                        )

                        Switch(
                            checked = isUhdAiEnabled,
                            onCheckedChange = { isUhdAiEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = CyanAccent,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = DarkSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Buat video Anda menjadi lebih jernih dan halus dengan penyempurnaan AI dan interpolasi bingkai.",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // --- 1. RESOLUSI SLIDER SECTION ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Resolusi", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Filled.Help,
                            contentDescription = "Info",
                            tint = TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        "Definisi tinggi - pengalaman menonton terbaik",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Track Custom for Resolution
                CustomDiscreteSlider(
                    options = resolutions,
                    selectedIndex = resolutions.indexOf(selectedRes).coerceAtLeast(0),
                    onSelectIndex = { selectedRes = resolutions[it] },
                    showBadgeForIndex = 2, // 1080p
                    badgeText = "pengguna",
                    proIndices = listOf(3, 4) // 2k, 4k
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- 2. TINGKAT BINGKAI (FRAME RATE) SLIDER SECTION ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tingkat bingkai", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("Pemutaran mungkin kurang lancar", color = TextMuted, fontSize = 11.sp)
                }

                Spacer(modifier = Modifier.height(14.dp))

                val fpsOptions = frameRates.map { it.toString() }
                CustomDiscreteSlider(
                    options = fpsOptions,
                    selectedIndex = frameRates.indexOf(selectedFps).coerceAtLeast(1),
                    onSelectIndex = { selectedFps = frameRates[it] }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // --- 3. BITRATE SLIDER SECTION ---
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bitrate (Mbps) yang direkomendasikan untuk video ini($selectedBitrate)",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val bitrateOptions = bitrates.map { it.toString() }
                CustomDiscreteSlider(
                    options = bitrateOptions,
                    selectedIndex = bitrates.indexOf(selectedBitrate).coerceAtLeast(1),
                    onSelectIndex = { selectedBitrate = bitrates[it] }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // --- ESTIMATED FILE SIZE ---
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Perkiraan ukuran file: $estimatedMb MB",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun CustomDiscreteSlider(
    options: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    showBadgeForIndex: Int = -1,
    badgeText: String = "",
    proIndices: List<Int> = emptyList()
) {
    val totalCount = options.size

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth()) {
                val width = size.width
                val centerY = size.height / 2f
                val stepW = width / (totalCount - 1)

                // Background track
                drawLine(
                    color = DarkBorder,
                    start = Offset(0f, centerY),
                    end = Offset(width, centerY),
                    strokeWidth = 4.dp.toPx()
                )

                // Active track up to selected index
                val activeEndX = stepW * selectedIndex
                drawLine(
                    color = CyanAccent,
                    start = Offset(0f, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = 4.dp.toPx()
                )

                // Ticks
                for (i in 0 until totalCount) {
                    val tickX = stepW * i
                    drawCircle(
                        color = if (i <= selectedIndex) CyanAccent else DarkBorder,
                        radius = 4.dp.toPx(),
                        center = Offset(tickX, centerY)
                    )
                }

                // Thumb circle
                val thumbX = stepW * selectedIndex
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(thumbX, centerY)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Labels underneath ticks
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == selectedIndex
                val isPro = proIndices.contains(index)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectIndex(index) }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) CyanAccent else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        if (isPro) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                Icons.Default.Diamond,
                                contentDescription = "PRO",
                                tint = ProPurple,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    if (index == showBadgeForIndex) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CyanBadge)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
