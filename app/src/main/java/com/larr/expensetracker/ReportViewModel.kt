package com.larr.expensetracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

enum class Period { WEEK, MONTH }

data class ReportState(
    val period: Period = Period.WEEK,
    val offset: Long = 0,
    val from: String = "",
    val to: String = "",
    val total: Long = 0,
    val fees: Long = 0,
    val items: List<ItemTotal> = emptyList(),
    val categories: List<CategoryTotal> = emptyList()
)

class ReportViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).reportDao()
    private val selection = MutableStateFlow(Period.WEEK to 0L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<ReportState> = selection.flatMapLatest { (period, offset) ->
        val today = LocalDate.now()
        val start = if (period == Period.WEEK) {
            today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(offset)
        } else {
            today.withDayOfMonth(1).plusMonths(offset)
        }

        val end = if (period == Period.WEEK) start.plusDays(6)
        else start.plusMonths(1).minusDays(1)

        val from = start.toString()
        val to = end.toString()

        combine(
            dao.total(from, to), dao.fees(from, to), dao.byItem(from, to), dao.byCategory(from, to)
        ) { total, fees, items, categories ->
            ReportState(period, offset, from, to, total, fees, items, categories)
        }

    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportState())

    fun setPeriod(period: Period) {
        selection.value = period to 0L
    }

    fun move(step: Long) {
        val (period, offset) = selection.value
        selection.value = period to minOf(offset + step, 0L)
    }
}