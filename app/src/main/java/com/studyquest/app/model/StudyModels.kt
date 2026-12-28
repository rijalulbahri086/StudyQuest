package com.studyquest.app.model

import java.util.UUID

const val CURRENT_SCHEMA_VERSION = 2

enum class MaterialType(val label: String, val extension: String) {
    PDF("PDF", "pdf"),
    PPTX("PPTX", "pptx"),
    PPT("PPT", "ppt"),
    DOCX("DOCX", "docx"),
    DOC("DOC", "doc"),
    TXT("TXT", "txt");

    companion object {
        fun fromFileName(fileName: String): MaterialType {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == ext } ?: TXT
        }
    }
}

data class DocumentSection(
    val title: String,
    val content: String,
    val pageOrSlideNumber: Int
)

data class ParsedDocument(
    val title: String,
    val type: MaterialType,
    val sections: List<DocumentSection>,
    val totalUnits: Int
)

data class PendingDocumentImport(
    val document: ParsedDocument,
    val fileName: String,
    val targetDungeonId: String? = null
)

// ==================== VISUAL ANIMATION MODELS ====================

enum class VisualType {
    SCENE_2D,
    TREE,
    ARRAY_STACK,
    FLOW_PIPELINE
}

data class VisualNode(
    val id: String,
    val label: String,
    val subLabel: String = "",
    val parentId: String? = null,
    val side: String = "" // "L" or "R" for binary tree
)

data class VisualStep(
    val title: String,
    val caption: String,
    val activeNodeId: String = "",
    val visitedNodeIds: List<String> = emptyList(),
    val pointerLabel: String = "",
    val outputSoFar: List<String> = emptyList()
)

data class VisualAnimationData(
    val type: VisualType = VisualType.SCENE_2D,
    val title: String = "Visualisasi Konsep",
    val sceneKind: String = "", // CLIENT_SERVER, SORTING_BARS, CPU_CYCLE, STACK_QUEUE
    val nodes: List<VisualNode> = emptyList(),
    val steps: List<VisualStep> = emptyList()
)

// ==================== PYTHON TUTOR LINE-BY-LINE CODE WALKTHROUGH ====================

data class TutorFrame(
    val name: String, // e.g. "Global frame", "inorder(20)"
    val variables: Map<String, String> = emptyMap(), // value "ref:id" draws a 2D pointer arrow to heap object
    val isActive: Boolean = false
)

data class TutorHeapObject(
    val id: String, // e.g. "n20", "arr1"
    val type: String = "object", // "list", "node", "object", "dict"
    val label: String, // e.g. "Node(20)", "list"
    val fields: Map<String, String> = emptyMap() // e.g. "val" to "20", "left" to "ref:n10"
)

data class CodeStep(
    val lineIndex: Int,
    val prevLineIndex: Int = -1, // Green arrow: line that just executed
    val title: String,
    val explanation: String,
    val memoryWatch: Map<String, String> = emptyMap(),
    val frames: List<TutorFrame> = emptyList(),
    val heapObjects: List<TutorHeapObject> = emptyList(),
    val activeVisualNodeId: String = "",
    val visitedVisualNodeIds: List<String> = emptyList(),
    val outputSoFar: List<String> = emptyList()
)

data class CodeWalkthroughData(
    val language: String = "Kotlin",
    val title: String = "Bedah Kode Baris-per-Baris",
    val codeLines: List<String> = emptyList(),
    val steps: List<CodeStep> = emptyList(),
    val visualData: VisualAnimationData? = null
)

// ==================== 4 INTERACTIVE MINI-GAMES ====================

enum class MiniGameType(val displayName: String) {
    CONCEPT_MATCH("Concept Match"),
    SEQUENCE_BUILDER("Sequence Builder"),
    MYTH_VS_FACT("Myth vs Fact"),
    RUNE_FILL_IN("Rune Fill-in")
}

data class MatchPair(
    val id: String = UUID.randomUUID().toString(),
    val term: String,
    val definition: String
)

data class MythStatement(
    val statement: String,
    val isFact: Boolean,
    val explanation: String
)

data class RuneBlank(
    val sentenceWithBlank: String,
    val correctRune: String,
    val runeOptions: List<String>,
    val explanation: String
)

data class MiniGameData(
    val type: MiniGameType = MiniGameType.CONCEPT_MATCH,
    val instruction: String = "Selesaikan tantangan ini untuk mendapatkan XP!",
    val matchPairs: List<MatchPair> = emptyList(),
    val sequenceSteps: List<String> = emptyList(), // Stored in CORRECT order; UI shuffles
    val mythStatements: List<MythStatement> = emptyList(),
    val runeBlanks: List<RuneBlank> = emptyList()
)

// ==================== DUNGEON -> FLOOR -> MODULE HIERARCHY ====================

data class QuizQuestion(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class Flashcard(
    val front: String,
    val back: String,
    val id: String = UUID.randomUUID().toString()
)

data class LearningModule(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val loreConnection: String = "",
    val explanation: String,
    val analogy: String,
    val keyTakeaways: List<String> = emptyList(),
    val codeSnippet: String = "", // Simple 1-3 line code example shown inline (NOT Bedah Kode Live)
    val visualAnimation: VisualAnimationData? = null,
    val codeWalkthrough: CodeWalkthroughData? = null,
    val miniGame: MiniGameData = MiniGameData(),
    val xpReward: Int = 45,
    val goldReward: Int = 15,
    val isCompleted: Boolean = false
)

data class DungeonFloor(
    val id: String = UUID.randomUUID().toString(),
    val floorNumber: Int,
    val title: String,
    val fileName: String,
    val materialType: MaterialType,
    val summary: String,
    val loreConnection: String = "",
    val selectedTopicsCount: Int = 1,
    val generatedByAi: Boolean = false,
    val modules: List<LearningModule> = emptyList(),
    val miniBossQuestions: List<QuizQuestion> = emptyList(),
    val flashcards: List<Flashcard> = emptyList(),
    val miniBossDefeated: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val completedModulesCount: Int
        get() = modules.count { it.isCompleted }

    val isFloorCleared: Boolean
        get() = modules.isNotEmpty() && modules.all { it.isCompleted }
}

data class CourseDungeon(
    val id: String = UUID.randomUUID().toString(),
    val courseName: String,
    val description: String = "Dungeon Mata Kuliah",
    val iconKey: String = "code",
    val floors: List<DungeonFloor> = emptyList(),
    val finalBossDefeated: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val totalModules: Int
        get() = floors.sumOf { it.modules.size }

    val completedModules: Int
        get() = floors.sumOf { it.completedModulesCount }

    val progress: Float
        get() = if (totalModules == 0) 0f else completedModules.toFloat() / totalModules.toFloat()

    val canChallengeFinalBoss: Boolean
        get() = floors.size >= 1 && floors.flatMap { it.miniBossQuestions }.isNotEmpty()

    fun combinedFinalBossQuestions(): List<QuizQuestion> {
        return floors.flatMap { it.miniBossQuestions }.take(8)
    }
}

// ==================== AI SETTINGS, HERO & STATE ====================

enum class TutorStyle(val label: String, val promptHint: String) {
    CASUAL_ANALOGY("Santai & Analogi", "Gunakan bahasa santai layaknya kakak tingkat yang ramah, penuh analogi sehari-hari."),
    ACADEMIC_CONCISE("Akademis Ringkas", "Gunakan bahasa akademis yang jelas, padat, terstruktur, dan tepat istilahnya."),
    RPG_FANTASY("Fantasi RPG", "Gunakan nuansa petualangan RPG yang seru namun tetap akurat secara teknis.")
}

data class AiSettings(
    val apiKey: String = "",
    val modelId: String = "gemini-2.5-flash",
    val tutorStyle: TutorStyle = TutorStyle.CASUAL_ANALOGY,
    val narratorEnabled: Boolean = false,
    val narratorRate: Float = 0.95f,
    val githubUpdateRepo: String = "rijalulbahri086/StudyQuest"
)

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val iconKey: String,
    val isUnlocked: Boolean = false,
    val unlockedAtMillis: Long? = null
)

data class HeroProfile(
    val name: String = "Petualang TI",
    val major: String = "Teknik Informatika",
    val totalXp: Int = 0,
    val gold: Int = 60,
    val streakDays: Int = 1,
    val lastStudyEpochDay: Long = 0L,
    val bossesDefeated: Int = 0,
    val focusMinutesTotal: Int = 0,
    val hintPotions: Int = 2
) {
    val level: Int
        get() {
            var lvl = 1
            var remaining = totalXp
            while (remaining >= xpForLevel(lvl)) {
                remaining -= xpForLevel(lvl)
                lvl++
            }
            return lvl
        }

    val currentLevelXp: Int
        get() {
            var lvl = 1
            var remaining = totalXp
            while (remaining >= xpForLevel(lvl)) {
                remaining -= xpForLevel(lvl)
                lvl++
            }
            return remaining
        }

    val xpToNextLevel: Int
        get() = xpForLevel(level)

    val xpProgress: Float
        get() = (currentLevelXp.toFloat() / xpToNextLevel.toFloat()).coerceIn(0f, 1f)

    val heroTitle: String
        get() = when {
            level <= 2 -> "Novice Scholar"
            level <= 4 -> "Lore Seeker"
            level <= 7 -> "Arcane Coder"
            level <= 10 -> "Grand Archmage"
            else -> "Cum Laude Legend"
        }

    companion object {
        fun xpForLevel(level: Int): Int = 100 + (level - 1) * 60
    }
}

data class StudyQuestState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val hero: HeroProfile = HeroProfile(),
    val aiSettings: AiSettings = AiSettings(),
    val dungeons: List<CourseDungeon> = emptyList(),
    val badges: List<Badge> = defaultBadges(),
    val lastOpenedDungeonId: String? = null,
    val lastOpenedFloorId: String? = null
) {
    companion object {
        fun defaultBadges(): List<Badge> = listOf(
            Badge("first_dungeon", "Dungeon Pioneer", "Buka Dungeon mata kuliah pertamamu", "book"),
            Badge("first_module", "Lore Learner", "Selesaikan modul belajar & mini-game pertama", "flag"),
            Badge("code_master", "Code Archmage", "Selesaikan modul Bedah Kode Baris-per-Baris", "code"),
            Badge("boss_slayer", "Boss Slayer", "Kalahkan Mini-Boss atau Final Boss pertama", "sword"),
            Badge("focus_monk", "Focus Monk", "Selesaikan sesi Focus Dungeon", "timer"),
            Badge("scholar_lv3", "Lore Seeker", "Capai Level 3 sebagai Hero", "star"),
            Badge("streak_3", "Streak Warrior", "Pertahankan streak belajar 3 hari", "fire")
        )
    }
}
