package com.studyquest.app.ui.minigames

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.model.MiniGameData
import com.studyquest.app.model.MiniGameType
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

/**
 * Modular Mini-Game dispatcher supporting all 4 interactive games:
 * Concept Match, Sequence Builder, Myth vs Fact, and Rune Fill-in.
 */
@Composable
fun MiniGameStage(
    miniGame: MiniGameData,
    onSpeak: (String) -> Unit,
    onWin: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, RpgCyan.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = RpgSurface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(8.dp), color = RpgCyan.copy(alpha = 0.2f)) {
                    Text(
                        text = "MINI-GAME • ${miniGame.type.displayName.uppercase()}",
                        color = RpgCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = miniGame.instruction,
                style = MaterialTheme.typography.bodySmall,
                color = RpgTextSecondary
            )

            when (miniGame.type) {
                MiniGameType.CONCEPT_MATCH -> ConceptMatchGame(miniGame, onSpeak, onWin)
                MiniGameType.SEQUENCE_BUILDER -> SequenceBuilderGame(miniGame, onSpeak, onWin)
                MiniGameType.MYTH_VS_FACT -> MythVsFactGame(miniGame, onSpeak, onWin)
                MiniGameType.RUNE_FILL_IN -> RuneFillInGame(miniGame, onSpeak, onWin)
            }
        }
    }
}

@Composable
private fun ConceptMatchGame(
    miniGame: MiniGameData,
    onSpeak: (String) -> Unit,
    onWin: () -> Unit
) {
    val pairs = miniGame.matchPairs
    if (pairs.isEmpty()) {
        Button(onClick = onWin, modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan") }
        return
    }

    val shuffledDefs = remember(pairs) { pairs.shuffled() }
    var selectedTermId by remember(pairs) { mutableStateOf<String?>(null) }
    val matchedIds = remember(pairs) { mutableStateListOf<String>() }
    var feedback by remember(pairs) { mutableStateOf("Pilih 1 Istilah, lalu pilih Analogi/Penjelasan yang cocok.") }

    Text(text = feedback, style = MaterialTheme.typography.labelMedium, color = RpgGold)

    Text("1. Pilih Istilah:", style = MaterialTheme.typography.labelSmall, color = RpgTextSecondary)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        pairs.forEach { pair ->
            val isMatched = pair.id in matchedIds
            val isSelected = selectedTermId == pair.id
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isMatched) { selectedTermId = pair.id },
                shape = RoundedCornerShape(10.dp),
                color = when {
                    isMatched -> RpgEmerald.copy(alpha = 0.2f)
                    isSelected -> RpgPurple.copy(alpha = 0.35f)
                    else -> RpgBackground
                },
                border = BorderStroke(
                    1.5.dp,
                    when {
                        isMatched -> RpgEmerald
                        isSelected -> RpgGold
                        else -> RpgSurfaceVariant
                    }
                )
            ) {
                Text(
                    text = if (isMatched) "✓ ${pair.term}" else pair.term,
                    color = RpgTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(11.dp)
                )
            }
        }
    }

    Text("2. Pasangkan dengan Penjelasan:", style = MaterialTheme.typography.labelSmall, color = RpgTextSecondary)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shuffledDefs.forEach { pair ->
            val isMatched = pair.id in matchedIds
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isMatched) {
                        val termId = selectedTermId
                        if (termId == null) {
                            feedback = "Ketuk dulu 1 istilah di atas ya!"
                        } else if (termId == pair.id) {
                            matchedIds.add(pair.id)
                            selectedTermId = null
                            val msg = "Tepat! ${pair.term} cocok dengan ${pair.definition}"
                            feedback = msg
                            onSpeak(msg)
                        } else {
                            feedback = "Belum cocok, coba pasangan lain!"
                            selectedTermId = null
                            onSpeak("Belum cocok, coba pasangan lain.")
                        }
                    },
                shape = RoundedCornerShape(10.dp),
                color = if (isMatched) RpgEmerald.copy(alpha = 0.16f) else RpgBackground,
                border = BorderStroke(1.dp, if (isMatched) RpgEmerald else RpgSurfaceVariant)
            ) {
                Text(
                    text = pair.definition,
                    color = if (isMatched) RpgEmerald else RpgTextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(11.dp)
                )
            }
        }
    }

    if (matchedIds.size == pairs.size) {
        Button(
            onClick = onWin,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
        ) {
            Text("Semua Cocok! Klaim XP Modul", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SequenceBuilderGame(
    miniGame: MiniGameData,
    onSpeak: (String) -> Unit,
    onWin: () -> Unit
) {
    val correctOrder = miniGame.sequenceSteps
    if (correctOrder.isEmpty()) {
        Button(onClick = onWin, modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan") }
        return
    }

    val shuffled = remember(correctOrder) { correctOrder.shuffled() }
    val chosen = remember(correctOrder) { mutableStateListOf<String>() }
    var feedback by remember(correctOrder) { mutableStateOf("Ketuk langkah dari urutan pertama sampai terakhir.") }
    var solved by remember(correctOrder) { mutableStateOf(false) }

    Text(text = feedback, style = MaterialTheme.typography.labelMedium, color = if (solved) RpgEmerald else RpgGold)

    // Chosen order preview
    if (chosen.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            chosen.forEachIndexed { idx, step ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = RpgEmerald.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, RpgEmerald)
                ) {
                    Text(
                        text = "${idx + 1}. $step",
                        color = RpgTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp)
                    )
                }
            }
        }
    }

    // Remaining choices
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shuffled.filterNot { it in chosen }.forEach { step ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val expected = correctOrder[chosen.size]
                        if (step == expected) {
                            chosen.add(step)
                            if (chosen.size == correctOrder.size) {
                                solved = true
                                feedback = "Sempurna! Urutan algoritma/konsep kamu 100% tepat!"
                                onSpeak(feedback)
                            } else {
                                feedback = "Langkah ${chosen.size} benar! Pilih langkah berikutnya."
                                onSpeak("Benar! Langkah ${chosen.size}: $step")
                            }
                        } else {
                            feedback = "Ups, belum tepat untuk langkah ke-${chosen.size + 1}. Coba cek lagi!"
                            onSpeak("Belum tepat untuk urutan ke ${chosen.size + 1}, coba langkah lain.")
                        }
                    },
                shape = RoundedCornerShape(10.dp),
                color = RpgBackground,
                border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f))
            ) {
                Text(
                    text = step,
                    color = RpgTextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(11.dp)
                )
            }
        }
    }

    if (solved) {
        Button(
            onClick = onWin,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
        ) {
            Text("Urutan Benar! Klaim XP Modul", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun MythVsFactGame(
    miniGame: MiniGameData,
    onSpeak: (String) -> Unit,
    onWin: () -> Unit
) {
    val statements = miniGame.mythStatements
    if (statements.isEmpty()) {
        Button(onClick = onWin, modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan") }
        return
    }

    var idx by remember(statements) { mutableIntStateOf(0) }
    var answeredCorrect by remember(statements) { mutableStateOf<Boolean?>(null) }
    val item = statements[idx]

    Text(
        text = "Pernyataan ${idx + 1} / ${statements.size}",
        style = MaterialTheme.typography.labelMedium,
        color = RpgGold
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RpgBackground,
        border = BorderStroke(1.dp, RpgSurfaceVariant)
    ) {
        Text(
            text = "\"${item.statement}\"",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = RpgTextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        )
    }

    if (answeredCorrect == null) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = {
                    val ok = item.isFact
                    answeredCorrect = ok
                    onSpeak((if (ok) "Benar! " else "Kurang tepat. ") + item.explanation)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
            ) {
                Text("FAKTA", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    val ok = !item.isFact
                    answeredCorrect = ok
                    onSpeak((if (ok) "Benar, itu mitos! " else "Sebenarnya itu fakta. ") + item.explanation)
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = RpgCrimson)
            ) {
                Text("MITOS", fontWeight = FontWeight.Bold)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = (if (answeredCorrect == true) RpgEmerald else RpgCrimson).copy(alpha = 0.18f)
        ) {
            Text(
                text = (if (answeredCorrect == true) "✓ Tepat! " else "✗ Info: ") + item.explanation,
                color = RpgTextPrimary,
                fontSize = 12.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            )
        }
        Button(
            onClick = {
                if (idx < statements.lastIndex) {
                    idx++
                    answeredCorrect = null
                } else {
                    onWin()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
        ) {
            Text(if (idx < statements.lastIndex) "Pernyataan Berikutnya" else "Klaim XP Modul", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun RuneFillInGame(
    miniGame: MiniGameData,
    onSpeak: (String) -> Unit,
    onWin: () -> Unit
) {
    val blanks = miniGame.runeBlanks
    if (blanks.isEmpty()) {
        Button(onClick = onWin, modifier = Modifier.fillMaxWidth()) { Text("Lanjutkan") }
        return
    }

    var idx by remember(blanks) { mutableIntStateOf(0) }
    var chosenRune by remember(blanks) { mutableStateOf<String?>(null) }
    val item = blanks[idx]

    Text(
        text = "Mantra ${idx + 1} / ${blanks.size}",
        style = MaterialTheme.typography.labelMedium,
        color = RpgGold
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RpgBackground,
        border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f))
    ) {
        Text(
            text = item.sentenceWithBlank,
            style = MaterialTheme.typography.bodyMedium,
            color = RpgTextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item.runeOptions.forEach { rune ->
            val isCorrect = rune.equals(item.correctRune, ignoreCase = true)
            val isPicked = chosenRune == rune
            OutlinedButton(
                onClick = {
                    if (chosenRune == null) {
                        chosenRune = rune
                        onSpeak((if (isCorrect) "Mantra aktif! " else "Belum tepat. ") + item.explanation)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.5.dp,
                    when {
                        chosenRune == null -> RpgCyan.copy(alpha = 0.6f)
                        isCorrect -> RpgEmerald
                        isPicked -> RpgCrimson
                        else -> RpgSurfaceVariant
                    }
                )
            ) {
                Text(rune, color = RpgTextPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (chosenRune != null) {
        Text(text = item.explanation, fontSize = 12.sp, color = RpgGold)
        Button(
            onClick = {
                if (idx < blanks.lastIndex) {
                    idx++
                    chosenRune = null
                } else {
                    onWin()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
        ) {
            Text(if (idx < blanks.lastIndex) "Lanjut Mantra Berikutnya" else "Klaim XP Modul", fontWeight = FontWeight.Bold)
        }
    }
}
