package com.distractionapps.checkin.ui.analytics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.distractionapps.checkin.ui.common.ScreenHeader
import com.distractionapps.checkin.ui.common.Chip
import com.distractionapps.checkin.ui.common.IconTabOption
import com.distractionapps.checkin.ui.common.IconTabs
import com.distractionapps.checkin.ui.common.PressableScale
import com.distractionapps.checkin.ui.common.Screen
import com.distractionapps.checkin.ui.common.topSafeArea
import com.distractionapps.checkin.ui.theme.CheckinSpacing
import com.distractionapps.checkin.ui.theme.CheckinText
import com.distractionapps.checkin.ui.theme.CheckinTextMuted
import com.distractionapps.checkin.ui.theme.CheckinType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

/** Spec UI §7 (analisis.tsx): un único pager plano — una página por pregunta + Productividad al final. */
@Composable
fun AnalisisScreen(onBack: () -> Unit, viewModel: AnalisisViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    var pickingMonth by remember { mutableStateOf(false) }
    var pickerYear by remember(state.monthKey) { mutableStateOf(state.monthKey.take(4).toInt()) }

    val pageCount = state.questions.size + 1
    val pagerState = rememberPagerState(pageCount = { pageCount.coerceAtLeast(1) })
    LaunchedEffect(pagerState.currentPage, pageCount) {
        viewModel.setPageIndex(pagerState.currentPage.coerceAtMost(pageCount - 1))
    }
    val section = if (state.pageIndex >= state.questions.size) "productividad" else "checkin"

    Screen(scroll = false) {
        ScreenHeader(title = "Análisis", onBack = onBack, bottomSpacing = 0.dp)

        Row(modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.md), horizontalArrangement = Arrangement.Center) {
            IconTabs(
                withLabels = true,
                options = listOf(
                    IconTabOption("checkin", "activity", "Check-in"),
                    IconTabOption("productividad", "bar-chart-2", "Productividad"),
                ),
                selectedKey = section,
                onSelect = { key ->
                    val target = if (key == "productividad") state.questions.size else state.pageIndex.coerceIn(0, maxOf(0, state.questions.size - 1))
                    scope.launch { pagerState.animateScrollToPage(target) }
                },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = CheckinSpacing.lg, bottom = CheckinSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm),
        ) {
            val monthLabel = remember(state.monthKey) {
                val cal = java.util.Calendar.getInstance()
                val (y, m) = state.monthKey.split("-").map { it.toInt() }
                cal.set(y, m - 1, 1)
                SimpleDateFormat("MMMM", Locale("es", "ES")).format(cal.time).replaceFirstChar { it.uppercase() }
            }
            PressableScale(onClick = { pickerYear = state.monthKey.take(4).toInt(); pickingMonth = true }, scaleTo = 0.95f) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                    Text(monthLabel, style = CheckinType.label.copy(color = CheckinText))
                    Text("${state.monthKey.take(4)} ▾", style = CheckinType.caption.copy(color = CheckinTextMuted))
                }
            }
        }

        // Las preguntas solo pintan algo en su lado; en Productividad mandan sus propios filtros.
        if (state.questions.isNotEmpty() && section == "checkin") {
            LazyRow(modifier = Modifier.padding(bottom = CheckinSpacing.lg), horizontalArrangement = Arrangement.spacedBy(CheckinSpacing.sm)) {
                items(state.questions, key = { it.id }) { question ->
                    val index = state.questions.indexOf(question)
                    Chip(
                        label = question.shortLabel?.takeIf { it.isNotBlank() } ?: question.label,
                        selected = section == "checkin" && index == state.pageIndex,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    )
                }
            }
        }

        if (!state.initialized) {
            return@Screen
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            pageSpacing = CheckinSpacing.xl,
            verticalAlignment = Alignment.Top,
            beyondViewportPageCount = 1,
        ) { page ->
            if (page < state.questions.size) {
                val question = state.questions[page]
                QuestionPage(
                    question = question,
                    monthKey = state.monthKey,
                    monthAnswers = state.monthAnswersByQuestion[question.questionKey].orEmpty(),
                    allAnswers = state.allAnswersByQuestion[question.questionKey].orEmpty(),
                    presets = state.presetsByQuestion[question.questionKey].orEmpty(),
                    onPressDay = { date -> viewModel.openDay(date) },
                )
            } else {
                ProductivityPage(
                    monthKey = state.monthKey,
                    metrics = state.metrics,
                    entriesByMetric = state.metricEntries,
                    routineLogs = state.routineLogs,
                    todos = state.productivityTodos,
                )
            }
        }
    }

    state.openDay?.let { date ->
        DayCheckinModal(
            date = date,
            questions = state.questions,
            presetsByQuestion = state.presetsByQuestion,
            existingAnswers = state.openDayAnswers,
            onRemoveAnswer = viewModel::removeDayAnswer,
            onClose = viewModel::closeDayModal,
            onSave = { answered -> viewModel.saveDayAnswers(date, answered) },
        )
    }

    if (pickingMonth) {
        MonthPickerModal(
            year = pickerYear,
            selectedMonthKey = state.monthKey,
            availableMonthKeys = state.availableMonthKeys,
            onChangeYear = { pickerYear = it },
            onSelect = { key -> viewModel.setMonth(key); pickingMonth = false },
            onClose = { pickingMonth = false },
        )
    }
}
