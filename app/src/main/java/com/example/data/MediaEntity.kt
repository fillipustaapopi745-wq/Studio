package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_records")
data class MediaEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uriString: String,
    val mediaType: String, // "PHOTO" or "VIDEO"
    val timestamp: Long = System.currentTimeMillis(),
    val effectId: String = "none",
    val effectName: String = "True Tone",
    val iso: String = "AUTO",
    val evBias: Int = 0,
    val whiteBalance: String = "Auto",
    val durationSec: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val resolution: String = "1920x1080",
    val facesCount: Int = 0
)
