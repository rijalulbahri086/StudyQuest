package com.studyquest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.studyquest.app.audio.StudyNarrator
import com.studyquest.app.model.LearningModule
import com.studyquest.app.ui.components.NarratorControlBar
import com.studyquest.app.ui.minigames.MiniGameStage
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgCyan
import com.studyquest.app.ui.theme.RpgEmerald
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgSurfaceVariant
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary
import com.studyquest.app.ui.visualizers.ConceptVisualizerCanvas

/**
 * Interactive Learning Module Screen with:
 * - Global Indonesian Voice Narrator everywhere
 * - Animated Concept Stage (Tree / Array-Stack / Flow)
 * - Real-Time Line-by-Line Code Walkthrough + Live Tree/Visual + Memory Watch
 * - Ask AI Mentor
 * - Playable Mini-Game
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearningModuleScreen(
    module: LearningModule,
    narrator: StudyNarrator,
    narratorEnabled: Boolean,
    narratorRate: Float,
    onToggleNarrator: () -> Unit,
    onSelectNarratorRate: (Float) -> Unit,
    onAskMentor: (question: String, onAnswer: (String) -> Unit) -> Unit,
    onCompleteModule: () -> Unit,
    onBack: () -> Unit
) {
    val hasCode = module.codeWalkthrough != null
    val tabTitles = buildList {
        add("Penjelasan")
        if (hasCode) add("Bedah Kode Live")
        add("Mini-Game")
    }
    var selectedTab by remember(module.id) { mutableIntStateOf(0) }

    // Concept animation state
    val visualSteps = module.visualAnimation?.steps.orEmpty()
    var visualStepIdx by remember(module.id) { mutableIntStateOf(0) }
    var visualAutoRunning by remember(module.id) { mutableStateOf(false) }

    // Code walkthrough state
    val codeWalk = module.codeWalkthrough
    val codeSteps = codeWalk?.steps.orEmpty()
    var codeStepIdx by remember(module.id) { mutableIntStateOf(0) }
    var codeAutoRunning by remember(module.id) { mutableStateOf(false) }

    // AI Mentor Q&A state
    var mentorQuestion by remember(module.id) { mutableStateOf("") }
    var mentorAnswer by remember(module.id) { mutableStateOf<String?>(null) }
    var isAskingMentor by remember(module.id) { mutableStateOf(false) }

    fun speakCurrentContext(forceManual: Boolean = true) {
        val tabName = tabTitles.getOrElse(selectedTab) { "" }
        when (tabName) {
            "Penjelasan" -> {
                val step = visualSteps.getOrNull(visualStepIdx)
                val text = if (step != null) {
                    "${step.title}. ${step.caption}"
                } else {
                    "${module.title}. ${module.explanation}. Analogi: ${module.analogy}"
                }
                narrator.speak(text, forceManual = forceManual)
            }
            "Bedah Kode Live" -> {
                val cs = codeSteps.getOrNull(codeStepIdx)
                if (cs != null) {
                    narrator.speak("${cs.title}. ${cs.explanation}", forceManual = forceManual)
                }
            }
            "Mini-Game" -> {
                narrator.speak("Mini-Game ${module.miniGame.type.displayName}. ${module.miniGame.instruction}", forceManual = forceManual)
            }
        }
    }

    // Stop narrator when leaving screen
    DisposableEffect(module.id) {
        onDispose {
            visualAutoRunning = false
            codeAutoRunning = false
            narrator.stop()
        }
    }

    // Synchronized Auto-Run for Visual Animation
    fun runVisualAutoStep(idx: Int) {
        val step = visualSteps.getOrNull(idx) ?: return
        visualStepIdx = idx
        narrator.speak("${step.title}. ${step.caption}") {
            if (visualAutoRunning && idx < visualSteps.lastIndex) {
                runVisualAutoStep(idx + 1)
            } else if (visualAutoRunning) {
                visualAutoRunning = false
            }
        }
    }

    // Synchronized Auto-Run for Line-by-Line Code Walkthrough
    fun runCodeAutoStep(idx: Int) {
        val step = codeSteps.getOrNull(idx) ?: return
        codeStepIdx = idx
        narrator.speak("${step.title}. ${step.explanation}") {
            if (codeAutoRunning && idx < codeSteps.lastIndex) {
                runCodeAutoStep(idx + 1)
            } else if (codeAutoRunning) {
                codeAutoRunning = false
            }
        }
    }

    Scaffold(
        containerColor = RpgBackground,
        topBar = {
            TopAppBar(
                title = { Text(module.title, maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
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
                    titleContentColor = RpgGold,
                    navigationIconContentColor = RpgTextPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Global Narrator Bar
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                NarratorControlBar(
                    enabled = narratorEnabled,
                    rate = narratorRate,
                    onToggleEnabled = onToggleNarrator,
                    onSelectRate = onSelectNarratorRate,
                    onReplay = { speakCurrentContext() }
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = RpgSurface,
                contentColor = RpgGold
            ) {
                tabTitles.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            visualAutoRunning = false
                            codeAutoRunning = false
                            narrator.stop()
                            selectedTab = idx
                        },
                        text = { Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            val currentTabName = tabTitles.getOrElse(selectedTab) { "Penjelasan" }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentTabName) {
                    "Penjelasan" -> {
                        if (module.loreConnection.isNotBlank()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = RpgPurple.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RpgGold, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = module.loreConnection,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RpgTextPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Animated 2D Concept Stage (ONLY shown when module actually has a visualAnimation)
                        val visual = module.visualAnimation
                        if (visual != null && visualSteps.isNotEmpty()) {
                            val clampedIdx = visualStepIdx.coerceIn(0, visualSteps.lastIndex)
                            val activeStep = visualSteps[clampedIdx]
                            item {
                                ConceptVisualizerCanvas(
                                    visual = visual,
                                    activeNodeId = activeStep.activeNodeId,
                                    visitedNodeIds = activeStep.visitedNodeIds,
                                    stepIndex = clampedIdx,
                                    pointerLabel = activeStep.pointerLabel,
                                    outputSoFar = activeStep.outputSoFar
                                )
                            }
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = activeStep.title,
                                                fontWeight = FontWeight.Bold,
                                                color = RpgGold,
                                                fontSize = 14.sp,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${clampedIdx + 1}/${visualSteps.size}",
                                                fontSize = 12.sp,
                                                color = RpgTextSecondary
                                            )
                                        }
                                        Text(
                                            text = activeStep.caption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RpgTextPrimary
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    visualAutoRunning = false
                                                    visualStepIdx = (visualStepIdx - 1 + visualSteps.size) % visualSteps.size
                                                    val s = visualSteps[visualStepIdx]
                                                    narrator.speak("${s.title}. ${s.caption}")
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("◀ Prev", fontSize = 12.sp) }

                                            Button(
                                                onClick = {
                                                    if (visualAutoRunning) {
                                                        visualAutoRunning = false
                                                        narrator.stop()
                                                    } else {
                                                        visualAutoRunning = true
                                                        runVisualAutoStep(visualStepIdx)
                                                    }
                                                },
                                                modifier = Modifier.weight(1.3f),
                                                colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                                            ) {
                                                Icon(
                                                    if (visualAutoRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (visualAutoRunning) "Pause" else "Auto-Run", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    visualAutoRunning = false
                                                    visualStepIdx = (visualStepIdx + 1) % visualSteps.size
                                                    val s = visualSteps[visualStepIdx]
                                                    narrator.speak("${s.title}. ${s.caption}")
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Next ▶", fontSize = 12.sp) }
                                        }
                                    }
                                }
                            }
                        }

                        // Explanation & Analogy Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = RpgSurface)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Penjelasan Materi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = RpgTextPrimary)
                                        IconButton(onClick = { narrator.speak("${module.explanation}. Analogi: ${module.analogy}", forceManual = true) }) {
                                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Bacakan", tint = RpgCyan)
                                        }
                                    }
                                    Text(module.explanation, style = MaterialTheme.typography.bodyMedium, color = RpgTextPrimary)

                                    if (module.codeSnippet.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = RpgBackground,
                                            border = BorderStroke(1.dp, RpgSurfaceVariant)
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                                Text("Contoh Kode Singkat:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RpgCyan)
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = module.codeSnippet,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    color = RpgGold,
                                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                                )
                                            }
                                        }
                                    }

                                    if (module.analogy.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = RpgGold.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, RpgGold.copy(alpha = 0.4f))
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                                Icon(Icons.Default.Lightbulb, contentDescription = null, tint = RpgGold, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text("Analogi: ${module.analogy}", style = MaterialTheme.typography.bodySmall, color = RpgTextPrimary)
                                            }
                                        }
                                    }

                                    if (module.keyTakeaways.isNotEmpty()) {
                                        Text("Poin Kunci:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = RpgEmerald)
                                        module.keyTakeaways.forEach { point ->
                                            Text("• $point", style = MaterialTheme.typography.bodySmall, color = RpgTextSecondary)
                                        }
                                    }
                                }
                            }
                        }

                        // Ask AI Mentor Card
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, RpgCyan.copy(alpha = 0.4f)),
                                colors = CardDefaults.cardColors(containerColor = RpgSurface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Tanya AI Mentor", fontWeight = FontWeight.Bold, color = RpgCyan, fontSize = 14.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                isAskingMentor = true
                                                onAskMentor("Berikan 1 contoh kasus nyata lain untuk materi ini") { ans ->
                                                    mentorAnswer = ans
                                                    isAskingMentor = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) { Text("Contoh lain?", fontSize = 11.sp) }
                                        OutlinedButton(
                                            onClick = {
                                                isAskingMentor = true
                                                onAskMentor("Jelaskan ulang dengan bahasa paling sederhana untuk pemula") { ans ->
                                                    mentorAnswer = ans
                                                    isAskingMentor = false
                                                }
                                            },
                                            modifier = Modifier.weight(1f),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) { Text("Lebih simpel?", fontSize = 11.sp) }
                                    }
                                    OutlinedTextField(
                                        value = mentorQuestion,
                                        onValueChange = { mentorQuestion = it },
                                        label = { Text("Tanya bagian yang masih bingung...") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            val q = mentorQuestion.trim()
                                            if (q.isNotBlank()) {
                                                isAskingMentor = true
                                                onAskMentor(q) { ans ->
                                                    mentorAnswer = ans
                                                    isAskingMentor = false
                                                }
                                                mentorQuestion = ""
                                            }
                                        },
                                        enabled = !isAskingMentor && mentorQuestion.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = RpgCyan)
                                    ) {
                                        Text(if (isAskingMentor) "AI Mentor sedang berpikir..." else "Tanya & Bacakan Jawaban", color = Color.Black, fontWeight = FontWeight.Bold)
                                    }
                                    val ans = mentorAnswer
                                    if (ans != null) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = RpgBackground) {
                                            Text(ans, style = MaterialTheme.typography.bodySmall, color = RpgTextPrimary, modifier = Modifier.padding(12.dp))
                                        }
                                    }
                                }
                            }
                        }

                        // Next CTA
                        item {
                            Button(
                                onClick = {
                                    visualAutoRunning = false
                                    narrator.stop()
                                    selectedTab = 1
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
                            ) {
                                Icon(if (hasCode) Icons.Default.Code else Icons.Default.SportsEsports, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (hasCode) "Lanjut ke Bedah Kode Real-Time ▶" else "Lanjut ke Mini-Game ▶", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    "Bedah Kode Live" -> {
                        if (codeWalk != null && codeSteps.isNotEmpty()) {
                            val activeCodeStep = codeSteps[codeStepIdx.coerceIn(0, codeSteps.lastIndex)]
                            val linkedVisual = codeWalk.visualData ?: module.visualAnimation

                            // PANEL 1: REAL-TIME SYNCHRONIZED VISUAL (TREE / 2D SCENE / ARRAY)
                            if (linkedVisual != null) {
                                item {
                                    ConceptVisualizerCanvas(
                                        visual = linkedVisual,
                                        activeNodeId = activeCodeStep.activeVisualNodeId,
                                        visitedNodeIds = activeCodeStep.visitedVisualNodeIds,
                                        stepIndex = codeStepIdx,
                                        pointerLabel = "baris ${activeCodeStep.lineIndex + 1}",
                                        outputSoFar = activeCodeStep.outputSoFar
                                    )
                                }
                            }

                            // PANEL 2: LINE-BY-LINE CODE VIEWER
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, RpgPurple.copy(alpha = 0.5f)),
                                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${codeWalk.title} (${codeWalk.language})", fontWeight = FontWeight.Bold, color = RpgGold, fontSize = 13.sp)
                                            Text("Langkah ${codeStepIdx + 1}/${codeSteps.size}", fontSize = 11.sp, color = RpgTextSecondary)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        codeWalk.codeLines.forEachIndexed { lineIdx, lineText ->
                                            val isActiveLine = lineIdx == activeCodeStep.lineIndex
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (isActiveLine) RpgPurple.copy(alpha = 0.35f) else Color.Transparent,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .clickable {
                                                        codeAutoRunning = false
                                                        val targetIdx = codeSteps.indexOfFirst { it.lineIndex == lineIdx }
                                                        if (targetIdx >= 0) {
                                                            codeStepIdx = targetIdx
                                                            val s = codeSteps[targetIdx]
                                                            narrator.speak("${s.title}. ${s.explanation}")
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${lineIdx + 1}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = RpgTextSecondary,
                                                    modifier = Modifier.width(20.dp)
                                                )
                                                Text(
                                                    text = if (isActiveLine) "▶ " else "  ",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = RpgGold,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = lineText,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isActiveLine) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isActiveLine) Color.White else RpgTextPrimary,
                                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // PANEL 3: ACTIVE LINE EXPLANATION + LIVE MEMORY WATCH + CONTROLS
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(activeCodeStep.title, fontWeight = FontWeight.Bold, color = RpgGold, fontSize = 14.sp)
                                            IconButton(
                                                onClick = { narrator.speak("${activeCodeStep.title}. ${activeCodeStep.explanation}") },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Bacakan", tint = RpgCyan, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(activeCodeStep.explanation, style = MaterialTheme.typography.bodySmall, color = RpgTextPrimary)

                                        if (activeCodeStep.memoryWatch.isNotEmpty()) {
                                            Text("LIVE MEMORY WATCH:", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = RpgCyan)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                activeCodeStep.memoryWatch.forEach { (k, v) ->
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = RpgBackground,
                                                        border = BorderStroke(1.dp, RpgSurfaceVariant)
                                                    ) {
                                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                            Text(k, fontSize = 10.sp, color = RpgTextSecondary)
                                                            Text(v, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RpgGold)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    codeAutoRunning = false
                                                    codeStepIdx = (codeStepIdx - 1 + codeSteps.size) % codeSteps.size
                                                    val s = codeSteps[codeStepIdx]
                                                    narrator.speak("${s.title}. ${s.explanation}")
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("◀ Prev", fontSize = 12.sp) }

                                            Button(
                                                onClick = {
                                                    if (codeAutoRunning) {
                                                        codeAutoRunning = false
                                                        narrator.stop()
                                                    } else {
                                                        codeAutoRunning = true
                                                        runCodeAutoStep(codeStepIdx)
                                                    }
                                                },
                                                modifier = Modifier.weight(1.3f),
                                                colors = ButtonDefaults.buttonColors(containerColor = RpgPurple)
                                            ) {
                                                Icon(
                                                    if (codeAutoRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (codeAutoRunning) "Pause" else "Auto-Run", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    codeAutoRunning = false
                                                    codeStepIdx = (codeStepIdx + 1) % codeSteps.size
                                                    val s = codeSteps[codeStepIdx]
                                                    narrator.speak("${s.title}. ${s.explanation}")
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Next ▶", fontSize = 12.sp) }
                                        }
                                    }
                                }
                            }

                            item {
                                Button(
                                    onClick = {
                                        codeAutoRunning = false
                                        narrator.stop()
                                        selectedTab = tabTitles.lastIndex
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RpgEmerald)
                                ) {
                                    Icon(Icons.Default.SportsEsports, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Lanjut ke Mini-Game Modul ▶", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    "Mini-Game" -> {
                        item {
                            MiniGameStage(
                                miniGame = module.miniGame,
                                onSpeak = { narrator.speak(it) },
                                onWin = {
                                    narrator.stop()
                                    onCompleteModule()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
