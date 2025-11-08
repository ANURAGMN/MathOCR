package com.example.eduappocr.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.eduappocr.core.ImageProcessor
import com.example.eduappocr.data.AdsRepository
import com.example.eduappocr.data.AppDatabase
import com.example.eduappocr.data.ScanRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MathOCRViewModel(application: Application) : AndroidViewModel(application) {

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _resultText = mutableStateOf<String?>(null)
    val resultText: State<String?> = _resultText

    private val _imagePath = mutableStateOf<String?>(null)
    val imagePath: State<String?> = _imagePath

    private val imageProcessor = ImageProcessor(application.applicationContext)

    private val prefsName = "ads_prefs"
    private val keyMathUploads = "math_uploads"

    private val _showAdEvent = mutableStateOf(false)
    val showAdEvent: State<Boolean> = _showAdEvent

    private var pendingPath: String? = null

    private val dao = AppDatabase.getInstance(application).scanDao()
    private val repo = ScanRepository(application, dao)

    private val adsRepo = AdsRepository(AppDatabase.getInstance(application).adsAnalyticsDao())

    companion object {
        // Minimum ad watch time in milliseconds
        private const val DEFAULT_AD_WATCH_MS = 30_000L
    }

    fun setImagePath(path: String?) {
        _imagePath.value = path
    }

    fun clear() {
        _imagePath.value = null
        _resultText.value = null
        _isLoading.value = false
        pendingPath = null
        _showAdEvent.value = false
    }

    private fun incrementUploadCount() {
        try {
            val prefs = getApplication<Application>()
                .getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            val count = prefs.getInt(keyMathUploads, 0)
            prefs.edit { putInt(keyMathUploads, count + 1) }
        } catch (ex: Exception) {
        }
    }

    private fun copyContentUriToTempFile(uriString: String): String? {
        return try {
            val app = getApplication<Application>()
            val resolver = app.contentResolver
            val uri = Uri.parse(uriString)
            resolver.openInputStream(uri)?.use { input ->
                val tempFile = File.createTempFile("ocr_", ".jpg", app.cacheDir)
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
                tempFile.absolutePath
            }
        } catch (ex: Exception) {
            null
        }
    }
    /**
     * Processes the image path after checking ad limits.
     */
    fun requestProcessImage(path: String) {
        // Check how many free uploads have been used
        val prefs = getApplication<Application>()
            .getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val count = prefs.getInt(keyMathUploads, 0)

        if (count == 0) {
            // First time or no uploads used, proceed immediately
            processImageInternal(path)
        } else {
            // Check if allowed by ads limit asynchronously
            viewModelScope.launch {
                val allowed = withContext(Dispatchers.IO) {
                    try {
                        adsRepo.consumeFreeOcrIfAvailable()
                    } catch (ex: Exception) {
                        false
                    }
                }
                if (allowed) {
                    processImageInternal(path)
                } else {
                    pendingPath = path
                    _showAdEvent.value = true
                }
            }
        }
    }

    /**
     * Called after user watches ad, resumes processing.
     */
    fun onAdWatched() {
        val path = pendingPath
        pendingPath = null
        _showAdEvent.value = false
        viewModelScope.launch(Dispatchers.IO) {
            try {
                adsRepo.recordAdWatched(DEFAULT_AD_WATCH_MS)
            } catch (ex: Exception) {
                // Log failure
            }
        }
        path?.let { processImageInternal(it) }
    }

    /**
     * Resets ad event state in case of cancellation.
     */
    fun resetAdEvent() {
        _showAdEvent.value = false
        pendingPath = null
    }

    /**
     * Internal image processing logic.
     */
    private fun processImageInternal(path: String) {
        _isLoading.value = true
        _resultText.value = null

        viewModelScope.launch {
            var tempPath: String? = null
            try {
                val actualPath = when {
                    path.startsWith("content://") -> {
                        tempPath = withContext(Dispatchers.IO) { copyContentUriToTempFile(path) }
                        tempPath ?: path
                    }
                    path.startsWith("file://") -> Uri.parse(path).path ?: path
                    else -> path
                }

                val res = withContext(Dispatchers.IO) {
                    imageProcessor.analyzeImage(actualPath)
                }

                _resultText.value = res ?: "Failed to process image. Please try again."

                if (!res.isNullOrEmpty()) {
                    incrementUploadCount()
                    try {
                        repo.saveScanFromPath(path, res, "MATH")
                    } catch (_: Exception) {
                    }
                }
            } catch (ex: Exception) {
                _resultText.value = "Error: ${ex.message}"
            } finally {
                try {
                    tempPath?.let {
                        val f = File(it)
                        if (f.exists()) f.delete()
                    }
                } catch (_: Exception) {
                }
                _isLoading.value = false
            }
        }
    }
}
