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
import com.studyquest.app.model.TutorFrame
import com.studyquest.app.model.TutorHeapObject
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
                  "explanation": "penjelasan materi yang jelas, mengalir, mendalam, 4-6 kalimat",
                  "analogy": "analogi dunia nyata yang mudah dibayangkan",
                  "keyTakeaways": ["poin 1", "poin 2", "poin 3"],
                  "codeSnippet": "opsional: contoh kode pendek 1-3 baris (misal Hello World / sintaks dasar), kosongkan jika tidak perlu",
                  "visualAnimation": null,
                  "codeWalkthrough": null,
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

            ATURAN WAJIB (SANGAT PENTING):
            1. Buat 2 sampai 3 modul di dalam "modules", dengan variasi miniGame type yang berbeda antar modul.
            2. ATURAN VISUAL ANIMASI ("visualAnimation"):
               - Jika modul HANYA berupa penjelasan teori, definisi, pengantar, atau sejarah tanpa proses visual nyata: WAJIB isi "visualAnimation": null! JANGAN PERNAH memotong-motong kalimat lalu memasukkannya ke kotak-kotak alur.
               - HANYA isi "visualAnimation" jika materi benar-benar cocok dianimasikan secara 2D:
                 * type: "SCENE_2D" dengan "sceneKind":
                   - "CLIENT_SERVER" (untuk jaringan, HTTP, REST API, client-server, database)
                   - "SORTING_BARS" (untuk algoritma pengurutan / pencarian)
                   - "CPU_CYCLE" (untuk sistem operasi, CPU, proses, compiler, pipeline)
                   - "STACK_QUEUE" (untuk stack, queue, antrean, buffer)
                 * type: "TREE" HANYA jika materi benar-benar tentang Tree / Binary Tree / BST / Hierarki!
                 * type: "ARRAY_STACK" HANYA untuk Array / Linked List / Pointer!
               - Format jika diisi: {"type":"SCENE_2D","sceneKind":"CLIENT_SERVER","title":"Judul","nodes":[...],"steps":[{"title":"...","caption":"...","activeNodeId":"...","visitedNodeIds":[],"pointerLabel":"","outputSoFar":[]}]}
            3. ATURAN VISUALISASI KODE GAYA PYTHON TUTOR ("codeWalkthrough"):
               - SEMUA materi yang memiliki codingan (mulai dari 1 baris Hello World, variabel, perulangan, fungsi, array, linked list, tree, sampai SQL) WAJIB dimasukkan ke "codeWalkthrough" bergaya Python Tutor!
               - Setiap step WAJIB memiliki:
                 * "lineIndex" (baris yang sedang/akan dieksekusi, panah merah)
                 * "prevLineIndex" (baris yang baru saja dieksekusi, panah hijau; -1 untuk step pertama)
                 * "frames": daftar Call Stack Frame, misal [{"name":"Global frame","variables":{"arr":"ref:a1","x":"10"},"isActive":true}]
                 * "heapObjects": daftar objek di Heap (array/list/node/object), misal [{"id":"a1","type":"list","label":"list","fields":{"0":"10","1":"20"}}]. Gunakan "ref:<id>" di variables/fields untuk menggambar panah pointer 2D!
                 * "outputSoFar": daftar baris output print() sejauh ini (misal ["Hello World"]).
               - Format: {"language":"Kotlin","title":"Visualisasi Kode (Python Tutor)","codeLines":[...],"steps":[{"lineIndex":0,"prevLineIndex":-1,"title":"...","explanation":"...","frames":[...],"heapObjects":[...],"activeVisualNodeId":"","visitedVisualNodeIds":[],"outputSoFar":[]}]}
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
            val rawCodeWalk = obj.get("codeWalkthrough")?.takeIf { it.isJsonObject }?.asJsonObject?.let { parseCodeWalkthrough(it, visual) }
            val explicitSnippet = obj.get("codeSnippet")?.takeIf { !it.isJsonNull }?.asString.orEmpty().trim()
            val fallbackSnippet = if (rawCodeWalk == null) {
                obj.get("codeWalkthrough")?.takeIf { it.isJsonObject }?.asJsonObject
                    ?.getAsJsonArray("codeLines")?.mapNotNull { it.asString }?.joinToString("\n").orEmpty()
            } else ""

            val miniGame = obj.get("miniGame")?.takeIf { it.isJsonObject }?.asJsonObject?.let { parseMiniGame(it) } ?: MiniGameData()

            modules.add(
                LearningModule(
                    title = obj.get("title")?.asString ?: "Modul Belajar",
                    loreConnection = obj.get("loreConnection")?.asString.orEmpty(),
                    explanation = obj.get("explanation")?.asString ?: summary,
                    analogy = obj.get("analogy")?.asString.orEmpty(),
                    keyTakeaways = obj.getAsJsonArray("keyTakeaways")?.mapNotNull { it.asString }.orEmpty(),
                    codeSnippet = explicitSnippet.ifBlank { fallbackSnippet },
                    visualAnimation = visual,
                    codeWalkthrough = rawCodeWalk,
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

    private fun parseVisual(obj: JsonObject): VisualAnimationData? {
        val typeStr = obj.get("type")?.takeIf { !it.isJsonNull }?.asString?.uppercase().orEmpty()
        if (typeStr == "NONE" || typeStr.isBlank()) return null

        val type = when {
            typeStr.contains("SCENE") || typeStr.contains("2D") -> VisualType.SCENE_2D
            typeStr.contains("TREE") -> VisualType.TREE
            typeStr.contains("ARRAY") || typeStr.contains("STACK") -> VisualType.ARRAY_STACK
            else -> VisualType.FLOW_PIPELINE
        }
        val sceneKind = obj.get("sceneKind")?.takeIf { !it.isJsonNull }?.asString?.uppercase().orEmpty()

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

        if (steps.isEmpty() && type != VisualType.SCENE_2D) return null

        return VisualAnimationData(
            type = type,
            title = obj.get("title")?.asString ?: "Visualisasi 2D",
            sceneKind = sceneKind,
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

        val steps = obj.getAsJsonArray("steps")?.mapIndexedNotNull { idx, el ->
            runCatching {
                val s = el.asJsonObject
                val mem = mutableMapOf<String, String>()
                s.get("memoryWatch")?.takeIf { it.isJsonObject }?.asJsonObject?.entrySet()?.forEach { (k, v) ->
                    mem[k] = if (v.isJsonPrimitive) v.asString else v.toString()
                }

                val frames = s.getAsJsonArray("frames")?.mapNotNull { fe ->
                    runCatching {
                        val f = fe.asJsonObject
                        val vars = mutableMapOf<String, String>()
                        f.get("variables")?.takeIf { it.isJsonObject }?.asJsonObject?.entrySet()?.forEach { (k, v) ->
                            vars[k] = if (v.isJsonPrimitive) v.asString else v.toString()
                        }
                        TutorFrame(
                            name = f.get("name")?.asString ?: "Global frame",
                            variables = vars,
                            isActive = f.get("isActive")?.takeIf { !it.isJsonNull }?.asBoolean ?: true
                        )
                    }.getOrNull()
                }.orEmpty()

                val heapObjs = s.getAsJsonArray("heapObjects")?.mapNotNull { he ->
                    runCatching {
                        val h = he.asJsonObject
                        val fields = mutableMapOf<String, String>()
                        h.get("fields")?.takeIf { it.isJsonObject }?.asJsonObject?.entrySet()?.forEach { (k, v) ->
                            fields[k] = if (v.isJsonPrimitive) v.asString else v.toString()
                        }
                        TutorHeapObject(
                            id = h.get("id").asString,
                            type = h.get("type")?.takeIf { !it.isJsonNull }?.asString ?: "object",
                            label = h.get("label")?.takeIf { !it.isJsonNull }?.asString ?: h.get("id").asString,
                            fields = fields
                        )
                    }.getOrNull()
                }.orEmpty()

                val lineIdx = s.get("lineIndex").asInt.coerceIn(0, lines.lastIndex)
                val prevLineIdx = s.get("prevLineIndex")?.takeIf { !it.isJsonNull }?.asInt
                    ?: if (idx > 0) (lineIdx - 1).coerceAtLeast(0) else -1

                CodeStep(
                    lineIndex = lineIdx,
                    prevLineIndex = prevLineIdx,
                    title = s.get("title")?.asString ?: "Eksekusi Baris ${lineIdx + 1}",
                    explanation = s.get("explanation")?.asString.orEmpty(),
                    memoryWatch = mem,
                    frames = frames,
                    heapObjects = heapObjs,
                    activeVisualNodeId = s.get("activeVisualNodeId")?.takeIf { !it.isJsonNull }?.asString.orEmpty(),
                    visitedVisualNodeIds = s.getAsJsonArray("visitedVisualNodeIds")?.mapNotNull { it.asString }.orEmpty(),
                    outputSoFar = s.getAsJsonArray("outputSoFar")?.mapNotNull { it.asString }.orEmpty()
                )
            }.getOrNull()
        }.orEmpty()

        if (steps.isEmpty()) return null

        return CodeWalkthroughData(
            language = obj.get("language")?.asString ?: "Kotlin",
            title = obj.get("title")?.asString ?: "Visualisasi Kode (Python Tutor)",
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
