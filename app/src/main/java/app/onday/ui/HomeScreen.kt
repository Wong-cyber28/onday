package app.onday.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.onday.OndayApplication
import app.onday.R
import app.onday.ledger.EntryKind
import app.onday.ledger.LedgerEntry
import app.onday.ledger.LedgerMath
import java.time.ZoneId
import java.util.Locale

@Composable
fun HomeScreen(onOpen: (String) -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as OndayApplication
    val viewModel = viewModel<HomeViewModel>(
        factory = viewModelFactory { initializer { HomeViewModel(app.repository) } },
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val zone = remember { ZoneId.systemDefault() }
    val rows = remember(ui.entries, locale) { homeRows(ui.entries, zone, locale) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        HomeHeader(
            monthLabel = formatMonth(ui.month, locale),
            expense = formatKrw(ui.totals.expenseKrw),
            income = formatKrw(ui.totals.incomeKrw),
            balance = formatKrw(ui.totals.balanceKrw),
            onPrevious = viewModel::showPreviousMonth,
            onNext = viewModel::showNextMonth,
        )
        if (ui.entries.isEmpty()) {
            Text(
                text = stringResource(R.string.home_empty),
                modifier = Modifier.padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(rows, key = { it.key }) { row ->
                    when (row) {
                        is HomeRow.Day -> DayHeading(row.label, row.expenseKrw)
                        is HomeRow.Record -> EntryLine(row.entry, ui, locale.language, onOpen)
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    monthLabel: String,
    expense: String,
    income: String,
    balance: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .statusBarsPadding()
            .padding(bottom = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.previous_month),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                text = monthLabel,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleLarge,
            )
            IconButton(onClick = onNext) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.next_month),
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            HeaderFigure(stringResource(R.string.label_expense), expense, Modifier.weight(1f))
            HeaderFigure(stringResource(R.string.label_income), income, Modifier.weight(1f))
            HeaderFigure(stringResource(R.string.label_balance), balance, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderFigure(label: String, amount: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f), style = MaterialTheme.typography.labelLarge)
        Text(amount, color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DayHeading(label: String, expenseKrw: Long) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(
            stringResource(R.string.day_expenses, formatKrw(expenseKrw)),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun EntryLine(entry: LedgerEntry, ui: HomeUi, language: String, onOpen: (String) -> Unit) {
    val category = ui.categories.firstOrNull { it.key == entry.categoryKey }
    val categoryName = category?.label(language).orEmpty()
    val title = when (entry.kind) {
        EntryKind.TRANSFER -> stringResource(
            if (entry.pocket.name == "CARD") R.string.from_card_to_cash else R.string.from_cash_to_card,
        )
        else -> entry.merchant.ifBlank { categoryName.ifBlank { stringResource(R.string.spend) } }
    }
    val amount = when (entry.kind) {
        EntryKind.EXPENSE -> formatSignedKrw(entry.amountKrw, expense = true)
        EntryKind.REFUND -> formatSignedKrw(entry.amountKrw, expense = false)
        EntryKind.INCOME -> formatSignedKrw(entry.amountKrw, expense = false)
        EntryKind.TRANSFER -> formatKrw(entry.amountKrw)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onOpen(entry.id) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(categoryColor(entry.categoryKey).copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(categoryIcon(entry.categoryKey), contentDescription = null, tint = categoryColor(entry.categoryKey))
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(amount, style = MaterialTheme.typography.titleMedium)
    }
}

private sealed interface HomeRow {
    val key: String

    data class Day(val label: String, val expenseKrw: Long) : HomeRow {
        override val key: String = "day-$label"
    }

    data class Record(val entry: LedgerEntry) : HomeRow {
        override val key: String = entry.id
    }
}

private fun homeRows(entries: List<LedgerEntry>, zone: ZoneId, locale: Locale): List<HomeRow> {
    val rows = mutableListOf<HomeRow>()
    var lastDay = ""
    val dayEntries = mutableListOf<LedgerEntry>()
    fun flush() {
        if (lastDay.isEmpty()) return
        val index = rows.indexOfLast { it is HomeRow.Day && it.label == lastDay }
        if (index >= 0) {
            rows[index] = HomeRow.Day(lastDay, LedgerMath.monthTotals(dayEntries).expenseKrw)
        }
    }
    for (entry in entries) {
        val day = formatDayHeading(entry.occurredAt, zone, locale)
        if (day != lastDay) {
            flush()
            dayEntries.clear()
            lastDay = day
            rows += HomeRow.Day(day, 0)
        }
        dayEntries += entry
        rows += HomeRow.Record(entry)
    }
    flush()
    return rows
}
