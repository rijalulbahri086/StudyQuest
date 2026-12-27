package com.studyquest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studyquest.app.model.Flashcard
import com.studyquest.app.model.QuizQuestion
import com.studyquest.app.ui.screens.BossBattleScreen
import com.studyquest.app.ui.screens.DungeonDetailScreen
import com.studyquest.app.ui.screens.DungeonsScreen
import com.studyquest.app.ui.screens.FlashcardQuestScreen
import com.studyquest.app.ui.screens.FocusDungeonScreen
import com.studyquest.app.ui.screens.HeroProfileScreen
import com.studyquest.app.ui.screens.HomeScreen
import com.studyquest.app.ui.screens.LearningModuleScreen
import com.studyquest.app.ui.screens.TopicSelectionScreen
import com.studyquest.app.ui.theme.RpgBackground
import com.studyquest.app.ui.theme.RpgGold
import com.studyquest.app.ui.theme.RpgPurple
import com.studyquest.app.ui.theme.RpgSurface
import com.studyquest.app.ui.theme.RpgTextPrimary
import com.studyquest.app.ui.theme.RpgTextSecondary
import com.studyquest.app.ui.theme.StudyQuestTheme
import com.studyquest.app.viewmodel.StudyQuestViewModel
import kotlinx.coroutines.delay

private sealed class ActiveOverlay {
    data class DungeonDetail(val dungeonId: String) : ActiveOverlay()
    data class ModulePlay(val dungeonId: String, val floorId: String, val moduleId: String) : ActiveOverlay()
    data class BossPlay(
        val dungeonId: String,
        val floorId: String?,
        val bossName: String,
        val questions: List<QuizQuestion>
    ) : ActiveOverlay()
    data class FlashcardPlay(val title: String, val cards: List<Flashcard>, val returnDungeonId: String) : ActiveOverlay()
    data object FocusPlay : ActiveOverlay()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            StudyQuestTheme {
                StudyQuestApp()
            }
        }
    }
}

@Composable
fun StudyQuestApp(viewModel: StudyQuestViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()
    val pendingImport by viewModel.pendingImport.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()
    val busyLabel by viewModel.busyLabel.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val rewardBanner by viewModel.rewardBanner.collectAsState()
    val updateInfo by viewModel.updateInfo.collectAsState()
    val availableModels by viewModel.availableModels.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay?>(null) }
    var uploadTargetDungeonId by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.scanDocumentForTopicSelection(uri, uploadTargetDungeonId)
        }
    }

    val launchDocumentPicker: (String?) -> Unit = { targetId ->
        uploadTargetDungeonId = targetId
        documentPickerLauncher.launch(
            arrayOf(
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                "application/vnd.ms-powerpoint",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "application/msword",
                "text/plain"
            )
        )
    }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    LaunchedEffect(rewardBanner) {
        if (rewardBanner != null) {
            delay(3600L)
            viewModel.clearRewardBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RpgBackground)
    ) {
        val pending = pendingImport
        val overlay = activeOverlay

        when {
            pending != null -> {
                TopicSelectionScreen(
                    pending = pending,
                    dungeons = state.dungeons,
                    aiEnabled = state.aiSettings.apiKey.isNotBlank(),
                    aiModelId = state.aiSettings.modelId,
                    onCancel = { viewModel.cancelPendingImport() },
                    onConfirm = { sections, targetId, newCourse, floorTitle ->
                        viewModel.confirmTopicImport(sections, targetId, newCourse, floorTitle)
                    }
                )
            }

            overlay is ActiveOverlay.ModulePlay -> {
                val dungeon = state.dungeons.firstOrNull { it.id == overlay.dungeonId }
                val floor = dungeon?.floors?.firstOrNull { it.id == overlay.floorId }
                val module = floor?.modules?.firstOrNull { it.id == overlay.moduleId }
                if (module != null) {
                    LearningModuleScreen(
                        module = module,
                        narrator = viewModel.narrator,
                        narratorEnabled = state.aiSettings.narratorEnabled,
                        narratorRate = state.aiSettings.narratorRate,
                        onToggleNarrator = { viewModel.toggleNarratorQuick() },
                        onSelectNarratorRate = { viewModel.setNarratorRateQuick(it) },
                        onAskMentor = { q, cb ->
                            viewModel.askAiMentor(module.title, "${module.explanation}\n${module.analogy}", q, cb)
                        },
                        onCompleteModule = {
                            viewModel.completeModule(overlay.dungeonId, overlay.floorId, overlay.moduleId)
                            activeOverlay = ActiveOverlay.DungeonDetail(overlay.dungeonId)
                        },
                        onBack = { activeOverlay = ActiveOverlay.DungeonDetail(overlay.dungeonId) }
                    )
                } else {
                    activeOverlay = null
                }
            }

            overlay is ActiveOverlay.BossPlay -> {
                BossBattleScreen(
                    bossName = overlay.bossName,
                    questions = overlay.questions,
                    hintPotions = state.hero.hintPotions,
                    narrator = viewModel.narrator,
                    onUseHintPotion = { viewModel.useHintPotion() },
                    onBack = { activeOverlay = ActiveOverlay.DungeonDetail(overlay.dungeonId) },
                    onVictory = { bonusXp ->
                        viewModel.completeBossBattle(overlay.dungeonId, overlay.floorId, bonusXp)
                        activeOverlay = ActiveOverlay.DungeonDetail(overlay.dungeonId)
                    }
                )
            }

            overlay is ActiveOverlay.FlashcardPlay -> {
                FlashcardQuestScreen(
                    title = overlay.title,
                    cards = overlay.cards,
                    narrator = viewModel.narrator,
                    onBack = { activeOverlay = ActiveOverlay.DungeonDetail(overlay.returnDungeonId) }
                )
            }

            overlay is ActiveOverlay.FocusPlay -> {
                FocusDungeonScreen(
                    onBack = { activeOverlay = null },
                    onComplete = { mins ->
                        viewModel.completeFocusSession(mins)
                        activeOverlay = null
                    }
                )
            }

            overlay is ActiveOverlay.DungeonDetail -> {
                val dungeon = state.dungeons.firstOrNull { it.id == overlay.dungeonId }
                if (dungeon != null) {
                    DungeonDetailScreen(
                        dungeon = dungeon,
                        onBack = { activeOverlay = null },
                        onUploadToDungeon = { launchDocumentPicker(dungeon.id) },
                        onOpenModule = { floor, module ->
                            activeOverlay = ActiveOverlay.ModulePlay(dungeon.id, floor.id, module.id)
                        },
                        onStartMiniBoss = { floor ->
                            activeOverlay = ActiveOverlay.BossPlay(
                                dungeonId = dungeon.id,
                                floorId = floor.id,
                                bossName = "Guardian of ${floor.title.take(26)}",
                                questions = floor.miniBossQuestions
                            )
                        },
                        onStartFlashcards = { floor ->
                            activeOverlay = ActiveOverlay.FlashcardPlay(floor.title, floor.flashcards, dungeon.id)
                        },
                        onStartFinalBoss = {
                            activeOverlay = ActiveOverlay.BossPlay(
                                dungeonId = dungeon.id,
                                floorId = null,
                                bossName = "Archon of ${dungeon.courseName}",
                                questions = dungeon.combinedFinalBossQuestions()
                            )
                        }
                    )
                } else {
                    activeOverlay = null
                }
            }

            else -> {
                Scaffold(
                    containerColor = RpgBackground,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(containerColor = RpgSurface) {
                            val tabs = listOf(
                                Triple("Home", Icons.Default.Home, 0),
                                Triple("Dungeons", Icons.Default.Castle, 1),
                                Triple("Hero & AI", Icons.Default.Person, 2)
                            )
                            tabs.forEach { (label, icon, idx) ->
                                NavigationBarItem(
                                    selected = selectedTab == idx,
                                    onClick = { selectedTab = idx },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = RpgGold,
                                        selectedTextColor = RpgGold,
                                        indicatorColor = RpgPurple.copy(alpha = 0.25f),
                                        unselectedIconColor = RpgTextSecondary,
                                        unselectedTextColor = RpgTextSecondary
                                    )
                                )
                            }
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        when (selectedTab) {
                            0 -> HomeScreen(
                                state = state,
                                onUploadClick = { launchDocumentPicker(null) },
                                onLoadDemo = { viewModel.loadDemoDungeon(it) },
                                onOpenDungeon = { activeOverlay = ActiveOverlay.DungeonDetail(it.id) },
                                onOpenFocus = { activeOverlay = ActiveOverlay.FocusPlay }
                            )
                            1 -> DungeonsScreen(
                                state = state,
                                onCreateDungeon = { name, desc -> viewModel.createEmptyDungeon(name, desc) },
                                onUploadClick = { launchDocumentPicker(null) },
                                onLoadDemo = { viewModel.loadDemoDungeon(it) },
                                onOpenDungeon = { activeOverlay = ActiveOverlay.DungeonDetail(it.id) },
                                onDeleteDungeon = { viewModel.deleteDungeon(it) }
                            )
                            2 -> HeroProfileScreen(
                                state = state,
                                availableModels = availableModels,
                                updateInfo = updateInfo,
                                onUpdateProfile = { n, m -> viewModel.updateHeroProfile(n, m) },
                                onBuyHintPotion = { viewModel.buyHintPotion() },
                                onSaveAiSettings = { key, model, style, nar, rate, repo ->
                                    viewModel.saveAiSettings(key, model, style, nar, rate, repo)
                                },
                                onFetchModels = { key -> viewModel.fetchAvailableModels(key) },
                                onTestAi = { key, model -> viewModel.testAiConnection(key, model) },
                                onCheckUpdate = { repo -> viewModel.checkAppUpdates(repo) }
                            )
                        }
                    }
                }
            }
        }

        // Reward Banner Overlay
        val banner = rewardBanner
        if (banner != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = RpgPurple)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = RpgGold)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(banner.title, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text(banner.subtitle, color = RpgGold, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Busy Loading Overlay
        if (isBusy) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = RpgSurface)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = RpgGold)
                        Text(
                            text = busyLabel,
                            color = RpgTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 14.dp)
                        )
                    }
                }
            }
        }
    }
}
