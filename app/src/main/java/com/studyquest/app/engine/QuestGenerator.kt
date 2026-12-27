package com.studyquest.app.engine

import com.studyquest.app.model.CodeStep
import com.studyquest.app.model.CodeWalkthroughData
import com.studyquest.app.model.DocumentSection
import com.studyquest.app.model.DungeonFloor
import com.studyquest.app.model.Flashcard
import com.studyquest.app.model.LearningModule
import com.studyquest.app.model.MatchPair
import com.studyquest.app.model.MaterialType
import com.studyquest.app.model.MiniGameData
import com.studyquest.app.model.MiniGameType
import com.studyquest.app.model.MythStatement
import com.studyquest.app.model.QuizQuestion
import com.studyquest.app.model.RuneBlank
import com.studyquest.app.model.VisualAnimationData
import com.studyquest.app.model.VisualNode
import com.studyquest.app.model.VisualStep
import com.studyquest.app.model.VisualType
import kotlin.math.ceil

/**
 * Smart offline Floor generator used when Gemini API Key is not set or device is offline.
 * Produces structured learning modules with animated concept stages, code walkthroughs (when code is detected),
 * varied mini-games, mini-boss quizzes, and flashcards.
 */
object QuestGenerator {

    private val definitionPatterns = listOf(
        Regex("^([A-Za-z0-9][A-Za-z0-9 /()\\-]{2,42})\\s+(?:adalah|merupakan|yaitu|ialah)\\s+(.{16,220})$", RegexOption.IGNORE_CASE),
        Regex("^([A-Za-z0-9][A-Za-z0-9 /()\\-]{2,42})\\s+(?:is|refers to|means|represents)\\s+(.{16,220})$", RegexOption.IGNORE_CASE),
        Regex("^([A-Za-z0-9][A-Za-z0-9 /()\\-]{2,38})\\s*[:\\-]\\s+(.{16,220})$")
    )

    fun generateOfflineFloor(
        courseName: String,
        floorNumber: Int,
        fileTitle: String,
        fileName: String,
        materialType: MaterialType,
        selectedSections: List<DocumentSection>,
        previousFloorSummary: String = ""
    ): DungeonFloor {
        val sections = selectedSections.ifEmpty {
            listOf(DocumentSection(fileTitle, "Ringkasan materi $fileTitle.", 1))
        }
        val allSentences = sections.flatMap { splitIntoSentences(it.content) }
        val concepts = extractConcepts(allSentences)

        val loreLink = if (previousFloorSummary.isBlank()) {
            "Ini adalah gerbang awal petualanganmu di Dungeon $courseName!"
        } else {
            "Melanjutkan dari Floor sebelumnya ($previousFloorSummary), kini kamu mendalami $fileTitle."
        }

        val groups = groupSections(sections, maxModules = 3)
        val modules = groups.mapIndexed { idx, group ->
            val groupText = group.joinToString("\n") { it.content }
            val groupSentences = splitIntoSentences(groupText)
            val groupConcepts = extractConcepts(groupSentences)
            val takeaways = extractTakeaways(group)
            val visual = buildOfflineVisual(group.first().title, groupText, takeaways)
            val codeWalkthrough = detectCodeWalkthrough(group.first().title, groupText, visual)
            val miniGame = buildOfflineMiniGame(idx, groupConcepts.ifEmpty { concepts }, takeaways)

            val explanation = takeaways.take(3).joinToString(" ").ifBlank { groupText.take(280) }
            val analogy = buildAnalogyHint(group.first().title, groupText)

            LearningModule(
                title = "Modul ${idx + 1}: ${group.first().title.take(48)}",
                loreConnection = if (idx == 0) loreLink else "Kelanjutan langsung dari Modul $idx di Floor ini.",
                explanation = explanation,
                analogy = analogy,
                keyTakeaways = takeaways,
                visualAnimation = visual,
                codeWalkthrough = codeWalkthrough,
                miniGame = miniGame,
                xpReward = 45,
                goldReward = 15
            )
        }

        val quizQuestions = buildQuizQuestions(concepts, allSentences, fileTitle)
        val flashcards = buildFlashcards(concepts, sections)
        val summary = sections.first().content.take(150).replace('\n', ' ')

        return DungeonFloor(
            floorNumber = floorNumber,
            title = fileTitle,
            fileName = fileName,
            materialType = materialType,
            summary = summary,
            loreConnection = loreLink,
            selectedTopicsCount = sections.size,
            generatedByAi = false,
            modules = modules,
            miniBossQuestions = quizQuestions,
            flashcards = flashcards
        )
    }

    private fun buildOfflineVisual(
        title: String,
        text: String,
        takeaways: List<String>
    ): VisualAnimationData {
        val lower = "$title $text".lowercase()
        return when {
            lower.contains("tree") || lower.contains("pohon") || lower.contains("bst") -> {
                val nodes = listOf(
                    VisualNode("n20", "20", "Root"),
                    VisualNode("n10", "10", "Kiri", parentId = "n20", side = "L"),
                    VisualNode("n30", "30", "Kanan", parentId = "n20", side = "R"),
                    VisualNode("n5", "5", "Leaf", parentId = "n10", side = "L"),
                    VisualNode("n15", "15", "Leaf", parentId = "n10", side = "R")
                )
                val steps = listOf(
                    VisualStep("Mulai di Root (20)", "Pencarian atau traversal dimulai dari simpul akar 20.", "n20", emptyList(), "root"),
                    VisualStep("Turun ke Cabang Kiri (10)", "Nilai lebih kecil diarahkan ke anak kiri yaitu 10.", "n10", listOf("n20"), "left"),
                    VisualStep("Capai Daun Paling Kiri (5)", "Simpul 5 dikunjungi pertama pada Inorder Traversal.", "n5", listOf("n20", "n10", "n5"), "visit", listOf("5")),
                    VisualStep("Cabang Kanan dari 10 (15)", "Setelah 10 dicetak, kunjungan berlanjut ke anak kanan 15.", "n15", listOf("n20", "n10", "n5", "n15"), "right", listOf("5", "10", "15")),
                    VisualStep("Cabang Kanan Root (30)", "Terakhir, seluruh sub-pohon kanan di simpul 30 diproses.", "n30", listOf("n20", "n10", "n5", "n15", "n30"), "done", listOf("5", "10", "15", "20", "30"))
                )
                VisualAnimationData(VisualType.TREE, "Visualisasi Struktur Tree: $title", nodes, steps)
            }
            lower.contains("array") || lower.contains("stack") || lower.contains("queue") || lower.contains("sort") -> {
                val nodes = listOf(
                    VisualNode("a0", "12", "idx 0"),
                    VisualNode("a1", "24", "idx 1"),
                    VisualNode("a2", "36", "idx 2"),
                    VisualNode("a3", "48", "idx 3")
                )
                val steps = listOf(
                    VisualStep("Inisialisasi Memori", "Elemen data tersusun rapi dalam blok indeks berurutan.", "a0", emptyList(), "start"),
                    VisualStep("Akses Elemen Tengah", "Pointer berpindah memeriksa elemen pada indeks 1.", "a1", listOf("a0"), "curr"),
                    VisualStep("Proses Elemen Berikutnya", "Operasi berlanjut ke indeks 2 sesuai aturan struktur data.", "a2", listOf("a0", "a1"), "curr"),
                    VisualStep("Elemen Akhir Tercapai", "Seluruh elemen berhasil diproses secara terstruktur.", "a3", listOf("a0", "a1", "a2", "a3"), "top")
                )
                VisualAnimationData(VisualType.ARRAY_STACK, "Visualisasi Memori: $title", nodes, steps)
            }
            else -> {
                val labels = takeaways.take(4).mapIndexed { i, t ->
                    VisualNode("f$i", "Tahap ${i + 1}", t.take(26))
                }.ifEmpty {
                    listOf(
                        VisualNode("f0", "Input", "Konsep Awal"),
                        VisualNode("f1", "Proses", "Mekanisme Inti"),
                        VisualNode("f2", "Output", "Hasil Akhir")
                    )
                }
                val steps = labels.mapIndexed { i, node ->
                    VisualStep(
                        title = "Tahap ${i + 1}: ${node.label}",
                        caption = takeaways.getOrElse(i) { "Memahami alur ${node.label} pada materi $title." },
                        activeNodeId = node.id,
                        visitedNodeIds = labels.take(i).map { it.id },
                        pointerLabel = "aktif"
                    )
                }
                VisualAnimationData(VisualType.FLOW_PIPELINE, "Alur Konsep: $title", labels, steps)
            }
        }
    }

    private fun detectCodeWalkthrough(
        title: String,
        text: String,
        visual: VisualAnimationData
    ): CodeWalkthroughData? {
        val codeLikeLines = text.lines()
            .map { it.trimEnd() }
            .filter { line ->
                val t = line.trim()
                t.contains("fun ") || t.contains("def ") || t.contains("void ") ||
                    t.contains("int ") || t.contains("SELECT ") || t.contains("return ") ||
                    (t.contains("(") && t.contains(")") && (t.contains("{") || t.endsWith(";")))
            }
            .take(8)

        if (codeLikeLines.size < 2) return null

        val steps = codeLikeLines.mapIndexed { idx, line ->
            val nodeId = visual.nodes.getOrNull(idx % visual.nodes.size.coerceAtLeast(1))?.id.orEmpty()
            CodeStep(
                lineIndex = idx,
                title = "Baris ${idx + 1}",
                explanation = "Menjalankan instruksi `${line.trim()}` sebagai bagian dari alur $title.",
                memoryWatch = mapOf("baris" to "${idx + 1}", "status" to "dieksekusi"),
                activeVisualNodeId = nodeId,
                visitedVisualNodeIds = visual.nodes.take(idx).map { it.id }
            )
        }
        return CodeWalkthroughData(
            language = "Code",
            title = "Bedah Kode: $title",
            codeLines = codeLikeLines,
            steps = steps,
            visualData = visual
        )
    }

    private fun buildOfflineMiniGame(
        moduleIndex: Int,
        concepts: List<Pair<String, String>>,
        takeaways: List<String>
    ): MiniGameData {
        return when (moduleIndex % 4) {
            0 -> {
                val pairs = concepts.take(4).map { (t, d) -> MatchPair(term = t, definition = d.take(90)) }
                    .ifEmpty {
                        takeaways.take(3).mapIndexed { i, t ->
                            MatchPair(term = "Poin ${i + 1}", definition = t.take(85))
                        }
                    }
                MiniGameData(
                    type = MiniGameType.CONCEPT_MATCH,
                    instruction = "Jodohkan istilah di kiri dengan penjelasan yang cocok di kanan!",
                    matchPairs = pairs
                )
            }
            1 -> {
                val steps = takeaways.take(4).map { it.take(85) }
                    .ifEmpty { listOf("Pahami konsep dasar", "Analisis contoh kasus", "Uji pemahaman lewat latihan") }
                MiniGameData(
                    type = MiniGameType.SEQUENCE_BUILDER,
                    instruction = "Susun urutan konsep/tahapan berikut dari awal sampai akhir!",
                    sequenceSteps = steps
                )
            }
            2 -> {
                val myths = concepts.take(3).mapIndexed { idx, (term, def) ->
                    val isFact = idx % 2 == 0
                    MythStatement(
                        statement = if (isFact) "$term adalah ${def.take(110)}" else "$term sama sekali tidak berhubungan dengan ${def.take(70)}",
                        isFact = isFact,
                        explanation = "$term: $def"
                    )
                }.ifEmpty {
                    listOf(
                        MythStatement(
                            statement = takeaways.firstOrNull() ?: "Memahami konsep dasar membantu menyelesaikan soal ujian.",
                            isFact = true,
                            explanation = "Pernyataan ini sesuai dengan ringkasan materi yang kamu pilih."
                        )
                    )
                }
                MiniGameData(
                    type = MiniGameType.MYTH_VS_FACT,
                    instruction = "Tentukan apakah pernyataan berikut FAKTA atau MITOS!",
                    mythStatements = myths
                )
            }
            else -> {
                val pool = concepts.map { it.first }.distinct()
                val blanks = concepts.take(3).map { (term, def) ->
                    val distractors = (pool.filter { !it.equals(term, ignoreCase = true) } + listOf("Cache", "Compiler", "Thread"))
                        .distinct().take(2)
                    RuneBlank(
                        sentenceWithBlank = "[___] merupakan ${def.take(120)}",
                        correctRune = term,
                        runeOptions = (distractors + term).shuffled(),
                        explanation = "Istilah yang tepat adalah $term."
                    )
                }.ifEmpty {
                    listOf(
                        RuneBlank(
                            sentenceWithBlank = "Aktif berlatih konsep membuat pemahaman materi semakin [___].",
                            correctRune = "kuat",
                            runeOptions = listOf("kuat", "hilang", "acak"),
                            explanation = "Latihan aktif memperkuat memori jangka panjang."
                        )
                    )
                }
                MiniGameData(
                    type = MiniGameType.RUNE_FILL_IN,
                    instruction = "Pilih Rune yang tepat untuk melengkapi konsep berikut!",
                    runeBlanks = blanks
                )
            }
        }
    }

    private fun buildAnalogyHint(title: String, text: String): String {
        val lower = "$title $text".lowercase()
        return when {
            lower.contains("tree") -> "Bayangkan seperti silsilah keluarga atau struktur folder di laptop: setiap folder bisa punya sub-folder kiri dan kanan."
            lower.contains("stack") -> "Bayangkan tumpukan piring di kantin: piring terakhir yang ditaruh di atas adalah yang pertama diambil (LIFO)."
            lower.contains("queue") -> "Bayangkan antrean kasir: siapa yang datang lebih dulu, dia yang dilayani pertama (FIFO)."
            lower.contains("http") || lower.contains("jaringan") -> "Bayangkan seperti memesan makanan di restoran: kamu (Client) kirim pesanan ke pelayan (Server) yang meneruskannya ke dapur (Database)."
            else -> "Bayangkan konsep $title seperti alur kerja sistem sehari-hari di mana setiap komponen punya peran spesifik dan saling terhubung."
        }
    }

    private fun groupSections(sections: List<DocumentSection>, maxModules: Int): List<List<DocumentSection>> {
        if (sections.size <= maxModules) return sections.map { listOf(it) }
        val chunk = ceil(sections.size.toDouble() / maxModules).toInt().coerceAtLeast(1)
        return sections.chunked(chunk)
    }

    private fun extractTakeaways(group: List<DocumentSection>): List<String> {
        val points = mutableListOf<String>()
        for (sec in group) {
            sec.content.lines()
                .map { it.trim().trimStart('•', '-', '*', '·').trim() }
                .filter { it.length >= 16 }
                .forEach { line ->
                    if (points.size < 4) points.add(line.take(190))
                }
        }
        return points.ifEmpty { listOf(group.first().content.take(190)) }
    }

    private fun splitIntoSentences(text: String): List<String> = text
        .replace("\n", ". ")
        .split(Regex("(?<=[.!?])\\s+"))
        .map { it.trim().trimStart('•', '-', '*', '·').trim() }
        .filter { it.length in 22..240 }

    private fun extractConcepts(sentences: List<String>): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        val seen = mutableSetOf<String>()
        for (s in sentences) {
            for (p in definitionPatterns) {
                val m = p.matchEntire(s.trimEnd('.'))
                if (m != null) {
                    val term = m.groupValues[1].trim()
                    val def = m.groupValues[2].trim().trimEnd('.')
                    if (term.split(Regex("\\s+")).size in 1..5 && seen.add(term.lowercase())) {
                        out.add(term to def)
                    }
                    break
                }
            }
            if (out.size >= 8) break
        }
        return out
    }

    private fun buildQuizQuestions(
        concepts: List<Pair<String, String>>,
        sentences: List<String>,
        title: String
    ): List<QuizQuestion> {
        val pool = (concepts.map { it.first } + listOf("Array", "Tree", "Queue", "Stack", "Hash Table", "Algoritma")).distinct()
        val questions = concepts.take(4).mapNotNull { (term, def) ->
            val distractors = pool.filter { !it.equals(term, ignoreCase = true) }.shuffled().take(3)
            if (distractors.size < 3) null else {
                val opts = (distractors + term).shuffled()
                QuizQuestion(
                    question = "Istilah manakah yang sesuai dengan penjelasan:\n\"${def.take(150)}\"?",
                    options = opts,
                    correctIndex = opts.indexOf(term),
                    explanation = "$term: $def"
                )
            }
        }
        if (questions.isNotEmpty()) return questions

        return listOf(
            QuizQuestion(
                question = "Apa tujuan utama mempelajari topik \"$title\"?",
                options = listOf(
                    "Menguasai konsep inti dan penerapannya di kasus nyata",
                    "Menghafal tanpa memahami alur kerjanya",
                    "Melewatkan praktik coding sepenuhnya",
                    "Menghapus catatan pertemuan sebelumnya"
                ),
                correctIndex = 0,
                explanation = sentences.firstOrNull() ?: "Memahami konsep inti $title."
            )
        )
    }

    private fun buildFlashcards(
        concepts: List<Pair<String, String>>,
        sections: List<DocumentSection>
    ): List<Flashcard> {
        val cards = concepts.take(5).map { (t, d) -> Flashcard("Apa itu $t?", d) }
        if (cards.isNotEmpty()) return cards
        return sections.take(4).map { Flashcard("Ringkasan: ${it.title}", it.content.take(160)) }
    }
}
