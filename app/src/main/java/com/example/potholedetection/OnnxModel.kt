
package com.example.potholedetection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
data class Detection(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val confidence: Float
)
class OnnxModel(context: Context) {

    private val environment = OrtEnvironment.getEnvironment()

    private val session: OrtSession

    init {
        val modelBytes = context.assets
            .open("best.onnx")
            .use { it.readBytes() }

        session = environment.createSession(modelBytes)
    }

    private fun calculateIoU(
        a: Detection,
        b: Detection
    ): Float {

        val x1 = maxOf(a.x1, b.x1)
        val y1 = maxOf(a.y1, b.y1)
        val x2 = minOf(a.x2, b.x2)
        val y2 = minOf(a.y2, b.y2)

        val intersectionWidth = maxOf(0f, x2 - x1)
        val intersectionHeight = maxOf(0f, y2 - y1)

        val intersection = intersectionWidth * intersectionHeight

        val areaA = (a.x2 - a.x1) * (a.y2 - a.y1)
        val areaB = (b.x2 - b.x1) * (b.y2 - b.y1)

        val union = areaA + areaB - intersection

        return if (union > 0f) {
            intersection / union
        } else {
            0f
        }
    }
    private fun applyNMS(
        detections: List<Detection>,
        threshold: Float = 0.45f
    ): List<Detection> {

        val sorted = detections.sortedByDescending {
            it.confidence
        }.toMutableList()

        val selected = mutableListOf<Detection>()

        while (sorted.isNotEmpty()) {

            val best = sorted.removeAt(0)
            selected.add(best)

            val iterator = sorted.iterator()

            while (iterator.hasNext()) {
                val candidate = iterator.next()

                if (calculateIoU(best, candidate) > threshold) {
                    iterator.remove()
                }
            }
        }

        return selected
    }
    fun detect(bitmap: Bitmap): List<Detection> {

        val size = 640

        // Resize image while preserving its aspect ratio
        val scale = minOf(
            size.toFloat() / bitmap.width,
            size.toFloat() / bitmap.height
        )

        val width = (bitmap.width * scale).toInt()
        val height = (bitmap.height * scale).toInt()

        val resized = Bitmap.createScaledBitmap(
            bitmap, width, height, true
        )

        // Add padding around the image
        val padded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(padded)
        canvas.drawColor(Color.rgb(114, 114, 114))

        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            resized,
            ((size - width) / 2).toFloat(),
            ((size - height) / 2).toFloat(),
            paint
        )

        // Convert RGB pixels to normalized NCHW input
        val pixels = IntArray(size * size)
        padded.getPixels(pixels, 0, size, 0, 0, size, size)

        val input = FloatArray(3 * size * size)

        for (i in pixels.indices) {
            input[i] = Color.red(pixels[i]) / 255f
            input[size * size + i] = Color.green(pixels[i]) / 255f
            input[2 * size * size + i] = Color.blue(pixels[i]) / 255f
        }

        val tensor = OnnxTensor.createTensor(
            environment,
            FloatBuffer.wrap(input),
            longArrayOf(1, 3, 640, 640)
        )

        tensor.use {
            session.run(mapOf("images" to tensor)).use { result ->

                val output = result[0].value as Array<Array<FloatArray>>

                val predictions = output[0]

                val detections = mutableListOf<Detection>()

                val scale = minOf(
                    640f / bitmap.width,
                    640f / bitmap.height
                )

                val padX = (640f - bitmap.width * scale) / 2f
                val padY = (640f - bitmap.height * scale) / 2f

                for (i in 0 until predictions[0].size) {

                    val confidence = predictions[4][i]

                    if (confidence > 0.25f) {

                        val centerX = predictions[0][i]
                        val centerY = predictions[1][i]
                        val boxWidth = predictions[2][i]
                        val boxHeight = predictions[3][i]

                        val x1 = ((centerX - boxWidth / 2f - padX) / scale)
                            .coerceIn(0f, bitmap.width.toFloat())

                        val y1 = ((centerY - boxHeight / 2f - padY) / scale)
                            .coerceIn(0f, bitmap.height.toFloat())

                        val x2 = ((centerX + boxWidth / 2f - padX) / scale)
                            .coerceIn(0f, bitmap.width.toFloat())

                        val y2 = ((centerY + boxHeight / 2f - padY) / scale)
                            .coerceIn(0f, bitmap.height.toFloat())

                        if (x2 > x1 && y2 > y1) {
                            detections.add(
                                Detection(x1, y1, x2, y2, confidence)
                            )
                        }
                    }
                }

                return applyNMS(detections)
            }
        }
    }
}
