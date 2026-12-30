
package com.example.potholedetection

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object ReportImageStorage {

    fun saveImage(
        context: Context,
        bitmap: Bitmap
    ): String {

        val reportsDirectory = File(
            context.filesDir,
            "reports"
        )

        if (!reportsDirectory.exists()) {
            reportsDirectory.mkdirs()
        }

        val fileName = "pothole_${UUID.randomUUID()}.jpg"

        val imageFile = File(
            reportsDirectory,
            fileName
        )

        FileOutputStream(imageFile).use { output ->
            bitmap.compress(
                Bitmap.CompressFormat.JPEG,
                90,
                output
            )
        }

        return imageFile.absolutePath
    }
}
