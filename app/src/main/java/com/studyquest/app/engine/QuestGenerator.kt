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
            val visual = buildOfflineVisual(group.first().title, groupText)
            val (codeWalkthrough, shortSnippet) = detectCodeWalkthrough(group.first().title, groupText, visual)
            val miniGame = buildOfflineMiniGame(idx, groupConcepts.ifEmpty { concepts }, takeaways)

            val explanation = takeaways.take(3).joinToString(" ").ifBlank { groupText.take(280) }
            val analogy = buildAnalogyHint(group.first().title, groupText)

            LearningModule(
                title = "Modul ${idx + 1}: ${group.first().title.take(48)}",
                loreConnection = if (idx == 0) loreLink else "Kelanjutan langsung dari Modul $idx di Floor ini.",
                explanation = explanation,
                analogy = analogy,
                keyTakeaways = takeaways,
                codeSnippet = shortSnippet,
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

    /**
     * Returns a real 2D animation ONLY when the topic genuinely matches a visualizable structure/process.
     * Returns null for plain theory/definitions so we NEVER show chopped sentence fragments in boxes!
     */
    private fun buildOfflineVisual(
        title: String,
        text: String
    ): VisualAnimationData? {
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
                    VisualStep("Mulai di Root (20)", "Traversal dimulai dari simpul akar 20.", "n20", emptyList(), "root"),
                    VisualStep("Turun ke Cabang Kiri (10)", "Nilai lebih kecil diarahkan ke anak kiri yaitu 10.", "n10", listOf("n20"), "left"),
                    VisualStep("Capai Daun Paling Kiri (5)", "Simpul 5 dikunjungi pertama pada Inorder Traversal.", "n5", listOf("n20", "n10", "n5"), "visit", listOf("5")),
                    VisualStep("Cabang Kanan dari 10 (15)", "Setelah 10 dicetak, kunjungan berlanjut ke anak kanan 15.", "n15", listOf("n20", "n10", "n5", "n15"), "right", listOf("5", "10", "15")),
                    VisualStep("Cabang Kanan Root (30)", "Terakhir, sub-pohon kanan di simpul 30 diproses.", "n30", listOf("n20", "n10", "n5", "n15", "n30"), "done", listOf("5", "10", "15", "20", "30"))
                )
                VisualAnimationData(VisualType.TREE, "Visualisasi Struktur Tree: $title", nodes = nodes, steps = steps)
            }
            lower.contains("http") || lower.contains("api") || lower.contains("server") || lower.contains("jaringan") || lower.contains("client") -> {
                VisualAnimationData(
                    type = VisualType.SCENE_2D,
                    title = "Animasi 2D: Alur Client - Server - Database",
                    sceneKind = "CLIENT_SERVER",
                    steps = listOf(
                        VisualStep("1. Client Mengirim Request", "Perangkat Client mengirim paket permintaan data ke Server.", "0"),
                        VisualStep("2. Server Memproses & Query", "API Server memvalidasi permintaan lalu mengambil data ke Database.", "1"),
                        VisualStep("3. Database Mengirim Hasil", "Database menemukan record yang cocok dan mengembalikannya ke Server.", "2"),
                        VisualStep("4. Response Tampil di Client", "Server mengirim JSON 200 OK kembali ke layar Client!", "3")
                    )
                )
            }
            lower.contains("sort") || lower.contains("urut") || lower.contains("bubble") || lower.contains("merge") || lower.contains("quick") -> {
                VisualAnimationData(
                    type = VisualType.SCENE_2D,
                    title = "Animasi 2D: Perbandingan & Pertukaran Sorting",
                    sceneKind = "SORTING_BARS",
                    steps = listOf(
                        VisualStep("1. Data Awal Acak", "Elemen masih acak: [42, 18, 35, 12, 28].", "0"),
                        VisualStep("2. Bandingkan & Tukar", "Bandingkan elemen bersebelahan dan tukar yang lebih kecil ke kiri.", "1"),
                        VisualStep("3. Posisi Menengah", "Elemen terkecil mulai bergeser rapi ke sisi kiri.", "2"),
                        VisualStep("4. Terurut Sempurna!", "Seluruh elemen berhasil diurutkan menaik: [12, 18, 28, 35, 42]!", "3")
                    )
                )
            }
            lower.contains("cpu") || lower.contains("prosesor") || lower.contains("fetch") || lower.contains("compiler") || lower.contains("sistem operasi") -> {
                VisualAnimationData(
                    type = VisualType.SCENE_2D,
                    title = "Animasi 2D: Siklus Eksekusi CPU",
                    sceneKind = "CPU_CYCLE",
                    steps = listOf(
                        VisualStep("1. Fetch (Ambil Instruksi)", "CPU mengambil instruksi berikutnya dari RAM.", "0"),
                        VisualStep("2. Decode (Terjemahkan)", "Control Unit menerjemahkan kode biner instruksi.", "1"),
                        VisualStep("3. Execute (Jalankan di ALU)", "ALU mengeksekusi perhitungan atau operasi logika.", "2"),
                        VisualStep("4. Store (Simpan Hasil)", "Hasil eksekusi ditulis kembali ke Register/RAM.", "3")
                    )
                )
            }
            lower.contains("stack") || lower.contains("queue") || lower.contains("lifo") || lower.contains("fifo") -> {
                VisualAnimationData(
                    type = VisualType.SCENE_2D,
                    title = "Animasi 2D: Operasi Stack (LIFO)",
                    sceneKind = "STACK_QUEUE",
                    steps = listOf(
                        VisualStep("1. Push Data A", "Blok A masuk ke dasar tumpukan Stack.", "0"),
                        VisualStep("2. Push Data B", "Blok B ditumpuk di atas A.", "1"),
                        VisualStep("3. Push Data C (TOP)", "Blok C berada paling atas (TOP).", "2"),
                        VisualStep("4. Pop Data C!", "Elemen paling atas (C) keluar duluan sesuai prinsip LIFO!", "3")
                    )
                )
            }
            else -> null // Plain theory/explanation: DO NOT force chopped text boxes!
        }
    }

    /**
     * Sends ALL detected code (even 1-line Hello World, variable assignments, loops, functions, or SQL)
     * into the Python Tutor-style visualizer with Global frame & live print output!
     */
    private fun detectCodeWalkthrough(
        title: String,
        text: String,
        visual: VisualAnimationData?
    ): Pair<CodeWalkthroughData?, String> {
        val codeLikeLines = text.lines()
            .map { it.trimEnd() }
            .filter { line ->
                val t = line.trim()
                t.contains("fun ") || t.contains("def ") || t.contains("void ") ||
                    t.contains("int ") || t.contains("val ") || t.contains("var ") ||
                    t.contains("for ") || t.contains("while ") || t.contains("if ") ||
                    t.contains("SELECT ") || t.contains("return ") ||
                    t.contains("println(") || t.contains("print(") ||
                    t.contains("System.out.") || t.contains("console.log(") ||
                    (t.contains("(") && t.contains(")") && (t.contains("{") || t.endsWith(";")))
            }
            .take(12)

        if (codeLikeLines.isEmpty()) return null to ""

        val runningVars = linkedMapOf<String, String>()
        val runningOutput = mutableListOf<String>()
        val assignRegex = Regex("^(?:val|var|int|let|const)?\\s*([a-zA-Z_]\\w*)\\s*=\\s*(.+?);?$")
        val printRegex = Regex("(?:println|print|console\\.log)\\(([\"']?)(.*?)\\1\\)")

        val steps = codeLikeLines.mapIndexed { idx, line ->
            val t = line.trim()
            assignRegex.matchEntire(t)?.let { m ->
                runningVars[m.groupValues[1]] = m.groupValues[2].trim().take(24)
            }
            printRegex.find(t)?.let { m ->
                runningOutput.add(m.groupValues[2].ifBlank { "(output baris ${idx + 1})" })
            }
            val nodeId = visual?.nodes?.getOrNull(idx % visual.nodes.size.coerceAtLeast(1))?.id.orEmpty()
            CodeStep(
                lineIndex = idx,
                prevLineIndex = if (idx > 0) idx - 1 else -1,
                title = "Baris ${idx + 1}",
                explanation = "Mengeksekusi instruksi `${t}` pada alur $title.",
                memoryWatch = runningVars.toMap(),
                frames = listOf(
                    com.studyquest.app.model.TutorFrame(
                        name = "Global frame",
                        variables = runningVars.toMap().ifEmpty { mapOf("baris" to "${idx + 1}") },
                        isActive = true
                    )
                ),
                activeVisualNodeId = nodeId,
                visitedVisualNodeIds = visual?.nodes?.take(idx)?.map { it.id }.orEmpty(),
                outputSoFar = runningOutput.toList()
            )
        }
        return CodeWalkthroughData(
            language = "Code",
            title = "Python Tutor: $title",
            codeLines = codeLikeLines,
            steps = steps,
            visualData = visual
        ) to ""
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
