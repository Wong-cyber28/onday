package app.onday.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.onday.data.LedgerRepository
import app.onday.ledger.CategoryGroup
import app.onday.ledger.DefaultCategories
import app.onday.ledger.EntryKind
import app.onday.ledger.LedgerCsv
import app.onday.ledger.LedgerEntry
import app.onday.ledger.LedgerMath
import app.onday.ledger.Meal
import app.onday.ledger.Pocket
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

data class EntryDraft(
    val id: String = UUID.randomUUID().toString(),
    val isNew: Boolean = true,
    val kind: EntryKind = EntryKind.EXPENSE,
    val amountDigits: String = "",
    val pocket: Pocket = Pocket.CARD,
    val counterPocket: Pocket = Pocket.CASH,
    val categoryKey: String = DefaultCategories.FOOD,
    val meal: Meal = LedgerMath.suggestMeal(java.time.LocalTime.now().hour),
    val merchant: String = "",
    val occurredAt: Long = System.currentTimeMillis(),
    val amountError: Boolean = false,
) {
    fun toEntry(): LedgerEntry? {
        val amount = amountDigits.toLongOrNull() ?: return null
        if (amount <= 0L) return null
        val transfer = kind == EntryKind.TRANSFER
        return LedgerEntry(
            id = id,
            kind = kind,
            amountKrw = amount,
            pocket = pocket,
            counterPocket = if (transfer) counterPocket else null,
            categoryKey = if (transfer) "" else categoryKey,
            meal = if (kind == EntryKind.EXPENSE && categoryKey == DefaultCategories.FOOD) meal else null,
            merchant = merchant.trim(),
            occurredAt = occurredAt,
        )
    }

    fun withLocalDate(date: LocalDate, zone: ZoneId): EntryDraft {
        val time = Instant.ofEpochMilli(occurredAt).atZone(zone).toLocalTime()
        return copy(occurredAt = date.atTime(time).atZone(zone).toInstant().toEpochMilli())
    }

    fun utcDateMillis(zone: ZoneId): Long {
        val date = Instant.ofEpochMilli(occurredAt).atZone(zone).toLocalDate()
        return date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
}

class EditEntryViewModel(
    private val repository: LedgerRepository,
    private val entryId: String?,
) : ViewModel() {
    var draft = androidx.compose.runtime.mutableStateOf(EntryDraft())
    var ready = androidx.compose.runtime.mutableStateOf(entryId == null)
    val categories: StateFlow<List<app.onday.ledger.Category>> =
        repository.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (entryId != null) {
            viewModelScope.launch {
                val existing = repository.findEntry(entryId)
                if (existing != null) draft.value = existing.toDraft()
                ready.value = true
            }
        }
    }

    fun update(block: (EntryDraft) -> EntryDraft) {
        draft.value = block(draft.value).copy(amountError = false)
    }

    fun save(onSaved: () -> Unit) {
        val entry = draft.value.toEntry()
        if (entry == null) {
            draft.value = draft.value.copy(amountError = true)
            return
        }
        viewModelScope.launch {
            repository.save(entry)
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        val id = draft.value.id
        viewModelScope.launch {
            repository.deleteEntry(id)
            onDeleted()
        }
    }

    private fun LedgerEntry.toDraft(): EntryDraft = EntryDraft(
        id = id,
        isNew = false,
        kind = kind,
        amountDigits = amountKrw.toString(),
        pocket = pocket,
        counterPocket = counterPocket ?: if (pocket == Pocket.CARD) Pocket.CASH else Pocket.CARD,
        categoryKey = categoryKey.ifBlank { DefaultCategories.FOOD },
        meal = meal ?: LedgerMath.suggestMeal(java.time.LocalTime.now().hour),
        merchant = merchant,
        occurredAt = occurredAt,
    )
}

class SettingsViewModel(private val repository: LedgerRepository) : ViewModel() {
    val categories: StateFlow<List<app.onday.ledger.Category>> =
        repository.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    var categoryMessage = androidx.compose.runtime.mutableStateOf<CategoryMessage?>(null)

    fun addCategory(name: String, group: CategoryGroup) {
        viewModelScope.launch { repository.addCategory(name, group) }
    }

    fun deleteCategory(key: String) {
        viewModelScope.launch {
            val removed = repository.deleteCategory(key)
            categoryMessage.value = if (removed) null else CategoryMessage.InUse
        }
    }

    suspend fun exportCsv(labels: Map<String, String>): String {
        return LedgerCsv.write(repository.allEntries(), labels, ZoneId.systemDefault())
    }
}

enum class CategoryMessage { InUse }
