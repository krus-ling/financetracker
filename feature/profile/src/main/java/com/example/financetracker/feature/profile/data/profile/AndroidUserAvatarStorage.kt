package com.example.financetracker.feature.profile.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.core.net.toUri
import com.example.financetracker.feature.profile.domain.profile.UserAvatarStorage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class AndroidUserAvatarStorage(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : UserAvatarStorage {
    override suspend fun saveAvatarFromUri(sourceUri: String): String = withContext(ioDispatcher) {
        val source = ImageDecoder.createSource(context.contentResolver, sourceUri.toUri())
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val minSide = minOf(info.size.width, info.size.height)
            if (minSide > TARGET_AVATAR_PX) {
                val scale = TARGET_AVATAR_PX.toFloat() / minSide
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }
        val squared = centerCropSquare(decoded)
        try {
            val avatarsDir = File(context.filesDir, AVATARS_DIR).apply { mkdirs() }
            val outFile = File(avatarsDir, "avatar_${System.currentTimeMillis()}.jpg")
            outFile.outputStream().use { out ->
                if (!squared.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)) {
                    throw IOException("Failed to compress avatar bitmap")
                }
            }
            outFile.absolutePath
        } finally {
            if (squared !== decoded) squared.recycle()
            decoded.recycle()
        }
    }

    override suspend fun deleteAvatarFile(path: String?) {
        if (path.isNullOrBlank()) return
        withContext(ioDispatcher) {
            val avatarsDir = File(context.filesDir, AVATARS_DIR).canonicalFile
            val target = File(path).canonicalFile
            if (target.path.startsWith(avatarsDir.path + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }

    private fun centerCropSquare(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        if (src.width == src.height) return src
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        return Bitmap.createBitmap(src, left, top, side, side)
    }

    private companion object {
        const val AVATARS_DIR = "avatars"
        const val TARGET_AVATAR_PX = 512
        const val JPEG_QUALITY = 88
    }
}