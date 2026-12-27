package com.studyquest.app.parser

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.studyquest.app.model.DocumentSection
import com.studyquest.app.model.MaterialType
import com.studyquest.app.model.ParsedDocument
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler

object DocumentParser {

    @Volatile
    private var pdfBoxInitialized = false

    fun parseUri(context: Context, uri: Uri): Result<ParsedDocument> = runCatching {
        val fileName = resolveFileName(context, uri)
        val type = MaterialType.fromFileName(fileName)
        val cleanTitle = fileName.substringBeforeLast('.').replace('_', ' ').replace('-', ' ').trim()
            .ifBlank { "Materi Kuliah" }

        context.contentResolver.openInputStream(uri)?.use { stream ->
            when (type) {
                MaterialType.PDF -> parsePdfStream(context, stream, cleanTitle)
                MaterialType.PPTX -> parsePptxStream(stream, cleanTitle)
                MaterialType.DOCX -> parseDocxStream(stream, cleanTitle)
                MaterialType.PPT, MaterialType.DOC -> parseLegacyBinaryStream(stream, cleanTitle, type)
                MaterialType.TXT -> parsePlainTextStream(stream, cleanTitle)
            }
        } ?: error("Tidak dapat membuka file yang dipilih.")
    }

    fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                val name = cursor.getString(nameIdx)
                if (!name.isNullOrBlank()) return name
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "materi_kuliah.txt"
    }

    private fun parsePdfStream(context: Context, inputStream: InputStream, title: String): ParsedDocument {
        if (!pdfBoxInitialized) {
            PDFBoxResourceLoader.init(context.applicationContext)
            pdfBoxInitialized = true
        }
        PDDocument.load(inputStream).use { document ->
            val totalPages = document.numberOfPages.coerceAtLeast(1)
            val stripper = PDFTextStripper()
            val sections = mutableListOf<DocumentSection>()

            for (page in 1..totalPages) {
                stripper.startPage = page
                stripper.endPage = page
                val raw = normalizeWhitespace(stripper.getText(document))
                if (raw.length >= 25) {
                    val firstLine = raw.lineSequence().firstOrNull { it.length in 4..80 }
                        ?: "Halaman $page"
                    sections.add(
                        DocumentSection(
                            title = firstLine,
                            content = raw,
                            pageOrSlideNumber = page
                        )
                    )
                }
            }

            if (sections.isEmpty()) {
                error("PDF tidak mengandung teks yang bisa dibaca (kemungkinan hasil scan gambar).")
            }

            return ParsedDocument(
                title = title,
                type = MaterialType.PDF,
                sections = sections,
                totalUnits = totalPages
            )
        }
    }

    fun parsePptxStream(inputStream: InputStream, title: String): ParsedDocument {
        val slideRegex = Regex("^ppt/slides/slide(\\d+)\\.xml$")
        val slides = mutableListOf<Pair<Int, String>>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val match = slideRegex.matchEntire(entry.name)
                if (match != null) {
                    val slideNum = match.groupValues[1].toIntOrNull() ?: 0
                    val xmlBytes = readEntryBytes(zis)
                    val text = extractXmlTextByTag(xmlBytes, textTag = "t", paragraphTag = "p")
                    if (text.isNotBlank()) {
                        slides.add(slideNum to text)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val sorted = slides.sortedBy { it.first }
        if (sorted.isEmpty()) {
            error("File PPTX tidak memiliki teks slide yang dapat dibaca.")
        }

        val sections = sorted.map { (num, text) ->
            val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
            val heading = lines.firstOrNull()?.take(80) ?: "Slide $num"
            DocumentSection(
                title = heading,
                content = lines.joinToString("\n"),
                pageOrSlideNumber = num
            )
        }

        return ParsedDocument(
            title = title,
            type = MaterialType.PPTX,
            sections = sections,
            totalUnits = sections.size
        )
    }

    fun parseDocxStream(inputStream: InputStream, title: String): ParsedDocument {
        var documentXml: ByteArray? = null

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    documentXml = readEntryBytes(zis)
                    break
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val xmlBytes = documentXml ?: error("File DOCX tidak valid (word/document.xml tidak ditemukan).")
        val fullText = extractXmlTextByTag(xmlBytes, textTag = "t", paragraphTag = "p")
        if (fullText.isBlank()) {
            error("File DOCX tidak memiliki teks yang dapat dibaca.")
        }

        val sections = chunkTextIntoSections(fullText, unitLabel = "Bagian")
        return ParsedDocument(
            title = title,
            type = MaterialType.DOCX,
            sections = sections,
            totalUnits = sections.size
        )
    }

    fun parseLegacyBinaryStream(
        inputStream: InputStream,
        title: String,
        type: MaterialType
    ): ParsedDocument {
        val bytes = inputStream.readBytes()
        val utf16Runs = extractUtf16LeReadableRuns(bytes)
        val asciiRuns = extractAsciiReadableRuns(bytes)
        val combined = if (utf16Runs.length >= asciiRuns.length) utf16Runs else asciiRuns

        val cleaned = normalizeWhitespace(combined)
        if (cleaned.length < 40) {
            error("Format ${type.label} lama terenkripsi atau tidak memiliki teks terbaca. Coba simpan ulang ke .docx / .pptx / .pdf.")
        }

        val sections = chunkTextIntoSections(cleaned, unitLabel = "Bagian")
        return ParsedDocument(
            title = title,
            type = type,
            sections = sections,
            totalUnits = sections.size
        )
    }

    fun parsePlainTextStream(inputStream: InputStream, title: String): ParsedDocument {
        val raw = inputStream.bufferedReader(StandardCharsets.UTF_8).readText()
        val cleaned = normalizeWhitespace(raw)
        if (cleaned.isBlank()) {
            error("File teks kosong.")
        }
        val sections = chunkTextIntoSections(cleaned, unitLabel = "Bagian")
        return ParsedDocument(
            title = title,
            type = MaterialType.TXT,
            sections = sections,
            totalUnits = sections.size
        )
    }

    private fun extractXmlTextByTag(xmlBytes: ByteArray, textTag: String, paragraphTag: String): String {
        val factory = SAXParserFactory.newInstance().apply { isNamespaceAware = true }
        val saxParser = factory.newSAXParser()

        val result = StringBuilder()
        val currentParagraph = StringBuilder()
        var inTextTag = false

        val handler = object : DefaultHandler() {
            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName.orEmpty()).substringAfter(':')
                if (tag == textTag) {
                    inTextTag = true
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (inTextTag) {
                    currentParagraph.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName.orEmpty()).substringAfter(':')
                if (tag == textTag) {
                    inTextTag = false
                } else if (tag == paragraphTag) {
                    val line = currentParagraph.toString().trim()
                    if (line.isNotEmpty()) {
                        result.appendLine(line)
                    }
                    currentParagraph.clear()
                }
            }
        }

        saxParser.parse(xmlBytes.inputStream(), handler)

        val leftover = currentParagraph.toString().trim()
        if (leftover.isNotEmpty()) {
            result.appendLine(leftover)
        }
        return normalizeWhitespace(result.toString())
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun extractAsciiReadableRuns(bytes: ByteArray): String {
        val sb = StringBuilder()
        val run = StringBuilder()
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 32..126 || c == 10 || c == 13 || c == 9) {
                run.append(c.toChar())
            } else {
                if (run.length >= 12) {
                    sb.appendLine(run.toString().trim())
                }
                run.clear()
            }
        }
        if (run.length >= 12) sb.appendLine(run.toString().trim())
        return sb.toString()
    }

    private fun extractUtf16LeReadableRuns(bytes: ByteArray): String {
        val sb = StringBuilder()
        val run = StringBuilder()
        var i = 0
        while (i + 1 < bytes.size) {
            val ch = ((bytes[i + 1].toInt() and 0xFF) shl 8) or (bytes[i].toInt() and 0xFF)
            if (ch in 32..126 || ch == 10 || ch == 13) {
                run.append(ch.toChar())
            } else {
                if (run.length >= 12) {
                    sb.appendLine(run.toString().trim())
                }
                run.clear()
            }
            i += 2
        }
        if (run.length >= 12) sb.appendLine(run.toString().trim())
        return sb.toString()
    }

    internal fun chunkTextIntoSections(text: String, unitLabel: String): List<DocumentSection> {
        val paragraphs = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (paragraphs.isEmpty()) return emptyList()

        val sections = mutableListOf<DocumentSection>()
        val currentChunk = mutableListOf<String>()
        var currentChars = 0
        var sectionIdx = 1

        for (para in paragraphs) {
            val looksLikeHeading = para.length in 5..65 &&
                !para.endsWith(".") &&
                (para.startsWith("Bab ", ignoreCase = true) ||
                    para.startsWith("Chapter ", ignoreCase = true) ||
                    para.startsWith("#") ||
                    Regex("^\\d+(\\.\\d+)*\\s+\\S+").containsMatchIn(para))

            if ((looksLikeHeading && currentChars > 180) || currentChars > 650) {
                sections.add(buildSection(currentChunk, sectionIdx++, unitLabel))
                currentChunk.clear()
                currentChars = 0
            }
            currentChunk.add(para.removePrefix("#").trim())
            currentChars += para.length
        }

        if (currentChunk.isNotEmpty()) {
            sections.add(buildSection(currentChunk, sectionIdx, unitLabel))
        }

        return sections
    }

    private fun buildSection(lines: List<String>, index: Int, unitLabel: String): DocumentSection {
        val heading = lines.firstOrNull()?.take(75) ?: "$unitLabel $index"
        return DocumentSection(
            title = heading,
            content = lines.joinToString("\n"),
            pageOrSlideNumber = index
        )
    }

    private fun normalizeWhitespace(raw: String): String {
        return raw
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lines()
            .map { it.replace(Regex("[ \\t]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }
}
