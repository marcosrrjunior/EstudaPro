package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedPdfFile(
    val title: String,
    val originalName: String,
    val localFileName: String,
    val bytes: Long,
    val totalPages: Int
)

/**
 * Gerencia armazenamento interno privado de PDFs importados via Storage Access Framework
 * (zero permissão de armazenamento) e renderização segura via android.graphics.pdf.PdfRenderer.
 */
class PdfFileStore(context: Context) {
    private val appContext = context.applicationContext
    private val dir = File(appContext.filesDir, "pdfs").apply { mkdirs() }
    private val renderMutex = Mutex()

    suspend fun importFromUri(uri: Uri): Result<ImportedPdfFile> = withContext(Dispatchers.IO) {
        try {
            val originalName = queryDisplayName(uri) ?: "documento.pdf"
            val cleanTitle = originalName.removeSuffix(".pdf").removeSuffix(".PDF")
                .replace('_', ' ')
                .trim()
                .ifBlank { "Documento PDF" }
                .take(160)
            val localFileName = "pdf_${UUID.randomUUID().toString().replace("-", "").take(16)}.pdf"
            val destFile = File(dir, localFileName)

            val copiedBytes = appContext.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Não foi possível ler o arquivo selecionado."))

            val pageCount = ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount.coerceAtLeast(1) }
            }

            Result.success(
                ImportedPdfFile(
                    title = cleanTitle,
                    originalName = originalName.take(200),
                    localFileName = localFileName,
                    bytes = copiedBytes,
                    totalPages = pageCount
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getFile(localFileName: String): File = File(dir, localFileName)

    fun exists(localFileName: String): Boolean {
        val f = File(dir, localFileName)
        return f.exists() && f.length() > 0L
    }

    fun deleteFile(localFileName: String) {
        try {
            val f = File(dir, localFileName)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
            // Ignore local cleanup error
        }
    }

    suspend fun renderPage(
        localFileName: String,
        pageIndex: Int,
        targetWidthPx: Int = 1280
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            try {
                val file = getFile(localFileName)
                if (!file.exists()) {
                    return@withLock Result.failure(
                        IllegalStateException("Arquivo PDF não encontrado neste dispositivo.")
                    )
                }
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val safeIndex = pageIndex.coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        renderer.openPage(safeIndex).use { page ->
                            val scale = (targetWidthPx.toFloat() / page.width.coerceAtLeast(1))
                                .coerceIn(0.6f, 2.5f)
                            val width = (page.width * scale).toInt().coerceIn(300, 2000)
                            val height = (page.height * scale).toInt().coerceIn(300, 2800)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            Result.success(bitmap)
                        }
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else {
                        null
                    }
                }
        } catch (_: Exception) {
            null
        }
    }
}
