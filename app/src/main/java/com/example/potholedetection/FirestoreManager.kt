
package com.example.potholedetection

import com.google.firebase.firestore.FirebaseFirestore

object FirestoreManager {

    private val db = FirebaseFirestore.getInstance()

    fun uploadReport(
        report: ReportEntity,
        onResult: (Boolean, String?) -> Unit
    ) {
        val userId = FirebaseAuthManager.getCurrentUserId()

        if (userId == null) {
            onResult(false, "Please sign in first.")
            return
        }

        val reportData = hashMapOf(
            "reportId" to report.id,
            "confidence" to report.confidence,
            "latitude" to report.latitude,
            "longitude" to report.longitude,
            "timestamp" to report.timestamp,
            "notes" to report.notes,
            "status" to report.status
        )

        db.collection("users")
            .document(userId)
            .collection("reports")
            .document(report.id.toString())
            .set(reportData)
            .addOnSuccessListener {
                onResult(true, "Report uploaded successfully.")
            }
            .addOnFailureListener { exception ->
                onResult(false, exception.localizedMessage)
            }
    }
}
