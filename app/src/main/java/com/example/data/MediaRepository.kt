package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MediaRepository(private val context: Context) {
    private val database = AppDatabase.getDatabase(context)
    private val mediaDao = database.mediaDao()

    val allMedia: Flow<List<MediaEntity>> = mediaDao.getAllMedia()

    suspend fun saveCapturedPhoto(
        bitmap: Bitmap,
        effectId: String,
        effectName: String,
        iso: String,
        ev: Int,
        wb: String,
        facesCount: Int
    ): MediaEntity = withContext(Dispatchers.IO) {
        val filename = "AuraCam_${System.currentTimeMillis()}.jpg"
        val outputDir = File(context.filesDir, "captures").apply { mkdirs() }
        val file = File(outputDir, filename)

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }

        val entity = MediaEntity(
            uriString = Uri.fromFile(file).toString(),
            mediaType = "PHOTO",
            timestamp = System.currentTimeMillis(),
            effectId = effectId,
            effectName = effectName,
            iso = iso,
            evBias = ev,
            whiteBalance = wb,
            fileSizeBytes = file.length(),
            resolution = "${bitmap.width}x${bitmap.height}",
            facesCount = facesCount
        )

        val id = mediaDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun saveRecordedVideo(
        file: File,
        effectId: String,
        effectName: String,
        durationSec: Long,
        resolution: String
    ): MediaEntity = withContext(Dispatchers.IO) {
        val entity = MediaEntity(
            uriString = Uri.fromFile(file).toString(),
            mediaType = "VIDEO",
            timestamp = System.currentTimeMillis(),
            effectId = effectId,
            effectName = effectName,
            durationSec = durationSec,
            fileSizeBytes = file.length(),
            resolution = resolution
        )
        val id = mediaDao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun deleteMedia(entity: MediaEntity) = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(entity.uriString)
            if (uri.scheme == "file") {
                val f = File(uri.path ?: "")
                if (f.exists()) f.delete()
            }
        } catch (_: Exception) {}
        mediaDao.delete(entity)
    }
}
