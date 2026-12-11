package app.onday.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.onday.OndayApplication
import app.onday.R
import app.onday.ledger.LedgerMath
import java.time.YearMonth
import java.util.Locale

@Composable
fun ChartsScreen() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as OndayApplication
    val viewModel = viewModel<HomeViewModel>(
        factory = viewModelFactory { initializer { HomeViewModel(app.repository) } },
    )
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val showingIncome = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val shares = if (showingIncome.value) {
        LedgerMath.incomeByCategory(ui.entries)
    } else {
        LedgerMath.expenseByCategory(ui.entries)
    }
    val total = shares.values.sum()
    val months = (3 downTo 0).map { ui.month.minusMonths(it.toLong()) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primary)
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = !showingIncome.value,
                onClick = { showingIncome.value = false },
                label = { Text(stringResource(R.string.label_expense)) },
            )
            FilterChip(
                selected = showingIncome.value,
                onClick = { showingIncome.value = true },
                label = { Text(stringResource(R.string.label_income)) },
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            MonthStrip(months, ui.month, locale, viewModel::showMonth)
            if (shares.isEmpty()) {
                Text(
                    stringResource(R.string.no_chart_data),
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Donut(shares, formatKrw(total))
                    Column(Modifier.padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shares.entries.sortedByDescending { it.value }.forEach { (key, amount) ->
                            val name = ui.categories.firstOrNull { it.key == key }?.label(locale.language) ?: key
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(categoryColor(key)))
                                Text(
                                    "  $name   ${percentLabel(amount, total)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
                shares.entries.sortedByDescending { it.value }.forEach { (key, amount) ->
                    val name = ui.categories.firstOrNull { it.key == key }?.label(locale.language) ?: key
                    CategoryBar(name, amount, total, key)
                }
            }
        }
    }
}

@Composable
private fun MonthStrip(
    months: List<YearMonth>,
    selected: YearMonth,
    locale: Locale,
    onSelect: (YearMonth) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        months.forEach { month ->
            val label = if (locale.language.startsWith("zh")) {
                "${month.monthValue}月"
            } else {
                month.month.getDisplayName(java.time.format.TextStyle.SHORT, locale)
            }
            Text(
                text = label,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable { onSelect(month) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                color = if (month == selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (month == selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

@Composable
private fun Donut(shares: Map<String, Long>, center: String) {
    val ordered = shares.entries.sortedByDescending { it.value }
    val total = ordered.sumOf { it.value }.coerceAtLeast(1L)
    Box(contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(168.dp)) {
            val stroke = 28.dp.toPx()
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            var start = -90f
            ordered.forEach { (key, amount) ->
                val sweep = amount.toFloat() / total.toFloat() * 360f
                drawArc(
                    color = categoryColor(key),
                    startAngle = start,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(diameter, diameter),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
                start += sweep
            }
        }
        Text(center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CategoryBar(name: String, amount: Long, total: Long, key: String) {
    val fraction = if (total <= 0L) 0f else (amount.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(formatKrw(amount), style = MaterialTheme.typography.bodyLarge)
        }
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(8.dp)
                    .background(categoryColor(key)),
            )
        }
        Text(
            percentLabel(amount, total),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
