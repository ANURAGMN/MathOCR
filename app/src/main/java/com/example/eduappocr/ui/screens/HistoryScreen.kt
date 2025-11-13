package com.example.eduappocr.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import com.example.eduappocr.data.ScanEntry
import com.example.eduappocr.ui.screens.components.ScanViewerDialog
import com.example.eduappocr.ui.viewmodel.HistoryViewModel
import kotlin.let
import kotlin.text.equals

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier,
    vm: HistoryViewModel = viewModel()
) {
    val scans by vm.scans.collectAsState()
    var selectedScan by remember { mutableStateOf<ScanEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(text = "Scan History", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(scans) { scan ->
                ScanListItem(
                    scan = scan,
                    onView = { selectedScan = scan },
                    onDelete = { vm.deleteScan(scan) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    selectedScan?.let { scan ->
        ScanViewerDialog(
            scan = scan,
            onClose = { selectedScan = null },
            onDelete = { entry ->
                vm.deleteScan(entry)
                selectedScan = null
            }
        )
    }
}

@Composable
private fun ScanListItem(scan: ScanEntry, onView: () -> Unit, onDelete: () -> Unit) {
    Card(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val bitmap = remember(scan.imagePath) {
                try {
                    BitmapFactory.decodeFile(scan.imagePath)
                } catch (ex: Exception) {
                    null
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(64.dp)
                )
            } else {
                Surface(modifier = Modifier.size(64.dp), color = Color.LightGray) { Box { } }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TagBadge(scan.tag)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(text = timeAgo(scan.timestamp), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = scan.resultText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3
                )
            }

            Column {
                IconButton(onClick = onView) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "View"
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete"
                    )
                }
            }
        }
    }
}

@Composable
private fun TagBadge(tag: String) {
    val bg = if (tag.equals("TEXT", true)) Color(0xFFE8F0FE) else Color(0xFFE8F6EC)
    val textColor = if (tag.equals("TEXT", true)) Color(0xFF1A73E8) else Color(0xFF18804E)
    Surface(
        color = bg,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
    ) {
        Text(
            text = if (tag.equals("TEXT", true)) "Text" else "Math",
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.bodySmall
        )
    }
}

private fun timeAgo(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    val seconds = diff / 1000
    return when {
        seconds < 60 -> "Just now"
        seconds < 3600 -> "${seconds / 60}m"
        seconds < 86400 -> "${seconds / 3600}h"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(ts))
    }
}