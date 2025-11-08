package com.example.eduappocr.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.eduappocr.data.AppDatabase
import com.example.eduappocr.data.ScanEntry
import com.example.eduappocr.data.ScanRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).scanDao()
    private val repo = ScanRepository(application, dao)

    val scans: StateFlow<List<ScanEntry>> =
        repo.getAllScans().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun deleteScan(entry: ScanEntry) {
        viewModelScope.launch { repo.deleteScan(entry) }
    }
}