package com.etqwfd.promptgenerator.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File

object ImageUtils {

    fun createCameraUri(context: Context): Uri {
        val directory = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File.createTempFile("IMG_", ".jpg", directory)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun deleteTemp(context: Context, uri: Uri) {
        runCatching {
            val name = uri.lastPathSegment ?: return
            File(File(context.cacheDir, "camera"), name).takeIf { it.exists() }?.delete()
        }
    }

    fun loadPreview(context: Context, uri: Uri, maxSize: Int = 1400): Bitmap? {
        return runCatching { decode(context, uri, maxSize) }.getOrNull()
    }

    fun encodeBase64(context: Context, uri: Uri, maxSize: Int = 1280): String? {
        return runCatching {
            val bitmap = decode(context, uri, maxSize) ?: return null
            val stream = ByteArrayOutputStream(512 * 1024)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, stream)
            val bytes = stream.toByteArray()
            bitmap.recycle()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decode(context: Context, uri: Uri, maxSize: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxSize * 2 || bounds.outHeight / sampleSize > maxSize * 2) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        var result = if (orientation != ExifInterface.ORIENTATION_NORMAL) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
        if (result !== decoded) decoded.recycle()

        val longest = maxOf(result.width, result.height)
        if (longest > maxSize) {
            val scale = maxSize.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                result,
                (result.width * scale).toInt().coerceAtLeast(1),
                (result.height * scale).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== result) result.recycle()
            result = scaled
        }
        return result
    }

    fun clearCache(context: Context) {
        runCatching {
            context.cacheDir.listFiles()?.forEach { child ->
                if (child.isDirectory) child.deleteRecursively() else child.delete()
            }
        }
    }
}
