package edu.ums.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * 100% free local storage handler using Android app internal storage (`filesDir`).
 * Replaces Firebase Storage so the app remains fully usable on the Firebase Spark Plan
 * with zero billing or credit card requirements.
 */
object LocalFileStorage {

    private const val AVATARS_DIR = "avatars"
    private const val DOCUMENTS_DIR = "documents"
    private const val MAX_AVATAR_PX = 512

    fun saveAvatar(context: Context, uid: String, sourceUri: Uri): File {
        val dir = File(context.filesDir, AVATARS_DIR).apply { mkdirs() }
        val target = File(dir, "avatar_$uid.jpg")

        val input = context.contentResolver.openInputStream(sourceUri)
            ?: throw IllegalStateException("Could not open selected image.")
        val decoded = input.use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("Selected file is not a valid image.")

        val scaled = scaleDown(decoded, MAX_AVATAR_PX)
        FileOutputStream(target).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        if (scaled !== decoded) {
            decoded.recycle()
        }
        scaled.recycle()
        return target
    }

    fun getAvatarFile(context: Context, uid: String): File? {
        val file = File(File(context.filesDir, AVATARS_DIR), "avatar_$uid.jpg")
        return if (file.exists() && file.length() > 0L) file else null
    }

    fun deleteAvatar(context: Context, uid: String): Boolean {
        val file = File(File(context.filesDir, AVATARS_DIR), "avatar_$uid.jpg")
        return if (file.exists()) file.delete() else false
    }

    fun loadAvatarBitmap(context: Context, uid: String): Bitmap? {
        val file = getAvatarFile(context, uid) ?: return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    fun getDocumentsDir(context: Context): File =
        File(context.filesDir, DOCUMENTS_DIR).apply { mkdirs() }

    private fun scaleDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (ratio > 1f) {
            newWidth = maxDimension
            newHeight = (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
