package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object SelfieHelper {
    fun saveTechnicianSelfieBitmap(context: Context, bookingId: String, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "selfies").apply { mkdirs() }
        val file = File(dir, "${bookingId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return file.absolutePath
    }

    fun saveTechnicianDocBitmap(context: Context, docType: String, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "kyc_docs").apply { mkdirs() }
        val safeType = docType.filter { it.isLetterOrDigit() || it == '_' }.ifBlank { "doc" }
        val file = File(dir, "${safeType}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return file.absolutePath
    }

    suspend fun saveTechnicianDocUri(context: Context, docType: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                val maxSide = 1280
                val scaled = if (decoded.width > maxSide || decoded.height > maxSide) {
                    val ratio = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height)
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * ratio).toInt().coerceAtLeast(1),
                        (decoded.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    decoded
                }
                saveTechnicianDocBitmap(context, docType, scaled)
            }.getOrNull()
        }

    suspend fun loadSelfieImageBitmap(path: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists()) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }
}

