package com.studyquest.app

import com.studyquest.app.ai.GeminiAiService
import com.studyquest.app.engine.DemoMaterials
import com.studyquest.app.engine.QuestGenerator
import com.studyquest.app.model.DocumentSection
import com.studyquest.app.model.HeroProfile
import com.studyquest.app.model.MaterialType
import com.studyquest.app.model.VisualType
import com.studyquest.app.parser.DocumentParser
import com.studyquest.app.updater.AppUpdateChecker
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyQuestEngineTest {

    @Test
    fun heroLevelingAndTitlesProgressCorrectly() {
        val novice = HeroProfile(totalXp = 0)
        assertEquals(1, novice.level)
        assertEquals("Novice Scholar", novice.heroTitle)

        val seeker = HeroProfile(totalXp = 260)
        assertEquals(3, seeker.level)
        assertEquals("Lore Seeker", seeker.heroTitle)
    }

    @Test
    fun demoAlgoritmaDungeonHasLinkedFloorsLiveTreeAndCodeWalkthrough() {
        val dungeon = DemoMaterials.demoAlgoritmaDungeon()
        assertEquals(2, dungeon.floors.size)

        val bstFloor = dungeon.floors[1]
        val bstModule = bstFloor.modules.first()
        assertNotNull(bstModule.visualAnimation)
        assertEquals(VisualType.TREE, bstModule.visualAnimation?.type)
        assertNotNull(bstModule.codeWalkthrough)
        assertTrue(bstModule.codeWalkthrough!!.steps.size >= 8)
    }

    @Test
    fun offlineFloorGeneratorRespectsSelectedTopicsAndBuildsModules() {
        val sections = listOf(
            DocumentSection(
                title = "Binary Search Tree",
                pageOrSlideNumber = 1,
                content = "Binary Search Tree adalah struktur pohon di mana anak kiri lebih kecil dari root dan anak kanan lebih besar."
            )
        )
        val floor = QuestGenerator.generateOfflineFloor(
            courseName = "Algoritma & Struktur Data",
            floorNumber = 2,
            fileTitle = "Pertemuan 2: BST",
            fileName = "bst.pdf",
            materialType = MaterialType.PDF,
            selectedSections = sections,
            previousFloorSummary = "Stack dan Queue"
        )
        assertEquals(2, floor.floorNumber)
        assertEquals(1, floor.selectedTopicsCount)
        assertTrue(floor.loreConnection.contains("Stack dan Queue"))
        assertTrue(floor.modules.isNotEmpty())
        assertEquals(VisualType.TREE, floor.modules.first().visualAnimation?.type)
    }

    @Test
    fun geminiJsonParserParsesStructuredFloorCleanly() {
        val sampleJson = """
            {
              "summary": "Ringkasan Binary Tree",
              "loreConnection": "Nyambung dari Stack di Floor 1",
              "modules": [
                {
                  "title": "Modul Tree",
                  "loreConnection": "Lanjutan rekursi",
                  "explanation": "Tree adalah struktur hierarkis.",
                  "analogy": "Seperti silsilah keluarga.",
                  "keyTakeaways": ["Root di atas", "Leaf di bawah"],
                  "visualAnimation": {
                    "type": "TREE",
                    "title": "BST",
                    "nodes": [
                      {"id": "10", "label": "10", "subLabel": "Root", "parentId": null, "side": ""},
                      {"id": "5", "label": "5", "subLabel": "Kiri", "parentId": "10", "side": "L"}
                    ],
                    "steps": [
                      {"title": "Start", "caption": "Mulai dari 10", "activeNodeId": "10", "visitedNodeIds": [], "pointerLabel": "root", "outputSoFar": []}
                    ]
                  },
                  "codeWalkthrough": {
                    "language": "Kotlin",
                    "title": "Inorder Node",
                    "codeLines": [
                      "fun inorder(n: Node?) {",
                      "  if (n == null) return",
                      "  inorder(n.left)",
                      "  print(n.value)",
                      "  inorder(n.right)",
                      "}"
                    ],
                    "steps": [
                      {"lineIndex": 1, "title": "Base case", "explanation": "Cek null", "memoryWatch": {"n": "10"}, "activeVisualNodeId": "10", "visitedVisualNodeIds": [], "outputSoFar": []},
                      {"lineIndex": 2, "title": "Kiri", "explanation": "Turun kiri", "memoryWatch": {"n": "5"}, "activeVisualNodeId": "5", "visitedVisualNodeIds": [], "outputSoFar": []},
                      {"lineIndex": 3, "title": "Cetak", "explanation": "Mencetak nilai node", "memoryWatch": {"n": "10"}, "activeVisualNodeId": "10", "visitedVisualNodeIds": ["10"], "outputSoFar": ["10"]}
                    ]
                  },
                  "miniGame": {
                    "type": "MYTH_VS_FACT",
                    "instruction": "Pilih Fakta atau Mitos",
                    "mythStatements": [
                      {"statement": "Root adalah simpul paling atas.", "isFact": true, "explanation": "Benar."}
                    ]
                  }
                }
              ],
              "miniBossQuestions": [
                {"question": "Apa itu Root?", "options": ["Akar", "Daun", "Cabang", "Array"], "correctIndex": 0, "explanation": "Root adalah simpul paling atas."}
              ],
              "flashcards": [
                {"front": "Root?", "back": "Simpul paling atas"}
              ]
            }
        """.trimIndent()

        val floor = GeminiAiService.parseFloorJson(sampleJson, 1, "Tree", "tree.pdf", MaterialType.PDF, 1)
        assertTrue(floor.generatedByAi)
        assertEquals(1, floor.modules.size)
        assertEquals(VisualType.TREE, floor.modules[0].visualAnimation?.type)
        assertEquals(6, floor.modules[0].codeWalkthrough?.codeLines?.size)
        assertEquals("10", floor.modules[0].codeWalkthrough?.steps?.first()?.activeVisualNodeId)
    }

    @Test
    fun updateCheckerSemVerComparisonWorks() {
        assertTrue(AppUpdateChecker.isNewerVersion("2.1.0", "2.0.0"))
        assertTrue(AppUpdateChecker.isNewerVersion("2.0.1", "2.0.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("2.0.0", "2.0.0"))
        assertFalse(AppUpdateChecker.isNewerVersion("1.9.9", "2.0.0"))
    }

    @Test
    fun parseDocxAndPptxStreamsExtractText() {
        val docxXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>Primary Key adalah atribut unik dalam tabel database.</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()
        val docx = DocumentParser.parseDocxStream(
            ByteArrayInputStream(buildZipBytes(mapOf("word/document.xml" to docxXml))),
            "Basis Data"
        )
        assertTrue(docx.sections.first().content.contains("Primary Key adalah atribut unik"))

        val pptxXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <p:sld xmlns:p="http://schemas.openxmlformats.org/presentationml/2006/main"
                   xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
              <p:cSld><p:spTree><p:sp><p:txBody>
                <a:p><a:r><a:t>TCP adalah protokol koneksi andal.</a:t></a:r></a:p>
              </p:txBody></p:sp></p:spTree></p:cSld>
            </p:sld>
        """.trimIndent()
        val pptx = DocumentParser.parsePptxStream(
            ByteArrayInputStream(buildZipBytes(mapOf("ppt/slides/slide1.xml" to pptxXml))),
            "Jaringan"
        )
        assertTrue(pptx.sections.first().content.contains("TCP adalah protokol"))
    }

    private fun buildZipBytes(entries: Map<String, String>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            entries.forEach { (name, content) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }
}
