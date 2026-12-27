package com.studyquest.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studyquest.app.ai.GeminiAiService
import com.studyquest.app.audio.StudyNarrator
import com.studyquest.app.data.StudyQuestRepository
import com.studyquest.app.engine.DemoMaterials
import com.studyquest.app.engine.QuestGenerator
import com.studyquest.app.model.AiSettings
import com.studyquest.app.model.CourseDungeon
import com.studyquest.app.model.DocumentSection
import com.studyquest.app.model.PendingDocumentImport
import com.studyquest.app.model.StudyQuestState
import com.studyquest.app.model.TutorStyle
import com.studyquest.app.parser.DocumentParser
import com.studyquest.app.updater.AppUpdateChecker
import com.studyquest.app.updater.AppUpdateInfo
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RewardBanner(
    val title: String,
    val subtitle: String
)

class StudyQuestViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudyQuestRepository(application.applicationContext)
    val narrator = StudyNarrator(application.applicationContext)

    private val _state = MutableStateFlow(repository.loadState())
    val state: StateFlow<StudyQuestState> = _state.asStateFlow()

    private val _pendingImport = MutableStateFlow<PendingDocumentImport?>(null)
    val pendingImport: StateFlow<PendingDocumentImport?> = _pendingImport.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _busyLabel = MutableStateFlow("Memproses...")
    val busyLabel: StateFlow<String> = _busyLabel.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _rewardBanner = MutableStateFlow<RewardBanner?>(null)
    val rewardBanner: StateFlow<RewardBanner?> = _rewardBanner.asStateFlow()

    private val _updateInfo = MutableStateFlow<AppUpdateInfo?>(null)
    val updateInfo: StateFlow<AppUpdateInfo?> = _updateInfo.asStateFlow()

    private val _availableModels = MutableStateFlow(
        listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
    )
    val availableModels: StateFlow<List<String>> = _availableModels.asStateFlow()

    init {
        val ai = _state.value.aiSettings
        narrator.enabled = ai.narratorEnabled
        narrator.speechRate = ai.narratorRate
    }

    override fun onCleared() {
        super.onCleared()
        narrator.shutdown()
    }

    fun clearStatusMessage() { _statusMessage.value = null }
    fun clearRewardBanner() { _rewardBanner.value = null }
    fun cancelPendingImport() { _pendingImport.value = null }

    // ==================== STEP 1 OF UPLOAD: PARSE & SHOW TOPIC CHECKLIST ====================

    fun scanDocumentForTopicSelection(uri: Uri, targetDungeonId: String? = null) {
        viewModelScope.launch {
            _busyLabel.value = "Memindai isi dokumen (PDF / PPT / DOC)..."
            _isBusy.value = true
            val context = getApplication<Application>().applicationContext
            val result = withContext(Dispatchers.IO) {
                val fileName = DocumentParser.resolveFileName(context, uri)
                DocumentParser.parseUri(context, uri).map { parsed ->
                    PendingDocumentImport(parsed, fileName, targetDungeonId)
                }
            }
            _isBusy.value = false

            result.onSuccess { pending ->
                _pendingImport.value = pending
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Gagal membaca file materi."
            }
        }
    }

    // ==================== STEP 2 OF UPLOAD: GENERATE FLOOR FROM SELECTED TOPICS ====================

    fun confirmTopicImport(
        selectedSections: List<DocumentSection>,
        targetDungeonId: String?,
        newCourseName: String,
        floorTitle: String
    ) {
        val pending = _pendingImport.value ?: return
        if (selectedSections.isEmpty()) {
            _statusMessage.value = "Centang minimal 1 topik materi dulu ya!"
            return
        }
        _pendingImport.value = null

        viewModelScope.launch {
            val current = _state.value
            val existingDungeon = current.dungeons.firstOrNull { it.id == targetDungeonId }
            val resolvedCourse = existingDungeon?.courseName ?: newCourseName.trim().ifBlank { pending.document.title }
            val floorNumber = (existingDungeon?.floors?.size ?: 0) + 1
            val prevSummary = existingDungeon?.floors?.lastOrNull()?.summary.orEmpty()
            val resolvedFloorTitle = floorTitle.trim().ifBlank { "Pertemuan $floorNumber: ${pending.document.title}" }

            val aiSettings = current.aiSettings
            val useAi = aiSettings.apiKey.isNotBlank()

            _busyLabel.value = if (useAi) {
                "AI (${aiSettings.modelId}) sedang menyusun visual animasi, bedah kode & mini-game..."
            } else {
                "Meracik Floor & Mini-Game dari ${selectedSections.size} topik terpilih..."
            }
            _isBusy.value = true

            val floor = withContext(Dispatchers.IO) {
                if (useAi) {
                    GeminiAiService.generateFloorWithAi(
                        settings = aiSettings,
                        courseName = resolvedCourse,
                        floorNumber = floorNumber,
                        fileTitle = resolvedFloorTitle,
                        fileName = pending.fileName,
                        materialType = pending.document.type,
                        selectedSections = selectedSections,
                        previousFloorSummary = prevSummary
                    ).getOrElse { err ->
                        _statusMessage.value = "AI fallback ke offline: ${err.message}"
                        QuestGenerator.generateOfflineFloor(
                            courseName = resolvedCourse,
                            floorNumber = floorNumber,
                            fileTitle = resolvedFloorTitle,
                            fileName = pending.fileName,
                            materialType = pending.document.type,
                            selectedSections = selectedSections,
                            previousFloorSummary = prevSummary
                        )
                    }
                } else {
                    QuestGenerator.generateOfflineFloor(
                        courseName = resolvedCourse,
                        floorNumber = floorNumber,
                        fileTitle = resolvedFloorTitle,
                        fileName = pending.fileName,
                        materialType = pending.document.type,
                        selectedSections = selectedSections,
                        previousFloorSummary = prevSummary
                    )
                }
            }
            _isBusy.value = false

            updateAndPersist { st ->
                val updatedDungeons = if (existingDungeon != null) {
                    st.dungeons.map { d ->
                        if (d.id == existingDungeon.id) d.copy(floors = d.floors + floor) else d
                    }
                } else {
                    listOf(
                        CourseDungeon(
                            courseName = resolvedCourse,
                            description = "Dungeon Mata Kuliah $resolvedCourse",
                            floors = listOf(floor)
                        )
                    ) + st.dungeons
                }
                val activeDungeonId = existingDungeon?.id ?: updatedDungeons.first().id
                evaluateBadges(
                    st.copy(
                        dungeons = updatedDungeons,
                        lastOpenedDungeonId = activeDungeonId,
                        lastOpenedFloorId = floor.id
                    )
                )
            }

            _rewardBanner.value = RewardBanner(
                title = "Floor $floorNumber Terbuka!",
                subtitle = "${floor.modules.size} Modul Belajar + Visual & Mini-Game siap dimainkan!"
            )
        }
    }

    // ==================== DUNGEON MANAGEMENT & DEMOS ====================

    fun createEmptyDungeon(courseName: String, description: String) {
        val clean = courseName.trim()
        if (clean.isBlank()) return
        val newDungeon = CourseDungeon(
            courseName = clean,
            description = description.trim().ifBlank { "Dungeon Mata Kuliah $clean" }
        )
        updateAndPersist { st ->
            evaluateBadges(
                st.copy(
                    dungeons = listOf(newDungeon) + st.dungeons,
                    lastOpenedDungeonId = newDungeon.id
                )
            )
        }
        _statusMessage.value = "Dungeon \"$clean\" berhasil dibuat! Sekarang kamu bisa upload PDF/PPT/DOC ke dalamnya."
    }

    fun deleteDungeon(dungeonId: String) {
        updateAndPersist { st ->
            st.copy(dungeons = st.dungeons.filterNot { it.id == dungeonId })
        }
        _statusMessage.value = "Dungeon mata kuliah telah dihapus."
    }

    fun loadDemoDungeon(index: Int) {
        val demo = if (index == 0) DemoMaterials.demoAlgoritmaDungeon() else DemoMaterials.demoJaringanDungeon()
        if (_state.value.dungeons.any { it.courseName.equals(demo.courseName, ignoreCase = true) }) {
            _statusMessage.value = "Dungeon demo \"${demo.courseName}\" sudah ada!"
            return
        }
        updateAndPersist { st ->
            evaluateBadges(
                st.copy(
                    dungeons = listOf(demo) + st.dungeons,
                    lastOpenedDungeonId = demo.id,
                    lastOpenedFloorId = demo.floors.firstOrNull()?.id
                )
            )
        }
        _rewardBanner.value = RewardBanner(
            title = "Dungeon Demo Siap!",
            subtitle = "${demo.courseName} (${demo.floors.size} Floor + Live Visual & Narator)"
        )
    }

    // ==================== MODULE, BOSS & FOCUS COMPLETION ====================

    fun completeModule(dungeonId: String, floorId: String, moduleId: String) {
        val current = _state.value
        val dungeon = current.dungeons.firstOrNull { it.id == dungeonId } ?: return
        val floor = dungeon.floors.firstOrNull { it.id == floorId } ?: return
        val module = floor.modules.firstOrNull { it.id == moduleId } ?: return

        val oldLevel = current.hero.level
        val xp = if (module.isCompleted) 15 else module.xpReward
        val gold = if (module.isCompleted) 5 else module.goldReward

        updateAndPersist { st ->
            val updatedDungeons = st.dungeons.map { d ->
                if (d.id != dungeonId) d else d.copy(
                    floors = d.floors.map { f ->
                        if (f.id != floorId) f else f.copy(
                            modules = f.modules.map { m ->
                                if (m.id == moduleId) m.copy(isCompleted = true) else m
                            }
                        )
                    }
                )
            }
            val updatedHero = addRewardsAndStreak(st.hero, xp, gold)
            evaluateBadges(
                st.copy(
                    hero = updatedHero,
                    dungeons = updatedDungeons,
                    lastOpenedDungeonId = dungeonId,
                    lastOpenedFloorId = floorId
                )
            )
        }

        val newLevel = _state.value.hero.level
        val levelUp = if (newLevel > oldLevel) " • LEVEL UP Lv.$newLevel!" else ""
        _rewardBanner.value = RewardBanner(
            title = "Modul & Mini-Game Selesai!",
            subtitle = "+$xp XP  •  +$gold Gold$levelUp"
        )
    }

    fun completeBossBattle(dungeonId: String, floorId: String?, bonusXp: Int) {
        val oldLevel = _state.value.hero.level
        val xp = (if (floorId == null) 160 else 100) + bonusXp
        val gold = if (floorId == null) 80 else 45

        updateAndPersist { st ->
            val updatedDungeons = st.dungeons.map { d ->
                if (d.id != dungeonId) d else {
                    if (floorId == null) {
                        d.copy(finalBossDefeated = true)
                    } else {
                        d.copy(
                            floors = d.floors.map { f ->
                                if (f.id == floorId) f.copy(miniBossDefeated = true) else f
                            }
                        )
                    }
                }
            }
            val updatedHero = addRewardsAndStreak(st.hero, xp, gold)
                .copy(bossesDefeated = st.hero.bossesDefeated + 1)
            evaluateBadges(st.copy(hero = updatedHero, dungeons = updatedDungeons))
        }

        val newLevel = _state.value.hero.level
        val levelUp = if (newLevel > oldLevel) " • LEVEL UP Lv.$newLevel!" else ""
        _rewardBanner.value = RewardBanner(
            title = if (floorId == null) "FINAL BOSS DUNGEON TAKLUK!" else "FLOOR MINI-BOSS KALAH!",
            subtitle = "+$xp XP  •  +$gold Gold$levelUp"
        )
    }

    fun completeFocusSession(minutes: Int) {
        val xp = 40 + (minutes * 2)
        val gold = 25
        updateAndPersist { st ->
            val updatedHero = addRewardsAndStreak(st.hero, xp, gold)
                .copy(focusMinutesTotal = st.hero.focusMinutesTotal + minutes)
            evaluateBadges(st.copy(hero = updatedHero))
        }
        _rewardBanner.value = RewardBanner(
            title = "Focus Dungeon Selesai!",
            subtitle = "+$xp XP  •  +$gold Gold ($minutes menit fokus)"
        )
    }

    // ==================== AI MENTOR, SETTINGS & UPDATER ====================

    fun askAiMentor(moduleTitle: String, contextText: String, question: String, onAnswer: (String) -> Unit) {
        viewModelScope.launch {
            val settings = _state.value.aiSettings
            val answer = withContext(Dispatchers.IO) {
                GeminiAiService.askMentor(settings, moduleTitle, contextText, question)
                    .getOrElse { err ->
                        "AI Mentor belum aktif (${err.message}). Tips offline: fokus pada poin utama \"$moduleTitle\" dan coba ulangi langkah animasinya pelan-pelan."
                    }
            }
            onAnswer(answer)
            narrator.speak(answer)
        }
    }

    fun saveAiSettings(
        apiKey: String,
        modelId: String,
        tutorStyle: TutorStyle,
        narratorEnabled: Boolean,
        narratorRate: Float,
        githubRepo: String
    ) {
        val cleanSettings = AiSettings(
            apiKey = apiKey.trim(),
            modelId = modelId.trim().ifBlank { "gemini-2.5-flash" },
            tutorStyle = tutorStyle,
            narratorEnabled = narratorEnabled,
            narratorRate = narratorRate,
            githubUpdateRepo = githubRepo.trim()
        )
        narrator.enabled = cleanSettings.narratorEnabled
        narrator.speechRate = cleanSettings.narratorRate
        if (!cleanSettings.narratorEnabled) narrator.stop()

        updateAndPersist { st -> st.copy(aiSettings = cleanSettings) }
        _statusMessage.value = "Pengaturan AI & Narator disimpan!"
    }

    fun toggleNarratorQuick() {
        val next = !_state.value.aiSettings.narratorEnabled
        narrator.enabled = next
        if (!next) narrator.stop()
        updateAndPersist { st ->
            st.copy(aiSettings = st.aiSettings.copy(narratorEnabled = next))
        }
    }

    fun setNarratorRateQuick(rate: Float) {
        narrator.speechRate = rate
        updateAndPersist { st ->
            st.copy(aiSettings = st.aiSettings.copy(narratorRate = rate))
        }
    }

    fun testAiConnection(apiKey: String, modelId: String) {
        viewModelScope.launch {
            _busyLabel.value = "Menguji koneksi ke Gemini ($modelId)..."
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                GeminiAiService.testConnection(apiKey, modelId)
            }
            _isBusy.value = false
            res.onSuccess { msg ->
                _rewardBanner.value = RewardBanner("AI Terhubung!", msg.take(90))
            }.onFailure { err ->
                _statusMessage.value = "Koneksi gagal: ${err.message}"
            }
        }
    }

    fun fetchAvailableModels(apiKey: String) {
        viewModelScope.launch {
            _busyLabel.value = "Mengambil daftar model aktif dari Gemini API..."
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                GeminiAiService.listAvailableModels(apiKey)
            }
            _isBusy.value = false
            res.onSuccess { models ->
                _availableModels.value = models
                _statusMessage.value = "Ditemukan ${models.size} model Gemini aktif! Silakan pilih dari daftar chip."
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Gagal memuat daftar model."
            }
        }
    }

    fun checkAppUpdates(repo: String) {
        viewModelScope.launch {
            _busyLabel.value = "Mengecek update terbaru di GitHub..."
            _isBusy.value = true
            val res = withContext(Dispatchers.IO) {
                AppUpdateChecker.checkLatestRelease(repo)
            }
            _isBusy.value = false
            res.onSuccess { info ->
                _updateInfo.value = info
                _statusMessage.value = if (info.isUpdateAvailable) {
                    "Versi baru v${info.latestVersion} tersedia!"
                } else {
                    "StudyQuest kamu sudah versi terbaru (v${AppUpdateChecker.CURRENT_APP_VERSION})."
                }
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Gagal mengecek update."
            }
        }
    }

    // ==================== HERO PROFILE & POTIONS ====================

    fun useHintPotion(): Boolean {
        if (_state.value.hero.hintPotions <= 0) return false
        updateAndPersist { st ->
            st.copy(hero = st.hero.copy(hintPotions = st.hero.hintPotions - 1))
        }
        return true
    }

    fun buyHintPotion() {
        if (_state.value.hero.gold < 40) {
            _statusMessage.value = "Gold belum cukup! Butuh 40 Gold."
            return
        }
        updateAndPersist { st ->
            st.copy(
                hero = st.hero.copy(
                    gold = st.hero.gold - 40,
                    hintPotions = st.hero.hintPotions + 1
                )
            )
        }
        _rewardBanner.value = RewardBanner("Hint Potion Dibeli!", "Sekarang punya ${_state.value.hero.hintPotions} potion.")
    }

    fun updateHeroProfile(name: String, major: String) {
        updateAndPersist { st ->
            st.copy(
                hero = st.hero.copy(
                    name = name.trim().ifBlank { "Petualang TI" },
                    major = major.trim().ifBlank { "Teknik Informatika" }
                )
            )
        }
        _statusMessage.value = "Profil Hero diperbarui!"
    }

    private fun addRewardsAndStreak(
        hero: com.studyquest.app.model.HeroProfile,
        xp: Int,
        gold: Int
    ): com.studyquest.app.model.HeroProfile {
        val today = LocalDate.now().toEpochDay()
        val newStreak = when {
            hero.lastStudyEpochDay == 0L -> 1
            hero.lastStudyEpochDay == today -> hero.streakDays.coerceAtLeast(1)
            hero.lastStudyEpochDay == today - 1L -> hero.streakDays + 1
            else -> 1
        }
        return hero.copy(
            totalXp = hero.totalXp + xp,
            gold = hero.gold + gold,
            streakDays = newStreak,
            lastStudyEpochDay = today
        )
    }

    private fun evaluateBadges(state: StudyQuestState): StudyQuestState {
        val now = System.currentTimeMillis()
        val allModules = state.dungeons.flatMap { d -> d.floors.flatMap { it.modules } }
        val updated = state.badges.map { badge ->
            if (badge.isUnlocked) return@map badge
            val unlock = when (badge.id) {
                "first_dungeon" -> state.dungeons.isNotEmpty()
                "first_module" -> allModules.any { it.isCompleted }
                "code_master" -> allModules.any { it.isCompleted && it.codeWalkthrough != null }
                "boss_slayer" -> state.hero.bossesDefeated >= 1
                "focus_monk" -> state.hero.focusMinutesTotal >= 1
                "scholar_lv3" -> state.hero.level >= 3
                "streak_3" -> state.hero.streakDays >= 3
                else -> false
            }
            if (unlock) badge.copy(isUnlocked = true, unlockedAtMillis = now) else badge
        }
        return state.copy(badges = updated)
    }

    private fun updateAndPersist(transform: (StudyQuestState) -> StudyQuestState) {
        val next = transform(_state.value)
        _state.value = next
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveState(next)
        }
    }
}
