package app.onday.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.onday.LocalePrefs
import app.onday.OndayApplication
import app.onday.R
import app.onday.ledger.CategoryGroup
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val app = context.applicationContext as OndayApplication
    val viewModel = viewModel<SettingsViewModel>(
        factory = viewModelFactory { initializer { SettingsViewModel(app.repository) } },
    )
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val language = LocalePrefs.get(context)
    val scope = rememberCoroutineScope()
    var pendingCsv by remember { mutableStateOf<String?>(null) }
    var addOpen by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val csv = pendingCsv ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toByteArray(Charsets.UTF_8))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(if (onBack == null) R.string.nav_profile else R.string.settings)) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.records_stay_local), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.language), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageChip(R.string.language_system, language == "system") {
                    LocalePrefs.set(context, "system")
                    (context as Activity).recreate()
                }
                LanguageChip(R.string.language_en, language == "en") {
                    LocalePrefs.set(context, "en")
                    (context as Activity).recreate()
                }
                LanguageChip(R.string.language_zh, language == "zh") {
                    LocalePrefs.set(context, "zh")
                    (context as Activity).recreate()
                }
            }
            TextButton(onClick = {
                scope.launch {
                    val labels = categories.associate { it.key to it.label(locale.language) }
                    pendingCsv = "\uFEFF" + viewModel.exportCsv(labels)
                    export.launch("onday-${LocalDate.now()}.csv")
                }
            }) { Text(stringResource(R.string.export_csv)) }

            Text(stringResource(R.string.categories), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.custom_categories_hint), style = MaterialTheme.typography.bodyMedium)
            if (viewModel.categoryMessage.value == CategoryMessage.InUse) {
                Text(
                    stringResource(R.string.delete_category_blocked),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            categories.forEach { category ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(category.label(locale.language), modifier = Modifier.weight(1f))
                    if (category.custom) {
                        IconButton(onClick = { viewModel.deleteCategory(category.key) }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                }
            }
            TextButton(onClick = { addOpen = true }) { Text(stringResource(R.string.add_category)) }
        }
    }

    if (addOpen) {
        AddCategoryDialog(
            onDismiss = { addOpen = false },
            onSave = { name, group ->
                viewModel.addCategory(name, group)
                addOpen = false
            },
        )
    }
}

@Composable
private fun LanguageChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(stringResource(label)) })
}

@Composable
private fun AddCategoryDialog(onDismiss: () -> Unit, onSave: (String, CategoryGroup) -> Unit) {
    var name by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(CategoryGroup.EXPENSE) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.category_name)) },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = group == CategoryGroup.EXPENSE,
                        onClick = { group = CategoryGroup.EXPENSE },
                        label = { Text(stringResource(R.string.expense_group)) },
                    )
                    FilterChip(
                        selected = group == CategoryGroup.INCOME,
                        onClick = { group = CategoryGroup.INCOME },
                        label = { Text(stringResource(R.string.income_group)) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onSave(name, group) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
