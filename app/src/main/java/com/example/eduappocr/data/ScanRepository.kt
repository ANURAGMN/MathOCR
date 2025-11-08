package com.example.eduappocr.data

import android.content.Context
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ScanRepository(private val context: Context, private val dao: ScanDao) {

    fun getAllScans() = dao.getAllScans()

    suspend fun saveScanFromPath(
        sourcePath: String,
        resultText: String,
        tag: String
    ): Long = withContext(Dispatchers.IO) {
        val imagesDir = File(context.filesDir, "images").apply { if (!exists()) mkdirs() }

        val ts = System.currentTimeMillis()
        val destName = "scan_$ts.jpg"
        val destFile = File(imagesDir, destName)

        try {
            // Load and compress to avoid saving full-size original (reduce app storage)
            val bitmap = BitmapFactory.decodeFile(sourcePath)
            FileOutputStream(destFile).use { out ->
                bitmap?.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
            }
        } catch (e: Exception) {
            try {
                val srcFile = File(sourcePath)
                if (srcFile.exists()) srcFile.copyTo(destFile, overwrite = true)
            } catch (_: Exception) { }
        }

        val entry = ScanEntry(
            imageName = destName,
            imagePath = destFile.absolutePath,
            resultText = resultText,
            timestamp = ts,
            tag = tag
        )
        dao.insert(entry)
    }

    suspend fun deleteScan(entry: ScanEntry) = withContext(Dispatchers.IO) {
        // delete image file, then DB row
        try {
            val f = File(entry.imagePath)
            if (f.exists()) f.delete()
        } catch (_: Exception) { }
        dao.delete(entry)
    }
}