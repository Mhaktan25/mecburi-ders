package com.mecburiders.domain

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.pdmodel.PDDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class PdfMetadata(
    val displayName: String,
    val totalPages: Int
)

class PdfPageExtractor(private val context: Context) {

    suspend fun inspectPdf(uri: Uri): PdfMetadata = withContext(Dispatchers.IO) {
        val name = queryFileName(uri) ?: "ders_notu.pdf"
        val totalPages = context.contentResolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { doc -> doc.numberOfPages }
        } ?: 1
        PdfMetadata(displayName = name, totalPages = totalPages.coerceAtLeast(1))
    }

    suspend fun extractPageRangeBytes(
        uri: Uri,
        startPage: Int,
        endPage: Int
    ): ByteArray = withContext(Dispatchers.IO) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("PDF dosyası açılamadı. Dosya taşınmış veya silinmiş olabilir.")

        input.use { stream ->
            PDDocument.load(stream).use { sourceDoc ->
                val maxPage = sourceDoc.numberOfPages.coerceAtLeast(1)
                val safeStart = startPage.coerceIn(1, maxPage)
                val safeEnd = endPage.coerceIn(safeStart, maxPage)

                PDDocument().use { targetDoc ->
                    for (pageNum in safeStart..safeEnd) {
                        val page = sourceDoc.getPage(pageNum - 1)
                        targetDoc.importPage(page)
                    }
                    val out = ByteArrayOutputStream()
                    targetDoc.save(out)
                    out.toByteArray()
                }
            }
        }
    }

    private fun queryFileName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
