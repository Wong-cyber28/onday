package app.onday.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.onday.data.LedgerRepository
import app.onday.ledger.Category
import app.onday.ledger.LedgerEntry
import app.onday.ledger.LedgerMath
import app.onday.ledger.MonthTotals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId

data class HomeUi(
    val month: YearMonth = YearMonth.now(),
    val entries: List<LedgerEntry> = emptyList(),
    val categories: List<Category> = emptyList(),
    val budgetKrw: Long? = null,
) {
    val totals: MonthTotals get() = LedgerMath.monthTotals(entries)
    val budgetLeftKrw: Long? get() = budgetKrw?.let { LedgerMath.budgetLeft(it, entries) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val repository: LedgerRepository) : ViewModel() {
    private val month = kotlinx.coroutines.flow.MutableStateFlow(YearMonth.now())

    val ui: StateFlow<HomeUi> = month.flatMapLatest { yearMonth ->
        val zone = ZoneId.systemDefault()
        val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        combine(
            repository.observeEntries(start, end),
            repository.observeCategories(),
            repository.observeBudget(yearMonth.toString()),
        ) { entries, categories, budget ->
            HomeUi(yearMonth, entries, categories, budget)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUi())

    fun showMonth(yearMonth: YearMonth) {
        month.value = yearMonth
    }

    fun showPreviousMonth() {
        month.value = month.value.minusMonths(1)
    }

    fun showNextMonth() {
        month.value = month.value.plusMonths(1)
    }

    fun setBudget(amountKrw: Long?) {
        val key = month.value.toString()
        viewModelScope.launch { repository.setBudget(key, amountKrw) }
    }
}
