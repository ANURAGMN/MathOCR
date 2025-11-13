package com.example.eduappocr.ui.screens

import android.Manifest
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.eduappocr.core.InterstitialAdHandler
import com.example.eduappocr.ui.viewmodel.MathOCRViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.io.copyTo
import kotlin.io.use
import kotlin.let

@Composable
fun MathOCRScreen(
    viewModel: MathOCRViewModel = viewModel(
        factory = ViewModelProvider.AndroidViewModelFactory.getInstance(
            LocalContext.current.applicationContext as Application
        )
    )
) {
    val context = LocalContext.current
    val isLoading by viewModel.isLoading
    val result by remember { derivedStateOf { viewModel.resultText.value } }
    val imagePath by remember { derivedStateOf { viewModel.imagePath.value } }

    val coroutineScope = rememberCoroutineScope()

    var hasCameraPermission by remember { mutableStateOf(false) }
    // Permission launcher for CAMERA at runtime
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
            if (!granted) {
                Toast.makeText(context, "Camera permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    // Camera capture launcher using TakePicturePreview()
    val takePicturePreviewLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
            bitmap?.let { bmp ->
                coroutineScope.launch {
                    val file = withContext(Dispatchers.IO) {
                        try {
                            val f = createImageFile(context)
                            FileOutputStream(f).use { out ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                            }
                            f
                        } catch (ex: Exception) {
                            null
                        }
                    }
                    if (file != null) {
                        viewModel.setImagePath(file.absolutePath)
                        viewModel.requestProcessImage(file.absolutePath)
                    } else {
                        Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                    }
                }
            } ?: run {
                Toast.makeText(context, "Camera capture failed, try again", Toast.LENGTH_SHORT)
                    .show()
            }
        }

    // Gallery picker launcher
    val pickImageLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let {
                val savedPath = saveUriToFile(context, it)
                if (savedPath != null) {
                    viewModel.setImagePath(savedPath)
                    viewModel.requestProcessImage(savedPath)
                } else {
                    Toast.makeText(context, "Failed to load image from gallery", Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(text = "Math OCR", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .height(240.dp)
                .fillMaxWidth()
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (imagePath != null) {
                val bmp = remember(imagePath) {
                    BitmapFactory.decodeFile(imagePath)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected image",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text("Unable to load image")
                }
            } else {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "No image selected", modifier = Modifier.padding(8.dp))
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (hasCameraPermission) {
                        takePicturePreviewLauncher.launch(null)
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Camera")
            }

            Button(
                onClick = {
                    pickImageLauncher.launch("image/*")
                }, modifier = Modifier.weight(1f)
            ) {
                Text("Gallery")
            }

            OutlinedButton(
                onClick = { viewModel.clear() }
            ) {
                Text("Clear")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        SelectionContainer {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                Text(
                    text = result ?: "Select an image to extract text",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }

    // Interstitial ad handler to show ads after processing
    InterstitialAdHandler(
        context = context,
        adUnitId = "ca-app-pub-3940256099942544/1033173712",
        showAdTrigger = viewModel.showAdEvent.value,
        onDismiss = { viewModel.onAdWatched() }
    )
}

private fun createImageFile(context: Context): File {
    val storageDir = File(context.filesDir, "images")
    if (!storageDir.exists()) storageDir.mkdirs()
    return File(storageDir, "temp_image_${System.currentTimeMillis()}.jpg")
}

private fun saveUriToFile(context: Context, uri: Uri): String? {
    return try {
        val input: InputStream? = context.contentResolver.openInputStream(uri)
        input ?: return null
        val file = createImageFile(context)
        FileOutputStream(file).use { output ->
            input.use { inputStream -> inputStream.copyTo(output) }
        }
        file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}
