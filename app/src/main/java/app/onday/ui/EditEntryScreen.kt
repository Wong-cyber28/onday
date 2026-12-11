@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package app.onday.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.onday.OndayApplication
import app.onday.R
import app.onday.ledger.CategoryGroup
import app.onday.ledger.DefaultCategories
import app.onday.ledger.EntryKind
import app.onday.ledger.Meal
import app.onday.ledger.Pocket
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditEntryScreen(entryId: String?, onDone: () -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as OndayApplication
    val viewModel = viewModel<EditEntryViewModel>(
        factory = viewModelFactory {
            initializer { EditEntryViewModel(app.repository, entryId) }
        },
    )
    val draft = viewModel.draft.value
    val ready = viewModel.ready.value
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val zone = remember { ZoneId.systemDefault() }
    var showDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val group = if (draft.kind == EntryKind.INCOME) CategoryGroup.INCOME else CategoryGroup.EXPENSE
    val choices = categories.filter { it.group == group }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(stringResource(if (draft.isNew) R.string.new_entry else R.string.edit_entry))
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (!draft.isNew) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                    TextButton(onClick = { viewModel.save(onDone) }) {
                        Text(stringResource(R.string.save))
                    }
                },
            )
        },
    ) { padding ->
        if (!ready) return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = formatKrw(draft.amountDigits.toLongOrNull() ?: 0L),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Medium,
            )
            OutlinedTextField(
                value = draft.amountDigits,
                onValueChange = { value ->
                    viewModel.update { it.copy(amountDigits = value.filter(Char::isDigit).take(9)) }
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.amount)) },
                isError = draft.amountError,
                supportingText = if (draft.amountError) {
                    { Text(stringResource(R.string.amount_required)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KindChip(R.string.spend, draft.kind == EntryKind.EXPENSE) {
                    viewModel.update { it.withKind(EntryKind.EXPENSE, categories) }
                }
                KindChip(R.string.income, draft.kind == EntryKind.INCOME) {
                    viewModel.update { it.withKind(EntryKind.INCOME, categories) }
                }
                KindChip(R.string.move, draft.kind == EntryKind.TRANSFER) {
                    viewModel.update { it.copy(kind = EntryKind.TRANSFER) }
                }
            }
            if (draft.kind == EntryKind.TRANSFER) {
                Text(stringResource(R.string.move_hint), style = MaterialTheme.typography.bodyMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.pocket == Pocket.CARD,
                        onClick = { viewModel.update { it.copy(pocket = Pocket.CARD, counterPocket = Pocket.CASH) } },
                        label = { Text(stringResource(R.string.from_card_to_cash)) },
                    )
                    FilterChip(
                        selected = draft.pocket == Pocket.CASH,
                        onClick = { viewModel.update { it.copy(pocket = Pocket.CASH, counterPocket = Pocket.CARD) } },
                        label = { Text(stringResource(R.string.from_cash_to_card)) },
                    )
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { category ->
                        FilterChip(
                            selected = draft.categoryKey == category.key,
                            onClick = {
                                viewModel.update { current ->
                                    current.copy(
                                        categoryKey = category.key,
                                        meal = if (category.key == DefaultCategories.FOOD) {
                                            current.meal
                                        } else {
                                            current.meal
                                        },
                                    )
                                }
                            },
                            label = { Text(category.label(locale.language)) },
                        )
                    }
                }
                if (draft.kind == EntryKind.EXPENSE && draft.categoryKey == DefaultCategories.FOOD) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Meal.entries.forEach { meal ->
                            FilterChip(
                                selected = draft.meal == meal,
                                onClick = { viewModel.update { it.copy(meal = meal) } },
                                label = { Text(mealName(meal)) },
                            )
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = draft.pocket == Pocket.CARD,
                        onClick = { viewModel.update { it.copy(pocket = Pocket.CARD) } },
                        label = { Text(stringResource(R.string.card)) },
                    )
                    FilterChip(
                        selected = draft.pocket == Pocket.CASH,
                        onClick = { viewModel.update { it.copy(pocket = Pocket.CASH) } },
                        label = { Text(stringResource(R.string.cash)) },
                    )
                }
                OutlinedTextField(
                    value = draft.merchant,
                    onValueChange = { value -> viewModel.update { it.copy(merchant = value.take(80)) } },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.place)) },
                    placeholder = { Text(stringResource(R.string.place_hint)) },
                    singleLine = true,
                )
            }
            TextButton(onClick = { showDate = true }) {
                Text(stringResource(R.string.date) + "  " + formatDay(draft.occurredAt, zone, locale))
            }
        }
    }

    if (showDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = draft.utcDateMillis(zone))
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = picker.selectedDateMillis
                    if (millis != null) {
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        viewModel.update { it.withLocalDate(date, zone) }
                    }
                    showDate = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = picker) }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(onDone) }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun KindChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun mealName(meal: Meal): String = when (meal) {
    Meal.BREAKFAST -> stringResource(R.string.meal_breakfast)
    Meal.LUNCH -> stringResource(R.string.meal_lunch)
    Meal.DINNER -> stringResource(R.string.meal_dinner)
    Meal.LATE -> stringResource(R.string.meal_late)
}

private fun EntryDraft.withKind(kind: EntryKind, categories: List<app.onday.ledger.Category>): EntryDraft {
    val group = if (kind == EntryKind.INCOME) CategoryGroup.INCOME else CategoryGroup.EXPENSE
    val valid = categories.filter { it.group == group }
    val key = if (valid.any { it.key == categoryKey }) categoryKey else valid.firstOrNull()?.key ?: categoryKey
    return copy(kind = kind, categoryKey = key)
}
