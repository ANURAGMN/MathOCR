package com.example.eduappocr.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.eduappocr.data.AdsRepository
import com.example.eduappocr.data.AppDatabase
import com.example.eduappocr.data.ScanRepository
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.edit

class TextOCRViewModel(application: Application) : AndroidViewModel(application) {

    private val PREFS_NAME = "ads_prefs"
    private val KEY_TEXT_UPLOADS = "text_uploads"

    private val _isLoading = mutableStateOf(false)
    val isLoading: State<Boolean> = _isLoading

    private val _resultText = mutableStateOf<String?>(null)
    val resultText: State<String?> = _resultText

    private val _imagePath = mutableStateOf<String?>(null)
    val imagePath: State<String?> = _imagePath

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    private val _showAdEvent = mutableStateOf(false)
    val showAdEvent: State<Boolean> = _showAdEvent

    private var pendingPath: String? = null

    private val dao = AppDatabase.getInstance(application).scanDao()
    private val repo = ScanRepository(application, dao)

    private val adsRepo = AdsRepository(AppDatabase.getInstance(application).adsAnalyticsDao())

    companion object {
        private const val DEFAULT_AD_WATCH_MS = 30_000L
        private const val MAX_DECODE_DIMENSION = 1024
    }

    fun setImagePath(path: String?) {
        _imagePath.value = path
    }

    fun clear() {
        _imagePath.value = null
        _resultText.value = null
        _isLoading.value = false
        pendingPath = null
    }

    private fun incrementUploadCount() {
        try {
            val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val count = prefs.getInt(KEY_TEXT_UPLOADS, 0)
            prefs.edit { putInt(KEY_TEXT_UPLOADS, count + 1) }
        } catch (_: Exception) { /* ignore */ }
    }

    fun requestProcessImage(path: String) {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val count = prefs.getInt(KEY_TEXT_UPLOADS, 0)

        if (count == 0) {
            processImageInternal(path)
        } else {
            viewModelScope.launch {
                val allowed = withContext(Dispatchers.IO) {
                    try { adsRepo.consumeFreeOcrIfAvailable() } catch (_: Exception) { false }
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

    fun onAdWatched() {
        val path = pendingPath
        pendingPath = null
        _showAdEvent.value = false
        viewModelScope.launch(Dispatchers.IO) {
            try { adsRepo.recordAdWatched(DEFAULT_AD_WATCH_MS) } catch (_: Exception) { }
        }
        path?.let { processImageInternal(it) }
    }

    fun resetAdEvent() {
        _showAdEvent.value = false
        pendingPath = null
    }

    private fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    private fun loadScaledBitmapFromFile(path: String, maxDim: Int): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)
            val reqWidth: Int
            val reqHeight: Int
            if (options.outWidth >= options.outHeight) {
                reqWidth = maxDim
                reqHeight = (options.outHeight.toFloat() / options.outWidth * maxDim).toInt()
            } else {
                reqHeight = maxDim
                reqWidth = (options.outWidth.toFloat() / options.outHeight * maxDim).toInt()
            }
            options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight)
            options.inJustDecodeBounds = false
            BitmapFactory.decodeFile(path, options)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun loadBitmapFromPath(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val app = getApplication<Application>()
            when {
                path.startsWith("content://") -> {
                    app.contentResolver.openInputStream(Uri.parse(path))?.use { input ->
                        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeStream(input, null, boundsOpts)
                        val reqWidth: Int
                        val reqHeight: Int
                        if (boundsOpts.outWidth >= boundsOpts.outHeight) {
                            reqWidth = MAX_DECODE_DIMENSION
                            reqHeight = (boundsOpts.outHeight.toFloat() / boundsOpts.outWidth * MAX_DECODE_DIMENSION).toInt()
                        } else {
                            reqHeight = MAX_DECODE_DIMENSION
                            reqWidth = (boundsOpts.outWidth.toFloat() / boundsOpts.outHeight * MAX_DECODE_DIMENSION).toInt()
                        }
                        // Need to reopen InputStream for actual decode
                        app.contentResolver.openInputStream(Uri.parse(path))?.use { stream ->
                            val decodeOpts = BitmapFactory.Options().apply {
                                inSampleSize = calculateInSampleSize(boundsOpts, reqWidth, reqHeight)
                            }
                            BitmapFactory.decodeStream(stream, null, decodeOpts)
                        }
                    }
                }
                path.startsWith("file://") -> {
                    val filePath = Uri.parse(path).path ?: path
                    loadScaledBitmapFromFile(filePath, MAX_DECODE_DIMENSION)
                }
                else -> {
                    loadScaledBitmapFromFile(path, MAX_DECODE_DIMENSION)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun processImageInternal(path: String) {
        _isLoading.value = true
        _resultText.value = null
        viewModelScope.launch {
            try {
                val image = withContext(Dispatchers.IO) {
                    val app = getApplication<Application>()
                    try {
                        if (path.startsWith("content://") || path.startsWith("file://")) {
                            // Preferred ML Kit method from file path or URI
                            InputImage.fromFilePath(app, Uri.parse(path))
                        } else {
                            val bitmap = loadBitmapFromPath(path) ?: throw Exception("Unable to load image")
                            InputImage.fromBitmap(bitmap, 0)
                        }
                    } catch (_: Exception) {
                        val bitmap = loadBitmapFromPath(path) ?: throw Exception("Unable to load image")
                        InputImage.fromBitmap(bitmap, 0)
                    }
                }

                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        val text = if (visionText.text.isNotEmpty()) visionText.text else "No text found"
                        _resultText.value = text
                        if (visionText.text.isNotEmpty()) {
                            incrementUploadCount()
                            viewModelScope.launch {
                                try {
                                    repo.saveScanFromPath(path, text, "TEXT")
                                } catch (_: Exception) { }
                            }
                        }
                        _isLoading.value = false
                    }
                    .addOnFailureListener { e ->
                        _resultText.value = "Error: ${e.message}"
                        _isLoading.value = false
                    }
            } catch (e: Exception) {
                _resultText.value = "Error: ${e.message}"
                _isLoading.value = false
            }
        }
    }
}
