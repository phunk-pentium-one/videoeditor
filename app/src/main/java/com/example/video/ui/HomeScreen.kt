package com.example.video.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.video.model.AiToolItem
import com.example.video.model.EditingProject
import com.example.video.ui.theme.*

@Composable
fun MainHomeScreen(
    onNewProjectClick: () -> Unit,
    onOpenProject: (EditingProject) -> Unit,
    onToolClick: (String) -> Unit,
    selectedBottomTab: String,
    onTabSelected: (String) -> Unit
) {
    val context = LocalContext.current

    val sampleProjects = remember {
        mutableStateListOf(
            EditingProject("proj_1", "0912-01", "12 Sep 2024", "02:02"),
            EditingProject("proj_2", "0808-03", "8 Agt 2024", "00:16"),
            EditingProject("proj_3", "0726-05", "26 Jul 2024", "00:51")
        )
    }

    val shortcutTools = remember {
        listOf(
            AiToolItem("autocut", "AutoCut", "movie_filter"),
            AiToolItem("retouch", "Retouch", "face"),
            AiToolItem("ai_maker", "Pembuat AI", "auto_awesome"),
            AiToolItem("photo_tools", "Alat foto", "photo"),
            AiToolItem("teleprompter", "Papan rekam", "video_call"),
            AiToolItem("enhance", "Sempurnakan", "auto_fix")
        )
    }

    Scaffold(
        containerColor = DarkBg,
        bottomBar = {
            NavigationBar(
                containerColor = DarkSurface,
                contentColor = TextPrimary,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    selected = selectedBottomTab == "edit",
                    onClick = { onTabSelected("edit") },
                    icon = { Icon(Icons.Default.ContentCut, contentDescription = "Edit") },
                    label = { Text("Edit") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CyanAccent,
                        indicatorColor = CyanAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == "template",
                    onClick = { onTabSelected("template") },
                    icon = { Icon(Icons.Default.ViewAgenda, contentDescription = "Template") },
                    label = { Text("Template") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CyanAccent,
                        indicatorColor = CyanAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == "lab_ai",
                    onClick = { onTabSelected("lab_ai") },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "Lab AI") },
                    label = { Text("Lab AI") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CyanAccent,
                        indicatorColor = CyanAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == "pustaka",
                    onClick = { onTabSelected("pustaka") },
                    icon = { Icon(Icons.Default.Folder, contentDescription = "Pustaka") },
                    label = { Text("Pustaka") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CyanAccent,
                        indicatorColor = CyanAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == "saya",
                    onClick = { onTabSelected("saya") },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Saya") },
                    label = { Text("Saya") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = CyanAccent,
                        indicatorColor = CyanAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary
                    )
                )
            }
        }
    ) { paddingValues ->
        when (selectedBottomTab) {
            "lab_ai" -> {
                Box(modifier = Modifier.padding(paddingValues)) {
                    LabAIScreen(onToolClick = onToolClick)
                }
            }
            "template" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(DarkBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Katalog Template CapCut", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            "pustaka" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(DarkBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Pustaka Stok Video & Audio", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            "saya" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .background(DarkBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Profil Pengguna & Proyek Terikat", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            else -> {
                // Edit Tab (Screenshots 5 & 4)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    // --- TOP PROMO BANNER matching Screenshot 5 ---
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF007A87), DarkBg)
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White.copy(alpha = 0.2f))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Diamond, contentDescription = "PRO", tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "dar selama 7 hari dengan biaya Rp0",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            IconButton(
                                onClick = {
                                    Toast.makeText(context, "Pencarian Proyek & Fitur", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(DarkSurfaceVariant, CircleShape)
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Cari", tint = TextPrimary, modifier = Modifier.size(20.dp))
                            }
                        }
                    }

                    // --- HERO SECTION: Video create Get started > ---
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text("Video create", color = TextSecondary, fontSize = 14.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onNewProjectClick() }
                        ) {
                            Text(
                                "Get started",
                                color = TextPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // --- HERO CARDS: Video baru & Edit foto ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // "Video baru" Card (+ Icon)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .clickable { onNewProjectClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(Color.Black, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = "Video baru",
                                            tint = Color.White,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Video baru",
                                        color = Color.Black,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // "Edit foto" Card
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(DarkSurface)
                                    .border(1.dp, DarkBorder, RoundedCornerShape(16.dp))
                                    .clickable { onNewProjectClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(DarkSurfaceVariant, RoundedCornerShape(10.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Photo,
                                            contentDescription = "Edit foto",
                                            tint = TextPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        "Edit foto",
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // --- RECENT PROJECTS HORIZONTAL ROW ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Proyek Terkini", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Lihat semua",
                                color = TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.clickable {
                                    Toast.makeText(context, "Daftar Semua Proyek", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            sampleProjects.forEach { proj ->
                                Box(
                                    modifier = Modifier
                                        .width(110.dp)
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DarkSurface)
                                        .border(1.dp, DarkBorder, RoundedCornerShape(12.dp))
                                        .clickable { onOpenProject(proj) }
                                ) {
                                    // Dummy Thumbnail background
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(DarkSurfaceVariant),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCut,
                                            contentDescription = null,
                                            tint = TextSecondary,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    // Duration Overlay
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(proj.durationFormatted, color = Color.White, fontSize = 10.sp)
                                    }

                                    // Title Badge
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Text(proj.title, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // --- SHORTCUT TOOLS GRID ---
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Alat Populer", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Semua alat",
                                color = CyanAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clickable { onTabSelected("lab_ai") }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            shortcutTools.forEach { tool ->
                                ShortcutToolItem(
                                    tool = tool,
                                    onClick = { onToolClick(tool.id) }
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
fun ShortcutToolItem(
    tool: AiToolItem,
    onClick: () -> Unit
) {
    val iconVector = when (tool.iconName) {
        "movie_filter" -> Icons.Default.MovieFilter
        "face" -> Icons.Default.Face
        "auto_awesome" -> Icons.Default.AutoAwesome
        "photo" -> Icons.Default.CropOriginal
        "video_call" -> Icons.Default.VideoCall
        "auto_fix" -> Icons.Default.AutoFixHigh
        else -> Icons.Default.Star
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(DarkSurface, RoundedCornerShape(14.dp))
                .border(1.dp, DarkBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = tool.title,
                tint = CyanAccent,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tool.title,
            color = TextSecondary,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
