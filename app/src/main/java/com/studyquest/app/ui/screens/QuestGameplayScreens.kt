package com.studyquest.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.audio.StudyNarrator
import com.studyquest.app.model.Flashcard
import com.studyquest.app.model.QuizQuestion
import com.studyquest.app.ui.components.RpgHealthBar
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
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BossBattleScreen(
    bossName: String,
    questions: List<QuizQuestion>,
    hintPotions: Int,
    narrator: StudyNarrator,
    onUseHintPotion: () -> Boolean,
    onBack: () -> Unit,
    onVictory: (bonusXp: Int) -> Unit
) {
    val bossMaxHp = (questions.size * 25).coerceAtLeast(25)
    var bossHp by remember(bossName) { mutableIntStateOf(bossMaxHp) }
    var heroHp by remember(bossName) { mutableIntStateOf(100) }
    var currentIndex by remember(bossName) { mutableIntStateOf(0) }
    var selectedOption by remember(bossName) { mutableStateOf<Int?>(null) }
    var hiddenOptions by remember(bossName) { mutableStateOf<Set<Int>>(emptySet()) }
    var correctCount by remember(bossName) { mutableIntStateOf(0) }
    var battleFinished by remember(bossName) { mutableStateOf(false) }

    val currentQuestion = questions.getOrNull(currentIndex)

    DisposableEffect(bossName) {
        onDispose { narrator.stop() }
    }

    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text("Boss Battle Arena", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        narrator.stop()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RpgSurface,
                    titleContentColor = RpgCrimson,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        if (battleFinished || currentQuestion == null) {
            val isVictory = heroHp > 0 && correctCount >= (questions.size / 2).coerceAtLeast(1)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background((if (isVictory) RpgGold else RpgCrimson).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = if (isVictory) RpgGold else RpgCrimson,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (isVictory) "VICTORY!" else "HERO TERLUKA!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isVictory) RpgGold else RpgCrimson
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Jawaban benar: $correctCount dari ${questions.size} soal.\nSisa HP Hero: $heroHp / 100",
                    textAlign = TextAlign.Center,
                    color = RpgTextSecondary
                )
                Spacer(Modifier.height(24.dp))
                if (isVictory) {
                    val bonusXp = if (heroHp == 100) 30 else 0
                    Button(
                        onClick = { onVictory(bonusXp) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RpgGold)
                    ) {
                        Text("Klaim XP & Loot Boss!", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Button(
                        onClick = {
                            bossHp = bossMaxHp
                            heroHp = 100
                            currentIndex = 0
                            selectedOption = null
                            hiddenOptions = emptySet()
                            correctCount = 0
                            battleFinished = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                    ) { Text("Tantang Ulang Boss", fontWeight = FontWeight.Bold) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, RpgCrimson.copy(alpha = 0.5f)),
                        colors = CardDefaults.cardColors(containerColor = RpgSurface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("BOSS: $bossName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = RpgCrimson)
                            Spacer(Modifier.height(8.dp))
                            RpgHealthBar("Boss HP", bossHp, bossMaxHp, RpgCrimson)
                            Spacer(Modifier.height(12.dp))
                            RpgHealthBar("Hero HP", heroHp, 100, RpgEmerald)
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = RpgSurfaceVariant.copy(alpha = 0.7f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Serangan ${currentIndex + 1} / ${questions.size}", style = MaterialTheme.typography.labelMedium, color = RpgGold, fontWeight = FontWeight.Bold)
                                if (selectedOption == null && hiddenOptions.isEmpty() && hintPotions > 0) {
                                    OutlinedButton(
                                        onClick = {
                                            if (onUseHintPotion()) {
                                                hiddenOptions = currentQuestion.options.indices
                                                    .filter { it != currentQuestion.correctIndex }
                                                    .shuffled()
                                                    .take(2)
                                                    .toSet()
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Science, contentDescription = null, tint = RpgCyan, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hint ($hintPotions)", fontSize = 12.sp, color = RpgCyan)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(currentQuestion.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = RpgTextPrimary)
                        }
                    }
                }

                itemsIndexed(currentQuestion.options) { idx, optionText ->
                    if (idx !in hiddenOptions) {
                        val isSelected = selectedOption == idx
                        val isCorrect = idx == currentQuestion.correctIndex
                        val borderColor = when {
                            selectedOption == null -> RpgPurple.copy(alpha = 0.45f)
                            isCorrect -> RpgEmerald
                            isSelected -> RpgCrimson
                            else -> RpgSurfaceVariant
                        }
                        val bgColor = when {
                            selectedOption == null -> RpgSurface
                            isCorrect -> RpgEmerald.copy(alpha = 0.2f)
                            isSelected -> RpgCrimson.copy(alpha = 0.2f)
                            else -> RpgSurface.copy(alpha = 0.5f)
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = selectedOption == null) {
                                    selectedOption = idx
                                    if (idx == currentQuestion.correctIndex) {
                                        correctCount++
                                        bossHp = (bossHp - 25).coerceAtLeast(0)
                                        narrator.speak("Serangan tepat! ${currentQuestion.explanation}")
                                    } else {
                                        heroHp = (heroHp - 25).coerceAtLeast(0)
                                        narrator.speak("Hati-hati, Boss menyerang! ${currentQuestion.explanation}")
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, borderColor),
                            colors = CardDefaults.cardColors(containerColor = bgColor)
                        ) {
                            Text("${('A' + idx)}. $optionText", style = MaterialTheme.typography.bodyMedium, color = RpgTextPrimary, modifier = Modifier.padding(15.dp))
                        }
                    }
                }

                item {
                    AnimatedVisibility(visible = selectedOption != null) {
                        val ok = selectedOption == currentQuestion.correctIndex
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = (if (ok) RpgEmerald else RpgCrimson).copy(alpha = 0.16f)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (ok) "CRITICAL HIT! (-25 Boss HP)" else "BOSS MENYERANG! (-25 Hero HP)",
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (ok) RpgEmerald else RpgCrimson
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(currentQuestion.explanation, style = MaterialTheme.typography.bodySmall, color = RpgTextPrimary)
                                }
                            }
                            Button(
                                onClick = {
                                    narrator.stop()
                                    if (heroHp <= 0 || currentIndex + 1 >= questions.size) {
                                        battleFinished = true
                                    } else {
                                        currentIndex++
                                        selectedOption = null
                                        hiddenOptions = emptySet()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                            ) {
                                Text(if (heroHp <= 0 || currentIndex + 1 >= questions.size) "Lihat Hasil Pertarungan" else "Lanjut Serangan Berikutnya", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardQuestScreen(
    title: String,
    cards: List<Flashcard>,
    narrator: StudyNarrator,
    onBack: () -> Unit
) {
    var index by remember(title) { mutableIntStateOf(0) }
    var flipped by remember(title) { mutableStateOf(false) }

    DisposableEffect(title) {
        onDispose { narrator.stop() }
    }

    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text("Flashcard: $title", maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        narrator.stop()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RpgSurface,
                    titleContentColor = RpgCyan,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        if (cards.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Belum ada flashcard.", color = RpgTextSecondary)
            }
        } else {
            val card = cards[index]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Kartu ${index + 1} dari ${cards.size} • Ketuk kartu untuk membalik", color = RpgTextSecondary)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .clickable {
                            flipped = !flipped
                            narrator.speak(if (flipped) card.back else card.front)
                        },
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(2.dp, if (flipped) RpgEmerald else RpgCyan),
                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (flipped) "JAWABAN / KONSEP" else "PERTANYAAN", fontWeight = FontWeight.Bold, color = if (flipped) RpgEmerald else RpgCyan)
                        Spacer(Modifier.height(16.dp))
                        Text(if (flipped) card.back else card.front, style = MaterialTheme.typography.titleMedium, color = RpgTextPrimary, textAlign = TextAlign.Center)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { if (index > 0) { index--; flipped = false } },
                        enabled = index > 0,
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) { Text("Sebelumnya") }
                    Button(
                        onClick = {
                            if (index < cards.lastIndex) {
                                index++
                                flipped = false
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RpgCyan)
                    ) {
                        Text(if (index < cards.lastIndex) "Berikutnya" else "Selesai", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusDungeonScreen(
    onBack: () -> Unit,
    onComplete: (minutes: Int) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var remainingSeconds by remember { mutableIntStateOf(15 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        } else if (isRunning && remainingSeconds == 0) {
            isRunning = false
            onComplete(selectedMinutes)
        }
    }

    val totalSeconds = (selectedMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())

    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text("Focus Dungeon", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RpgSurface,
                    titleContentColor = RpgEmerald,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 15, 25).forEach { preset ->
                    FilterChip(
                        selected = selectedMinutes == preset,
                        onClick = {
                            if (!isRunning) {
                                selectedMinutes = preset
                                remainingSeconds = preset * 60
                            }
                        },
                        label = { Text("$preset mnt") }
                    )
                }
            }

            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(220.dp),
                    strokeWidth = 12.dp,
                    color = RpgEmerald,
                    trackColor = RpgSurfaceVariant
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = String.format("%02d:%02d", remainingSeconds / 60, remainingSeconds % 60),
                        fontSize = 44.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RpgTextPrimary
                    )
                    Text(if (isRunning) "Mode Fokus Aktif..." else "Siap Fokus Belajar", color = RpgTextSecondary)
                }
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { isRunning = !isRunning },
                        modifier = Modifier.weight(1f).height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) RpgCrimson else RpgEmerald)
                    ) {
                        Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRunning) "Jeda" else "Mulai Fokus", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            isRunning = false
                            remainingSeconds = selectedMinutes * 60
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Icon(Icons.Default.Refresh, contentDescription = "Reset") }
                }
                OutlinedButton(
                    onClick = {
                        isRunning = false
                        val mins = ((totalSeconds - remainingSeconds) / 60).coerceAtLeast(1)
                        onComplete(mins)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Selesaikan Sesi Sekarang (+XP)", color = RpgGold) }
            }
        }
    }
}
