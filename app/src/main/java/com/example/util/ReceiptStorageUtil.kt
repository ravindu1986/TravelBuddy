package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReceiptStorageUtil {

    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
        val file = File(receiptsDir, "receipt_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return file to uri
    }

    suspend fun normalizeCapturedPhoto(file: File): String? = withContext(Dispatchers.IO) {
        if (!file.exists() || file.length() <= 0L) {
            deleteReceiptFile(file.absolutePath)
            return@withContext null
        }
        try {
            val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext file.absolutePath
            val rotated = applyExifOrientation(raw, file.absolutePath)
            val scaled = scaleBitmapDown(rotated, maxDim = 1600)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            scaled.recycle()
            file.absolutePath
        } catch (_: Exception) {
            file.absolutePath
        }
    }

    suspend fun copyPickedImageToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")

                val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                } ?: return@withContext null

                val scaled = scaleBitmapDown(bitmap, maxDim = 1600)
                FileOutputStream(destFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
                }
                scaled.recycle()
                destFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        if (bitmap.width <= maxDim && bitmap.height <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, path: String): Bitmap {
        return try {
            val exif = ExifInterface(path)
            val orientation = exif.getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            val degrees = when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            if (degrees == 0f) return bitmap
            val matrix = Matrix().apply { postRotate(degrees) }
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
                if (it !== bitmap) bitmap.recycle()
            }
        } catch (_: Exception) {
            bitmap
        }
    }

    fun deleteReceiptFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
            // Ignore cleanup failure
        }
    }

    fun buildShareReceiptIntent(context: Context, path: String, expenseTitle: String): Intent? {
        val file = File(path)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Receipt — $expenseTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
