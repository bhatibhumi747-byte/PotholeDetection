
package com.example.potholedetection

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pothole_reports")
data class ReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val confidence: Float,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long,
    val photoPath: String? = null,
    val notes: String = "",
    val status: String = "Pending",
    val isSynced: Boolean = false
)
