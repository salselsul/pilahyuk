package com.example.pilahyuk

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WasteClassifier(context: Context) {

    private val interpreter: Interpreter
    private val labels: List<String>

    init {
        val modelBuffer = loadModelFile(context)
        interpreter = Interpreter(modelBuffer)

        labels = context.assets.open("labels.txt")
            .bufferedReader()
            .readLines()
            .map { it.trim().substringAfter(" ").trim() }
            .filter { it.isNotEmpty() }
    }

    data class Prediction(
        val label: String,
        val confidence: Float
    )

    fun classify(bitmap: Bitmap): Prediction {
        val inputShape = interpreter.getInputTensor(0).shape()

        val height = inputShape[1]
        val width = inputShape[2]

        val resizedBitmap = Bitmap.createScaledBitmap(
            bitmap,
            width,
            height,
            true
        )

        val inputBuffer = ByteBuffer.allocateDirect(
            4 * width * height * 3
        ).order(ByteOrder.nativeOrder())

        inputBuffer.rewind()

        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = resizedBitmap.getPixel(x, y)

                val red = ((pixel shr 16) and 0xFF)
                val green = ((pixel shr 8) and 0xFF)
                val blue = (pixel and 0xFF)

                inputBuffer.putFloat(red / 127.5f - 1f)
                inputBuffer.putFloat(green / 127.5f - 1f)
                inputBuffer.putFloat(blue / 127.5f - 1f)
            }
        }

        inputBuffer.rewind()

        val output = Array(1) {
            FloatArray(labels.size)
        }

        interpreter.run(inputBuffer, output)

        val probabilities = output[0]
        val maxIndex = probabilities.indices.maxBy { probabilities[it] }

        return Prediction(
            label = labels[maxIndex],
            confidence = probabilities[maxIndex]
        )
    }

    private fun loadModelFile(context: Context): ByteBuffer {
        val fileDescriptor = context.assets.openFd("model_unquant.tflite")
        val inputStream = fileDescriptor.createInputStream()
        val fileChannel = inputStream.channel

        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength

        return fileChannel.map(
            java.nio.channels.FileChannel.MapMode.READ_ONLY,
            startOffset,
            declaredLength
        )
    }

    fun close() {
        interpreter.close()
    }
}
