package com.studyquest.app.ai

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.studyquest.app.model.AiSettings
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
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Modular Gemini AI client supporting custom model IDs (e.g. gemini-2.5-flash, gemini-2.5-pro, or custom).
 */
object GeminiAiService {

    private val gson = Gson()

    fun testConnection(apiKey: String, modelId: String): Result<String> = runCatching {
        require(apiKey.isNotBlank()) { "API Key masih kosong." }
        val cleanModel = modelId.trim().ifBlank { "gemini-2.5-flash" }
        val response = callGemini(
            apiKey = apiKey.trim(),
            modelId = cleanModel,
            prompt = "Jawab singkat dalam Bahasa Indonesia: Koneksi StudyQuest ke model $cleanModel berhasil!",
            jsonMode = false
        )
        response.trim().ifBlank { "Terhubung ke $cleanModel!" }
    }

    fun listAvailableModels(apiKey: String): Result<List<String>> = runCatching {
        require(apiKey.isNotBlank()) { "Masukkan Gemini API Key terlebih dahulu." }
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models?key=${apiKey.trim()}"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
        }
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (code !in 200..299) {
            error("Gagal memuat daftar model (HTTP $code).")
        }
        val root = JsonParser.parseString(body).asJsonObject
        val models = root.getAsJsonArray("models")?.mapNotNull { elem ->
            val obj = elem.asJsonObject
            val methods = obj.getAsJsonArray("supportedGenerationMethods")?.map { it.asString }.orEmpty()
            val name = obj.get("name")?.asString?.removePrefix("models/").orEmpty()
            if ("generateContent" in methods && name.contains("gemini", ignoreCase = true)) name else null
        }.orEmpty()
        require(models.isNotEmpty()) { "Tidak ada model Gemini aktif yang ditemukan." }
        models.sortedDescending()
    }

    fun askMentor(
        settings: AiSettings,
        moduleTitle: String,
        moduleContext: String,
        question: String
    ): Result<String> = runCatching {
        require(settings.apiKey.isNotBlank()) { "Masukkan Gemini API Key di tab Hero > Pengaturan AI dulu ya." }
        val prompt = """
            Kamu adalah AI Mentor StudyQuest untuk mahasiswa Teknik Informatika.
            Gaya bahasa: ${settings.tutorStyle.promptHint}
            Topik modul: $moduleTitle
            Ringkasan materi: ${moduleContext.take(1500)}

            Pertanyaan mahasiswa: $question

            Berikan jawaban yang jelas, ramah, mudah dipahami (maksimal 4-6 kalimat), dan beri 1 contoh atau analogi konkret jika relevan.
        """.trimIndent()

        callGemini(
            apiKey = settings.apiKey.trim(),
            modelId = settings.modelId.trim().ifBlank { "gemini-2.5-flash" },
            prompt = prompt,
            jsonMode = false
        ).trim()
    }

    fun generateFloorWithAi(
        settings: AiSettings,
        courseName: String,
        floorNumber: Int,
        fileTitle: String,
        fileName: String,
        materialType: MaterialType,
        selectedSections: List<DocumentSection>,
        previousFloorSummary: String
    ): Result<DungeonFloor> = runCatching {
        require(settings.apiKey.isNotBlank()) { "API Key belum diisi." }
        val combinedText = selectedSections.joinToString("\n\n") { sec ->
            "[Bagian ${sec.pageOrSlideNumber}: ${sec.title}]\n${sec.content}"
        }.take(16000)

        val prevContext = if (previousFloorSummary.isBlank()) {
            "Ini adalah Floor pertama di mata kuliah $courseName."
        } else {
            "Ringkasan Floor sebelumnya di mata kuliah $courseName: $previousFloorSummary"
        }

        val prompt = """
            Kamu adalah arsitek kurikulum RPG interaktif StudyQuest untuk mahasiswa Teknik Informatika.
            Gaya penjelasan: ${settings.tutorStyle.promptHint}
            Mata Kuliah (Dungeon): $courseName
            Floor ke-$floorNumber: $fileTitle
            $prevContext

            Berikut isi materi yang DIPILIH mahasiswa untuk dipelajari:
            $combinedText

            Buatlah JSON valid TANPA markdown fence dengan skema persis seperti ini:
            {
              "summary": "ringkasan singkat 2 kalimat",
              "loreConnection": "1-2 kalimat bagaimana materi ini nyambung dengan Floor sebelumnya",
              "modules": [
                {
                  "title": "Judul Modul",
                  "loreConnection": "keterkaitan singkat modul ini",
                  "explanation": "penjelasan materi yang jelas, terstruktur, 3-5 kalimat",
                  "analogy": "analogi dunia nyata yang mudah dibayangkan",
                  "keyTakeaways": ["poin 1", "poin 2", "poin 3"],
                  "visualAnimation": {
                    "type": "TREE | ARRAY_STACK | FLOW_PIPELINE",
                    "title": "Judul Visual Animasi",
                    "nodes": [
                      {"id": "n1", "label": "Label", "subLabel": "Info", "parentId": null, "side": ""}
                    ],
                    "steps": [
                      {"title": "Judul Langkah", "caption": "Penjelasan gerakan untuk narator suara", "activeNodeId": "n1", "visitedNodeIds": ["n1"], "pointerLabel": "aktif", "outputSoFar": []}
                    ]
                  },
                  "codeWalkthrough": {
                    "language": "Kotlin",
                    "title": "Bedah Kode Contoh",
                    "codeLines": ["baris 1", "baris 2", "baris 3"],
                    "steps": [
                      {"lineIndex": 0, "title": "Langkah 1", "explanation": "Penjelasan rinci baris ini untuk pemula", "memoryWatch": {"var": "nilai"}, "activeVisualNodeId": "n1", "visitedVisualNodeIds": [], "outputSoFar": []}
                    ]
                  },
                  "miniGame": {
                    "type": "CONCEPT_MATCH | SEQUENCE_BUILDER | MYTH_VS_FACT | RUNE_FILL_IN",
                    "instruction": "Instruksi singkat",
                    "matchPairs": [{"term": "Istilah", "definition": "Analogi/arti singkat"}],
                    "sequenceSteps": ["Langkah 1 benar", "Langkah 2 benar", "Langkah 3 benar"],
                    "mythStatements": [{"statement": "Pernyataan", "isFact": true, "explanation": "Penjelasan"}],
                    "runeBlanks": [{"sentenceWithBlank": "Kalimat dengan [___]", "correctRune": "kata", "runeOptions": ["kata", "opsi2", "opsi3"], "explanation": "Alasan"}]
                  }
                }
              ],
              "miniBossQuestions": [
                {"question": "Soal konsep", "options": ["A", "B", "C", "D"], "correctIndex": 0, "explanation": "Pembahasan"}
              ],
              "flashcards": [
                {"front": "Pertanyaan singkat", "back": "Jawaban singkat"}
              ]
            }

            Aturan penting:
            1. Buat 2 sampai 3 modul di dalam "modules", dengan variasi miniGame type yang berbeda antar modul.
            2. Untuk visualAnimation: jika materi tentang tree/hierarki pakai "TREE" (pakai parentId & side "L"/"R"), jika tentang array/stack/queue/sorting pakai "ARRAY_STACK", lainnya pakai "FLOW_PIPELINE" (3-5 nodes, 3-5 steps).
            3. Jika materi berkaitan dengan coding/algoritma/struktur data/SQL, WAJIB isi "codeWalkthrough" secara rinci baris-per-baris dan sinkronkan activeVisualNodeId dengan nodes di visualAnimation. Jika murni non-coding, boleh null.
            4. Buat 4 soal di miniBossQuestions dan 4 kartu di flashcards. Semua teks dalam Bahasa Indonesia.
        """.trimIndent()

        val rawJson = callGemini(
            apiKey = settings.apiKey.trim(),
            modelId = settings.modelId.trim().ifBlank { "gemini-2.5-flash" },
            prompt = prompt,
            jsonMode = true
        )

        parseFloorJson(
            rawJson = rawJson,
            floorNumber = floorNumber,
            fileTitle = fileTitle,
            fileName = fileName,
            materialType = materialType,
            selectedTopicsCount = selectedSections.size
        )
    }

    private fun callGemini(
        apiKey: String,
        modelId: String,
        prompt: String,
        jsonMode: Boolean
    ): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 25000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        val payload = JsonObject().apply {
            val part = JsonObject().apply { addProperty("text", prompt) }
            val partsArr = com.google.gson.JsonArray().apply { add(part) }
            val contentObj = JsonObject().apply { add("parts", partsArr) }
            val contentsArr = com.google.gson.JsonArray().apply { add(contentObj) }
            add("contents", contentsArr)

            if (jsonMode) {
                val genConfig = JsonObject().apply {
                    addProperty("responseMimeType", "application/json")
                    addProperty("temperature", 0.4)
                }
                add("generationConfig", genConfig)
            }
        }

        OutputStreamWriter(connection.outputStream, StandardCharsets.UTF_8).use { writer ->
            writer.write(gson.toJson(payload))
        }

        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()

        if (code !in 200..299) {
            val errMsg = runCatching {
                JsonParser.parseString(body).asJsonObject
                    .getAsJsonObject("error")?.get("message")?.asString
            }.getOrNull() ?: "HTTP $code"
            error("Gemini API error ($code): $errMsg")
        }

        val root = JsonParser.parseString(body).asJsonObject
        val text = root.getAsJsonArray("candidates")
            ?.firstOrNull()?.asJsonObject
            ?.getAsJsonObject("content")
            ?.getAsJsonArray("parts")
            ?.firstOrNull()?.asJsonObject
            ?.get("text")?.asString
            ?: error("Respon Gemini kosong.")

        return text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    internal fun parseFloorJson(
        rawJson: String,
        floorNumber: Int,
        fileTitle: String,
        fileName: String,
        materialType: MaterialType,
        selectedTopicsCount: Int
    ): DungeonFloor {
        val root = JsonParser.parseString(rawJson).asJsonObject
        val summary = root.get("summary")?.asString ?: "Materi $fileTitle"
        val floorLore = root.get("loreConnection")?.asString.orEmpty()

        val modules = mutableListOf<LearningModule>()
        root.getAsJsonArray("modules")?.forEach { elem ->
            val obj = elem.asJsonObject
            val visual = obj.get("visualAnimation")?.takeIf { it.isJsonObject }?.asJsonObject?.let { parseVisual(it) }
            val codeWalk = obj.get("codeWalkthrough")?.takeIf { it.isJsonObject }?.asJsonObject?.let { parseCodeWalkthrough(it, visual) }
            val miniGame = obj.get("miniGame")?.takeIf { it.isJsonObject }?.asJsonObject?.let { parseMiniGame(it) } ?: MiniGameData()

            modules.add(
                LearningModule(
                    title = obj.get("title")?.asString ?: "Modul Belajar",
                    loreConnection = obj.get("loreConnection")?.asString.orEmpty(),
                    explanation = obj.get("explanation")?.asString ?: summary,
                    analogy = obj.get("analogy")?.asString.orEmpty(),
                    keyTakeaways = obj.getAsJsonArray("keyTakeaways")?.mapNotNull { it.asString }.orEmpty(),
                    visualAnimation = visual,
                    codeWalkthrough = codeWalk,
                    miniGame = miniGame
                )
            )
        }

        val bossQuestions = root.getAsJsonArray("miniBossQuestions")?.mapNotNull { elem ->
            runCatching {
                val o = elem.asJsonObject
                val opts = o.getAsJsonArray("options").map { it.asString }
                QuizQuestion(
                    question = o.get("question").asString,
                    options = opts,
                    correctIndex = o.get("correctIndex").asInt.coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = o.get("explanation")?.asString.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        val flashcards = root.getAsJsonArray("flashcards")?.mapNotNull { elem ->
            runCatching {
                val o = elem.asJsonObject
                Flashcard(front = o.get("front").asString, back = o.get("back").asString)
            }.getOrNull()
        }.orEmpty()

        require(modules.isNotEmpty()) { "AI tidak mengembalikan modul belajar." }

        return DungeonFloor(
            floorNumber = floorNumber,
            title = fileTitle,
            fileName = fileName,
            materialType = materialType,
            summary = summary,
            loreConnection = floorLore,
            selectedTopicsCount = selectedTopicsCount,
            generatedByAi = true,
            modules = modules,
            miniBossQuestions = bossQuestions,
            flashcards = flashcards
        )
    }

    private fun parseVisual(obj: JsonObject): VisualAnimationData {
        val typeStr = obj.get("type")?.asString?.uppercase().orEmpty()
        val type = when {
            typeStr.contains("TREE") -> VisualType.TREE
            typeStr.contains("ARRAY") || typeStr.contains("STACK") -> VisualType.ARRAY_STACK
            else -> VisualType.FLOW_PIPELINE
        }
        val nodes = obj.getAsJsonArray("nodes")?.mapNotNull { el ->
            runCatching {
                val n = el.asJsonObject
                VisualNode(
                    id = n.get("id").asString,
                    label = n.get("label").asString,
                    subLabel = n.get("subLabel")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    parentId = n.get("parentId")?.takeIf { !it.isJsonNull }?.asString,
                    side = n.get("side")?.takeIf { !it.isJsonNull }?.asString.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        val steps = obj.getAsJsonArray("steps")?.mapNotNull { el ->
            runCatching {
                val s = el.asJsonObject
                VisualStep(
                    title = s.get("title")?.asString ?: "Langkah",
                    caption = s.get("caption")?.asString.orEmpty(),
                    activeNodeId = s.get("activeNodeId")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    visitedNodeIds = s.getAsJsonArray("visitedNodeIds")?.mapNotNull { it.asString }.orEmpty(),
                    pointerLabel = s.get("pointerLabel")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    outputSoFar = s.getAsJsonArray("outputSoFar")?.mapNotNull { it.asString }.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        return VisualAnimationData(
            type = type,
            title = obj.get("title")?.asString ?: "Visualisasi Konsep",
            nodes = nodes,
            steps = steps
        )
    }

    private fun parseCodeWalkthrough(
        obj: JsonObject,
        linkedVisual: VisualAnimationData?
    ): CodeWalkthroughData? {
        val lines = obj.getAsJsonArray("codeLines")?.mapNotNull { it.asString }.orEmpty()
        if (lines.isEmpty()) return null

        val steps = obj.getAsJsonArray("steps")?.mapNotNull { el ->
            runCatching {
                val s = el.asJsonObject
                val mem = mutableMapOf<String, String>()
                s.get("memoryWatch")?.takeIf { it.isJsonObject }?.asJsonObject?.entrySet()?.forEach { (k, v) ->
                    mem[k] = if (v.isJsonPrimitive) v.asString else v.toString()
                }
                CodeStep(
                    lineIndex = s.get("lineIndex").asInt.coerceIn(0, lines.lastIndex),
                    title = s.get("title")?.asString ?: "Eksekusi Baris",
                    explanation = s.get("explanation")?.asString.orEmpty(),
                    memoryWatch = mem,
                    activeVisualNodeId = s.get("activeVisualNodeId")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    visitedVisualNodeIds = s.getAsJsonArray("visitedVisualNodeIds")?.mapNotNull { it.asString }.orEmpty(),
                    outputSoFar = s.getAsJsonArray("outputSoFar")?.mapNotNull { it.asString }.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        return CodeWalkthroughData(
            language = obj.get("language")?.asString ?: "Kotlin",
            title = obj.get("title")?.asString ?: "Bedah Kode Baris-per-Baris",
            codeLines = lines,
            steps = steps,
            visualData = linkedVisual
        )
    }

    private fun parseMiniGame(obj: JsonObject): MiniGameData {
        val typeStr = obj.get("type")?.asString?.uppercase().orEmpty()
        val type = when {
            typeStr.contains("SEQUENCE") -> MiniGameType.SEQUENCE_BUILDER
            typeStr.contains("MYTH") -> MiniGameType.MYTH_VS_FACT
            typeStr.contains("RUNE") -> MiniGameType.RUNE_FILL_IN
            else -> MiniGameType.CONCEPT_MATCH
        }

        val pairs = obj.getAsJsonArray("matchPairs")?.mapNotNull { el ->
            runCatching {
                val p = el.asJsonObject
                MatchPair(term = p.get("term").asString, definition = p.get("definition").asString)
            }.getOrNull()
        }.orEmpty()

        val seq = obj.getAsJsonArray("sequenceSteps")?.mapNotNull { it.asString }.orEmpty()

        val myths = obj.getAsJsonArray("mythStatements")?.mapNotNull { el ->
            runCatching {
                val m = el.asJsonObject
                MythStatement(
                    statement = m.get("statement").asString,
                    isFact = m.get("isFact").asBoolean,
                    explanation = m.get("explanation")?.asString.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        val runes = obj.getAsJsonArray("runeBlanks")?.mapNotNull { el ->
            runCatching {
                val r = el.asJsonObject
                RuneBlank(
                    sentenceWithBlank = r.get("sentenceWithBlank").asString,
                    correctRune = r.get("correctRune").asString,
                    runeOptions = r.getAsJsonArray("runeOptions").map { it.asString },
                    explanation = r.get("explanation")?.asString.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        return MiniGameData(
            type = type,
            instruction = obj.get("instruction")?.asString ?: "Selesaikan tantangan belajar ini!",
            matchPairs = pairs,
            sequenceSteps = seq,
            mythStatements = myths,
            runeBlanks = runes
        )
    }
}
