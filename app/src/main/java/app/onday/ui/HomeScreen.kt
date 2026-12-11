package app.onday.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import app.onday.ledger.Meal
import java.time.ZoneId
import java.util.Locale

@Composable
fun HomeScreen(
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as OndayApplication
    val viewModel = viewModel<HomeViewModel>(
        factory = viewModelFactory { initializer { HomeViewModel(app.repository) } },
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var budgetOpen by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val zone = remember { ZoneId.systemDefault() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.add))
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.home_tagline),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings))
                }
            }
            MonthSwitcher(
                label = formatMonth(ui.month, locale),
                onPrevious = viewModel::showPreviousMonth,
                onNext = viewModel::showNextMonth,
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    SummaryCard(ui = ui, onBudget = { budgetOpen = true })
                }
                val shares = LedgerMath.expenseByCategory(ui.entries)
                if (shares.isNotEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.by_category),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                    items(shares.entries.sortedByDescending { it.value }, key = { it.key }) { (key, amount) ->
                        val name = ui.categories.firstOrNull { it.key == key }?.label(locale.language) ?: key
                        CategoryShare(name, amount, ui.totals.expenseKrw)
                    }
                }
                if (ui.entries.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.home_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(top = 20.dp),
                        )
                    }
                } else {
                    val rows = homeRows(ui.entries, zone, locale)
                    items(rows, key = { it.key }) { row ->
                        when (row) {
                            is HomeRow.Day -> Text(
                                text = row.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp),
                            )
                            is HomeRow.Record -> RecordRow(row.entry, ui, locale, zone, onOpen)
                        }
                    }
                }
                item { Box(Modifier.height(88.dp)) }
            }
        }
    }

    if (budgetOpen) {
        BudgetDialog(
            current = ui.budgetKrw,
            onDismiss = { budgetOpen = false },
            onSave = { amount ->
                viewModel.setBudget(amount)
                budgetOpen = false
            },
        )
    }
}

@Composable
private fun MonthSwitcher(label: String, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.previous_month))
        }
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.next_month))
        }
    }
}

@Composable
private fun SummaryCard(ui: HomeUi, onBudget: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryFigure(stringResource(R.string.label_income), formatKrw(ui.totals.incomeKrw), Modifier.weight(1f))
            SummaryFigure(stringResource(R.string.label_expense), formatKrw(ui.totals.expenseKrw), Modifier.weight(1f))
            val leftLabel = if (ui.budgetKrw == null) R.string.label_balance else R.string.label_budget_left
            val leftAmount = ui.budgetLeftKrw ?: ui.totals.balanceKrw
            SummaryFigure(stringResource(leftLabel), formatKrw(leftAmount), Modifier.weight(1f))
        }
        TextButton(onClick = onBudget) {
            Text(
                text = if (ui.budgetKrw == null) {
                    stringResource(R.string.set_budget)
                } else {
                    stringResource(R.string.change_budget, formatKrw(ui.budgetKrw))
                },
            )
        }
    }
}

@Composable
private fun SummaryFigure(label: String, amount: String, modifier: Modifier) {
    Column(modifier) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = amount, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CategoryShare(name: String, amount: Long, expenseTotal: Long) {
    val fraction = if (expenseTotal <= 0L) 0f else (amount.toFloat() / expenseTotal.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = name, style = MaterialTheme.typography.bodyLarge)
            Text(text = formatKrw(amount), style = MaterialTheme.typography.bodyLarge)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

@Composable
private fun RecordRow(
    entry: LedgerEntry,
    ui: HomeUi,
    locale: Locale,
    zone: ZoneId,
    onOpen: (String) -> Unit,
) {
    val language = locale.language
    val category = ui.categories.firstOrNull { it.key == entry.categoryKey }?.label(language).orEmpty()
    val title = when (entry.kind) {
        EntryKind.TRANSFER -> stringResource(
            if (entry.pocket.name == "CARD") R.string.from_card_to_cash else R.string.from_cash_to_card,
        )
        else -> entry.merchant.ifBlank { category.ifBlank { stringResource(R.string.spend) } }
    }
    val meal = entry.meal?.let { mealLabel(it) }
    val pocket = if (entry.kind == EntryKind.TRANSFER) null else pocketLabel(entry.pocket.name)
    val subtitle = listOfNotNull(
        category.takeIf { entry.merchant.isNotBlank() && entry.kind != EntryKind.TRANSFER },
        meal,
        pocket,
        formatTime(entry.occurredAt, zone),
    ).joinToString(" · ")
    val amount = when (entry.kind) {
        EntryKind.EXPENSE, EntryKind.REFUND -> formatSignedKrw(entry.amountKrw, expense = entry.kind == EntryKind.EXPENSE)
        EntryKind.INCOME -> formatSignedKrw(entry.amountKrw, expense = false)
        EntryKind.TRANSFER -> formatKrw(entry.amountKrw)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onOpen(entry.id) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium,
            color = if (entry.kind == EntryKind.INCOME) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun BudgetDialog(current: Long?, onDismiss: () -> Unit, onSave: (Long?) -> Unit) {
    var digits by remember(current) { mutableStateOf(current?.toString().orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.budget_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.budget_hint), style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = digits,
                    onValueChange = { digits = it.filter(Char::isDigit).take(9) },
                    label = { Text(stringResource(R.string.amount)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(digits.toLongOrNull()) }) {
                Text(stringResource(R.string.budget_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

private sealed interface HomeRow {
    val key: String

    data class Day(val label: String) : HomeRow {
        override val key: String = "day-$label"
    }

    data class Record(val entry: LedgerEntry) : HomeRow {
        override val key: String = entry.id
    }
}

private fun homeRows(entries: List<LedgerEntry>, zone: ZoneId, locale: Locale): List<HomeRow> {
    val rows = mutableListOf<HomeRow>()
    var lastDay = ""
    for (entry in entries) {
        val day = formatDay(entry.occurredAt, zone, locale)
        if (day != lastDay) {
            rows += HomeRow.Day(day)
            lastDay = day
        }
        rows += HomeRow.Record(entry)
    }
    return rows
}

@Composable
private fun mealLabel(meal: Meal): String = when (meal) {
    Meal.BREAKFAST -> stringResource(R.string.meal_breakfast)
    Meal.LUNCH -> stringResource(R.string.meal_lunch)
    Meal.DINNER -> stringResource(R.string.meal_dinner)
    Meal.LATE -> stringResource(R.string.meal_late)
}

@Composable
private fun pocketLabel(pocket: String): String = when (pocket) {
    "CASH" -> stringResource(R.string.cash)
    else -> stringResource(R.string.card)
}
