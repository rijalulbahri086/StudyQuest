package com.studyquest.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.Badge
import com.studyquest.app.model.CourseDungeon
import com.studyquest.app.model.DungeonFloor
import com.studyquest.app.model.LearningModule
import com.studyquest.app.model.StudyQuestState
import com.studyquest.app.model.TutorStyle
import com.studyquest.app.ui.components.HeroHeaderCard
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgCrimson
import com.studyquest.app.ui.theme.RpgCyan
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary
import com.studyquest.app.updater.AppUpdateChecker
import com.studyquest.app.updater.AppUpdateInfo

@Composable
fun HomeScreen(
    state: StudyQuestState,
    onUploadClick: () -> Unit,
    onLoadDemo: (Int) -> Unit,
    onOpenDungeon: (CourseDungeon) -> Unit,
    onOpenFocus: () -> Unit
) {
    val completedModules = state.dungeons.sumOf { it.completedModules }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroHeaderCard(hero = state.hero, completedModulesCount = completedModules)
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onUploadClick,
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upload Materi", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RpgEmerald.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = RpgEmerald, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Focus Mode", color = RpgEmerald, fontSize = 13.sp)
                }
            }
        }

        // AI Status pill
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RpgSurface,
                border = BorderStroke(1.dp, if (state.aiSettings.apiKey.isNotBlank()) RpgEmerald.copy(alpha = 0.5f) else RpgGold.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = if (state.aiSettings.apiKey.isNotBlank()) RpgEmerald else RpgGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (state.aiSettings.apiKey.isNotBlank()) {
                            "AI Aktif (${state.aiSettings.modelId}) • Narator ${if (state.aiSettings.narratorEnabled) "ON" else "OFF"}"
                        } else {
                            "Mode Offline Aktif • Isi Gemini API Key di tab Hero untuk AI Penuh!"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = RpgTextPrimary
                    )
                }
            }
        }

        if (state.dungeons.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RpgGold.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Mulai Dungeon Mata Kuliahmu!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RpgGold
                        )
                        Text(
                            text = "1 Dungeon = 1 Mata Kuliah. Upload PDF/PPT/DOC lalu centang topik ujian saja — atau coba Dungeon Demo TI (Live Binary Tree + Bedah Kode + Narator Suara):",
                            style = MaterialTheme.typography.bodySmall,
                            color = RpgTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onLoadDemo(0) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                            ) {
                                Text("Demo: Struktur Data & Tree", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onLoadDemo(1) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RpgSurfaceVariant)
                            ) {
                                Text("Demo: Jaringan Web", fontSize = 11.sp, color = RpgTextPrimary)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "Dungeon Mata Kuliah Aktif",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RpgTextPrimary
                )
            }
            items(state.dungeons, key = { it.id }) { dungeon ->
                DungeonSummaryCard(
                    dungeon = dungeon,
                    onClick = { onOpenDungeon(dungeon) },
                    onDelete = null
                )
            }
        }
    }
}

@Composable
fun DungeonsScreen(
    state: StudyQuestState,
    onCreateDungeon: (String, String) -> Unit,
    onUploadClick: () -> Unit,
    onLoadDemo: (Int) -> Unit,
    onOpenDungeon: (CourseDungeon) -> Unit,
    onDeleteDungeon: (String) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Dungeon Mata Kuliah", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RpgTextPrimary)
                    Text("1 Dungeon = 1 Mata Kuliah • Tiap file jadi Floor saling terikat.", style = MaterialTheme.typography.bodySmall, color = RpgTextSecondary)
                }
                IconButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Buat Dungeon", tint = RpgGold)
                }
            }
        }

        item {
            Button(
                onClick = onUploadClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Upload PDF / PPT / DOC (Pilih Topik)", fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onLoadDemo(0) }, modifier = Modifier.weight(1f)) {
                    Text("+ Demo Struktur Data", fontSize = 11.sp, color = RpgGold)
                }
                OutlinedButton(onClick = { onLoadDemo(1) }, modifier = Modifier.weight(1f)) {
                    Text("+ Demo Jaringan Web", fontSize = 11.sp, color = RpgCyan)
                }
            }
        }

        items(state.dungeons, key = { it.id }) { dungeon ->
            DungeonSummaryCard(
                dungeon = dungeon,
                onClick = { onOpenDungeon(dungeon) },
                onDelete = { onDeleteDungeon(dungeon.id) }
            )
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = RpgSurface,
            title = { Text("Buat Dungeon Mata Kuliah", color = RpgGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Mata Kuliah") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Deskripsi Singkat") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateDungeon(name, desc)
                    showCreateDialog = false
                }) { Text("Buat") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun DungeonSummaryCard(
    dungeon: CourseDungeon,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = RpgSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RpgPurple.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Code, contentDescription = null, tint = RpgGold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dungeon.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RpgTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${dungeon.floors.size} Floor • ${dungeon.completedModules}/${dungeon.totalModules} Modul",
                        style = MaterialTheme.typography.labelSmall,
                        color = RpgCyan
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Hapus", tint = RpgTextSecondary)
                    }
                } else {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Masuk", tint = RpgGold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(dungeon.description, style = MaterialTheme.typography.bodySmall, color = RpgTextSecondary, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { dungeon.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = RpgEmerald,
                trackColor = RpgSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DungeonDetailScreen(
    dungeon: CourseDungeon,
    onBack: () -> Unit,
    onUploadToDungeon: () -> Unit,
    onOpenModule: (DungeonFloor, LearningModule) -> Unit,
    onStartMiniBoss: (DungeonFloor) -> Unit,
    onStartFlashcards: (DungeonFloor) -> Unit,
    onStartFinalBoss: () -> Unit
) {
    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text(dungeon.courseName, maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RpgSurface,
                    titleContentColor = RpgGold,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Button(
                    onClick = onUploadToDungeon,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("+ Tambah Floor Baru (Upload PDF/PPT/DOC)", fontWeight = FontWeight.Bold)
                }
            }

            if (dungeon.floors.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RpgSurface)
                    ) {
                        Text(
                            text = "Dungeon ini belum punya Floor materi. Tekan tombol Upload di atas untuk memasukkan materi pertemuan 1!",
                            color = RpgTextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(dungeon.floors, key = { it.id }) { floor ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, if (floor.isFloorCleared) RpgEmerald.copy(alpha = 0.6f) else RpgPurple.copy(alpha = 0.45f)),
                        colors = CardDefaults.cardColors(containerColor = RpgSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = RpgPurple.copy(alpha = 0.25f)) {
                                    Text(
                                        text = "FLOOR ${floor.floorNumber} • ${floor.materialType.label}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RpgGold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = if (floor.generatedByAi) "✨ AI Generated" else "⚡ Offline",
                                    fontSize = 11.sp,
                                    color = RpgCyan,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Text(floor.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RpgTextPrimary)
                            if (floor.loreConnection.isNotBlank()) {
                                Text(floor.loreConnection, style = MaterialTheme.typography.bodySmall, color = RpgTextSecondary)
                            }

                            // Modules inside this Floor
                            floor.modules.forEach { module ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenModule(floor, module) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = RpgBackground,
                                    border = BorderStroke(1.dp, if (module.isCompleted) RpgEmerald else RpgSurfaceVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (module.isCompleted) Icons.Default.CheckCircle else if (module.codeWalkthrough != null) Icons.Default.Code else Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (module.isCompleted) RpgEmerald else RpgGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(module.title, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RpgTextPrimary)
                                            Text(
                                                text = buildString {
                                                    append("Penjelasan")
                                                    if (module.visualAnimation != null) append(" + Animasi 2D")
                                                    if (module.codeWalkthrough != null) append(" + Bedah Kode Live")
                                                    append(" + ${module.miniGame.type.displayName}")
                                                },
                                                fontSize = 11.sp,
                                                color = RpgCyan
                                            )
                                        }
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Belajar", tint = RpgGold)
                                    }
                                }
                            }

                            // Floor Actions: Mini-Boss & Flashcards
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (floor.miniBossQuestions.isNotEmpty()) {
                                    Button(
                                        onClick = { onStartMiniBoss(floor) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RpgCrimson)
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (floor.miniBossDefeated) "Rematch Boss" else "Mini-Boss", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (floor.flashcards.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = { onStartFlashcards(floor) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Style, contentDescription = null, tint = RpgCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Flashcard", fontSize = 12.sp, color = RpgCyan)
                                    }
                                }
                            }
                        }
                    }
                }

                // Final Boss Dungeon Card
                if (dungeon.canChallengeFinalBoss) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.5.dp, RpgCrimson),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF28121E))
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("⚔️ FINAL BOSS DUNGEON", fontWeight = FontWeight.ExtraBold, color = RpgCrimson, fontSize = 14.sp)
                                Text(
                                    text = "Ujian gabungan lintas Floor di mata kuliah ${dungeon.courseName} (+160 XP & +80 Gold)!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RpgTextPrimary
                                )
                                Button(
                                    onClick = onStartFinalBoss,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = RpgCrimson)
                                ) {
                                    Text(if (dungeon.finalBossDefeated) "Tantang Ulang Final Boss" else "Tantang Final Boss!", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeroProfileScreen(
    state: StudyQuestState,
    availableModels: List<String>,
    updateInfo: AppUpdateInfo?,
    onUpdateProfile: (String, String) -> Unit,
    onBuyHintPotion: () -> Unit,
    onSaveAiSettings: (String, String, TutorStyle, Boolean, Float, String) -> Unit,
    onFetchModels: (String) -> Unit,
    onTestAi: (String, String) -> Unit,
    onCheckUpdate: (String) -> Unit
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }

    var apiKey by remember(state.aiSettings.apiKey) { mutableStateOf(state.aiSettings.apiKey) }
    var modelId by remember(state.aiSettings.modelId) { mutableStateOf(state.aiSettings.modelId) }
    var tutorStyle by remember(state.aiSettings.tutorStyle) { mutableStateOf(state.aiSettings.tutorStyle) }
    var narratorEnabled by remember(state.aiSettings.narratorEnabled) { mutableStateOf(state.aiSettings.narratorEnabled) }
    var narratorRate by remember(state.aiSettings.narratorRate) { mutableFloatStateOf(state.aiSettings.narratorRate) }
    var githubRepo by remember(state.aiSettings.githubUpdateRepo) { mutableStateOf(state.aiSettings.githubUpdateRepo) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hero, AI & Update", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = RpgTextPrimary)
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Profil", tint = RpgGold)
                }
            }
        }

        item {
            HeroHeaderCard(
                hero = state.hero,
                completedModulesCount = state.dungeons.sumOf { it.completedModules }
            )
        }

        // Custom Gemini AI & Narrator Settings Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.6f)),
                colors = CardDefaults.cardColors(containerColor = RpgSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("✨ Pengaturan AI Custom & Narator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RpgGold)

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API Key (Google AI Studio)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Model Tersedia:", style = MaterialTheme.typography.labelMedium, color = RpgTextSecondary)
                        TextButton(onClick = { onFetchModels(apiKey) }) {
                            Text("🔄 Muat Model Aktif", fontSize = 12.sp, color = RpgCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableModels) { preset ->
                            FilterChip(
                                selected = modelId == preset,
                                onClick = { modelId = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = modelId,
                        onValueChange = { modelId = it },
                        label = { Text("Custom Gemini Model ID") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Text("Gaya Tutor AI:", style = MaterialTheme.typography.labelMedium, color = RpgTextSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(TutorStyle.entries) { style ->
                            FilterChip(
                                selected = tutorStyle == style,
                                onClick = { tutorStyle = style },
                                label = { Text(style.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("🔊 Suara Narator Global (id-ID)", color = RpgTextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Switch(checked = narratorEnabled, onCheckedChange = { narratorEnabled = it })
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onSaveAiSettings(apiKey, modelId, tutorStyle, narratorEnabled, narratorRate, githubRepo) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
                        ) {
                            Text("Simpan", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onTestAi(apiKey, modelId) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Koneksi AI", color = RpgCyan, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // App Update Checker Card (GitHub Releases)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, RpgCyan.copy(alpha = 0.45f)),
                colors = CardDefaults.cardColors(containerColor = RpgSurface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = RpgCyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Update Aplikasi (v${AppUpdateChecker.CURRENT_APP_VERSION})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = RpgTextPrimary
                        )
                    }
                    OutlinedTextField(
                        value = githubRepo,
                        onValueChange = { githubRepo = it },
                        label = { Text("GitHub Repo (contoh: username/StudyQuest)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                onSaveAiSettings(apiKey, modelId, tutorStyle, narratorEnabled, narratorRate, githubRepo)
                                onCheckUpdate(githubRepo)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cek Update GitHub", color = RpgGold, fontSize = 12.sp)
                        }
                        if (updateInfo?.isUpdateAvailable == true) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.downloadUrl))
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
                            ) {
                                Text("Download v${updateInfo.latestVersion}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Potion Shop
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RpgSurface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Science, contentDescription = null, tint = RpgCyan, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Hint Potion (${state.hero.hintPotions} dimiliki)", fontWeight = FontWeight.Bold, color = RpgTextPrimary, fontSize = 14.sp)
                        Text("Eliminasi 2 jawaban salah saat Boss Battle.", fontSize = 12.sp, color = RpgTextSecondary)
                    }
                    Button(
                        onClick = onBuyHintPotion,
                        colors = ButtonDefaults.buttonColors(containerColor = RpgGold)
                    ) { Text("40 G", color = Color.Black, fontWeight = FontWeight.Bold) }
                }
            }
        }

        item {
            Text(
                text = "Koleksi Badges (${state.badges.count { it.isUnlocked }}/${state.badges.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RpgTextPrimary
            )
        }

        items(state.badges, key = { it.id }) { badge ->
            BadgeRowCard(badge = badge)
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(state.hero.name) }
        var majorInput by remember { mutableStateOf(state.hero.major) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = RpgSurface,
            title = { Text("Edit Profil Hero", color = RpgGold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Nama Hero") }, singleLine = true)
                    OutlinedTextField(value = majorInput, onValueChange = { majorInput = it }, label = { Text("Jurusan Kuliah") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(nameInput, majorInput)
                    showEditDialog = false
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun BadgeRowCard(badge: Badge) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (badge.isUnlocked) RpgGold.copy(alpha = 0.55f) else RpgSurfaceVariant),
        colors = CardDefaults.cardColors(containerColor = if (badge.isUnlocked) RpgSurface else RpgSurface.copy(alpha = 0.55f))
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (badge.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                contentDescription = null,
                tint = if (badge.isUnlocked) RpgGold else RpgTextSecondary
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(badge.title, fontWeight = FontWeight.Bold, color = if (badge.isUnlocked) RpgTextPrimary else RpgTextSecondary, fontSize = 14.sp)
                Text(badge.description, fontSize = 12.sp, color = RpgTextSecondary)
            }
            if (badge.isUnlocked) {
                Text("TERBUKA", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RpgEmerald)
            }
        }
    }
}
