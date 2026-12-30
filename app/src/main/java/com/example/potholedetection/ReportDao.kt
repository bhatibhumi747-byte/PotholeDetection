package com.example.potholedetection

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportDao {

    @Insert
    suspend fun insertReport(report: ReportEntity): Long

    @Query("SELECT * FROM pothole_reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<ReportEntity>>

    @Query("SELECT COUNT(*) FROM pothole_reports")
    fun getReportCount(): Flow<Int>

    @Query("UPDATE pothole_reports SET isSynced = 1 WHERE id = :reportId")
    suspend fun markReportAsSynced(reportId: Int)
}
