package app.onday.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.onday.OndayApplication
import app.onday.R
import app.onday.data.LedgerRepository
import app.onday.ledger.LedgerEntry
import app.onday.ledger.LedgerMath
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

@Composable
fun ReportsScreen() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as OndayApplication
    val viewModel = viewModel<ReportsViewModel>(
        factory = viewModelFactory { initializer { ReportsViewModel(app.repository) } },
    )
    val months by viewModel.months.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    var editing by remember { mutableStateOf<YearMonth?>(null) }
    var budgetText by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            stringResource(R.string.nav_reports),
            modifier = Modifier.padding(20.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (months.isEmpty()) {
            Text(stringResource(R.string.reports_empty), modifier = Modifier.padding(horizontal = 20.dp))
        }
        months.forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(formatMonth(row.month, locale), style = MaterialTheme.typography.titleMedium)
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.label_expense) + "  " + formatKrw(row.expenseKrw))
                    Text(
                        stringResource(R.string.label_income) + "  " + formatKrw(row.incomeKrw),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = if (row.budgetKrw == null) {
                            stringResource(R.string.set_budget)
                        } else {
                            stringResource(R.string.change_budget, formatKrw(row.budgetKrw))
                        },
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            editing = row.month
                            budgetText = row.budgetKrw?.toString().orEmpty()
                        },
                    )
                }
            }
        }
    }
    editing?.let { month ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.budget_title)) },
            text = {
                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter(Char::isDigit).take(9) },
                    label = { Text(stringResource(R.string.budget_hint)) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setBudget(month, budgetText.toLongOrNull())
                    editing = null
                }) { Text(stringResource(R.string.budget_save)) }
            },
        )
    }
}

class ReportsViewModel(private val repository: LedgerRepository) : ViewModel() {
    val months = combine(repository.observeAll(), repository.observeBudgets()) { entries, budgets ->
        monthRows(entries, budgets, ZoneId.systemDefault())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setBudget(month: YearMonth, amountKrw: Long?) {
        viewModelScope.launch { repository.setBudget(month.toString(), amountKrw) }
    }
}

data class MonthRow(
    val month: YearMonth,
    val expenseKrw: Long,
    val incomeKrw: Long,
    val budgetKrw: Long?,
)

fun monthRows(entries: List<LedgerEntry>, budgets: Map<String, Long>, zone: ZoneId): List<MonthRow> {
    return entries
        .groupBy { entry ->
            YearMonth.from(Instant.ofEpochMilli(entry.occurredAt).atZone(zone))
        }
        .map { (month, monthEntries) ->
            val totals = LedgerMath.monthTotals(monthEntries)
            MonthRow(month, totals.expenseKrw, totals.incomeKrw, budgets[month.toString()])
        }
        .sortedByDescending { it.month }
}

