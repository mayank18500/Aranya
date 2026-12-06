package com.example.aranya.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.example.aranya.data.model.ChatAttachment
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

internal class AssistantAttachmentProcessor(private val context: Context) {
    private val attachmentDir = File(context.cacheDir, "assistant").apply { mkdirs() }

    suspend fun prepareImage(attachment: ChatAttachment): File = withContext(Dispatchers.IO) {
        val uri = attachment.uri.toUri()
        val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > 1280) {
                        val scale = 1280f / maxDim
                        decoder.setTargetSize(
                            (info.size.width * scale).toInt().coerceAtLeast(1),
                            (info.size.height * scale).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } catch (e: Exception) {
                android.util.Log.e("AssistantAttachment", "Failed to decode image $uri", e)
                throw IllegalArgumentException("This image could not be opened or its format is unsupported.")
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val opened = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
                true
            } ?: false
            if (!opened) throw IllegalArgumentException("This image could not be opened.")
            if ((bounds.outWidth <= 0) || (bounds.outHeight <= 0)) {
                throw IllegalArgumentException("This image is invalid or unsupported.")
            }
            var sampleSize = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > 1280) sampleSize *= 2
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?: throw IllegalArgumentException("This image could not be decoded.")
        }
        try {
            val file = File.createTempFile("vision_", ".jpg", attachmentDir)
            FileOutputStream(file).use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)) throw IllegalArgumentException("This image could not be prepared.")
            }
            file
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun extractRelevantDocumentText(attachment: ChatAttachment, question: String): String = withContext(Dispatchers.IO) {
        val source = attachment.uri.toUri()
        val file = File.createTempFile("document_", safeExtension(attachment.displayName), attachmentDir)
        try {
            context.contentResolver.openInputStream(source)?.use { input -> copyBounded(input, file, MAX_DOCUMENT_BYTES) }
                ?: throw IllegalArgumentException("This document could not be opened.")
            val ext = attachment.displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val chunks = when {
                ext == "txt" || attachment.mimeType == "text/plain" -> readTextChunks(file)
                ext == "pdf" || attachment.mimeType == "application/pdf" -> readPdfChunks(file)
                else -> throw IllegalArgumentException("Only PDF and TXT documents are supported.")
            }
            if (chunks.isEmpty()) throw IllegalArgumentException("No readable text was found. Scanned or image-only PDFs need offline OCR, which is not enabled yet.")
            val ranked = chunks.mapIndexed { index, text -> index to score(text, question) }
                .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
                .take(MAX_RETRIEVED_CHUNKS)
                .sortedBy { it.first }
            ranked.joinToString("\n\n") { (index, _) -> "[Document section ${index + 1}]\n${chunks[index]}" }
        } finally {
            file.delete()
        }
    }

    private fun readTextChunks(file: File): List<String> {
        val chunks = mutableListOf<String>()
        val buffer = StringBuilder(CHUNK_CHARS)
        file.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                if (buffer.length + line.length > CHUNK_CHARS && buffer.isNotEmpty()) {
                    chunks += buffer.toString()
                    val overlap = buffer.takeLast(OVERLAP_CHARS)
                    buffer.clear().append(overlap).append('\n')
                }
                buffer.append(line).append('\n')
            }
        }
        if (buffer.isNotBlank()) chunks += buffer.toString()
        return chunks
    }

    private fun readPdfChunks(file: File): List<String> {
        PDFBoxResourceLoader.init(context)
        val pdfTemp = File(attachmentDir, "pdf-work").apply { mkdirs() }
        val memory = MemoryUsageSetting.setupMixed(8L * 1024 * 1024, 64L * 1024 * 1024).setTempDir(pdfTemp)
        PDDocument.load(file, memory).use { document ->
            val chunks = mutableListOf<String>()
            var extractedChars = 0
            val stripper = PDFTextStripper()
            val totalPages = minOf(document.numberOfPages, MAX_PDF_PAGES)
            for (page in 1..totalPages) {
                stripper.startPage = page
                stripper.endPage = page
                val pageText = stripper.getText(document)
                extractedChars += pageText.length
                if (extractedChars > MAX_PDF_TEXT_CHARS) break
                var start = 0
                while (start < pageText.length) {
                    val end = minOf(start + CHUNK_CHARS, pageText.length)
                    pageText.substring(start, end).trim().takeIf(String::isNotBlank)?.let(chunks::add)
                    if (end == pageText.length) break
                    start = end - OVERLAP_CHARS
                }
            }
            if (document.numberOfPages > MAX_PDF_PAGES || extractedChars > MAX_PDF_TEXT_CHARS) {
                chunks += "Only the first pages within the on-device processing limit were searched."
            }
            return chunks
        }
    }

    private fun score(chunk: String, question: String): Int {
        val words = question.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.length > 2 }.toSet()
        val text = chunk.lowercase(Locale.ROOT)
        return words.sumOf { word -> if (text.contains(word)) 1 else 0 }
    }

    private fun copyBounded(input: InputStream, target: File, maxBytes: Long) {
        input.use { source -> FileOutputStream(target).use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxBytes) throw IllegalArgumentException("This document is larger than the 25 MB on-device limit.")
                output.write(buffer, 0, count)
            }
        } }
    }

    private fun safeExtension(name: String) = "." + name.substringAfterLast('.', "bin").take(8).filter(Char::isLetterOrDigit)

    private companion object {
        const val MAX_DOCUMENT_BYTES = 25L * 1024 * 1024
        const val MAX_PDF_PAGES = 120
        const val MAX_PDF_TEXT_CHARS = 250_000
        const val CHUNK_CHARS = 1600
        const val OVERLAP_CHARS = 200
        const val MAX_RETRIEVED_CHUNKS = 3
    }
}

internal fun Context.displayName(uri: Uri): String {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) return cursor.getString(index)
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/') ?: "Attachment"
}
