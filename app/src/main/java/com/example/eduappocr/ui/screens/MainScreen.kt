package com.example.eduappocr.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.eduappocr.ui.viewmodel.MathOCRViewModel
import com.example.eduappocr.ui.viewmodel.TextOCRViewModel
import kotlinx.coroutines.launch
import kotlin.collections.forEachIndexed

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    mathOCRViewModel: MathOCRViewModel = viewModel(),
    textOCRViewModel: TextOCRViewModel = viewModel(),
) {
    val tabs = listOf("Math OCR", "Text OCR", "History")

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { tabs.size })
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(
            modifier = Modifier.statusBarsPadding(),
            selectedTabIndex = pagerState.currentPage
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = { Text(title) }
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> MathOCRScreen(viewModel = mathOCRViewModel)
                1 -> TextOCRScreen(viewModel = textOCRViewModel)
                else -> HistoryScreen()
            }
        }
    }
}