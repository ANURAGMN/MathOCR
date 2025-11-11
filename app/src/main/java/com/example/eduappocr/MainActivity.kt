package com.example.eduappocr

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.eduappocr.data.AppDatabase
import com.example.eduappocr.data.AppUsageRepository
import com.example.eduappocr.data.SessionManager
import com.example.eduappocr.ui.screens.MainScreen
import com.example.eduappocr.ui.theme.EduAppOCRTheme

class MainActivity : ComponentActivity() {
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = AppDatabase.getInstance(applicationContext)
        val repository = AppUsageRepository(db.appUsageDao())
        sessionManager = SessionManager.getInstance(repository)
        enableEdgeToEdge()
        setContent {
            EduAppOCRTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
