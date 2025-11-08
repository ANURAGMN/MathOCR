package com.example.eduappocr.core

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.text.isBlank
import kotlin.text.isNullOrBlank

class ImageProcessor(private val context: Context) {
    companion object {
        private const val TAG = "ImageProcessor"
    }

    private val aiClient: CloudflareAI by lazy { CloudflareAI() }

    suspend fun analyzeImage(imagePath: String): String? {
        Log.d(TAG, "Starting image analysis for: $imagePath")

        // Define the prompt for extracting and solving the math equation
        val prompt = "Extract and solve the following math equation from the image. Provide the answer only."
        return try {
            val cloudResult = try {
                aiClient.extractTextFromImage(imagePath, prompt)
            } catch (e: Exception) {
                Log.e(TAG, "Cloud AI call threw", e)
                null
            }

            if (!cloudResult.isNullOrBlank()) {
                Log.d(TAG, "Cloud analysis successful")
                cloudResult
            } else {
                Log.w(TAG, "Cloud analysis returned no useful result, falling back to on-device OCR")
                // Fallback to on-device OCR
                val local = runOnDeviceOcr(imagePath)
                if (!local.isNullOrBlank()) {
                    Log.d(TAG, "On-device OCR successful")
                    local
                } else {
                    Log.e(TAG, "On-device OCR also returned nothing")
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during image analysis", e)
            null
        }
    }

    private suspend fun runOnDeviceOcr(imagePath: String): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(imagePath)
            if (!file.exists()) {
                Log.e(TAG, "File for on-device OCR not found: $imagePath")
                return@withContext null
            }
            val uri = Uri.fromFile(file)
            val inputImage = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

            return@withContext suspendCancellableCoroutine<String?> { cont ->
                recognizer.process(inputImage)
                    .addOnSuccessListener { visionText ->
                        val text = visionText.text
                        cont.resume(if (text.isBlank()) null else text)
                    }
                    .addOnFailureListener { ex ->
                        cont.resumeWithException(ex)
                    }
            }
        } catch (e: Exception) {
            Log.e(TAG, "On-device OCR exception", e)
            null
        }
    }
}
