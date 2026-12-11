package app.onday.data

import app.onday.ledger.Category
import app.onday.ledger.CategoryGroup
import app.onday.ledger.EntryKind
import app.onday.ledger.LedgerEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LedgerRepository(private val store: LedgerStore) {
    fun observeEntries(startInclusive: Long, endExclusive: Long): Flow<List<LedgerEntry>> {
        return store.records.map { file ->
            file.entries
                .filter { it.occurredAt in startInclusive until endExclusive }
                .sortedByDescending { it.occurredAt }
        }
    }

    fun observeCategories(): Flow<List<Category>> {
        return store.records.map { file -> file.categories.sortedBy { it.sortOrder } }
    }

    fun observeAll(): Flow<List<LedgerEntry>> {
        return store.records.map { file -> file.entries.sortedByDescending { it.occurredAt } }
    }

    fun observeBudgets(): Flow<Map<String, Long>> {
        return store.records.map { file -> file.budgets }
    }

    fun observeBudget(yearMonth: String): Flow<Long?> {
        return store.records.map { file -> file.budgets[yearMonth] }
    }

    suspend fun allEntries(): List<LedgerEntry> = store.records.value.entries.sortedBy { it.occurredAt }

    suspend fun findEntry(id: String): LedgerEntry? = store.records.value.entries.firstOrNull { it.id == id }

    suspend fun save(entry: LedgerEntry) {
        require(entry.amountKrw > 0L) { "Amount must be a positive number of won." }
        if (entry.kind == EntryKind.TRANSFER) {
            require(entry.counterPocket != null && entry.counterPocket != entry.pocket) {
                "A transfer moves money between card and cash."
            }
        }
        store.update { file ->
            file.copy(entries = file.entries.filterNot { it.id == entry.id } + entry)
        }
    }

    suspend fun deleteEntry(id: String) {
        store.update { file -> file.copy(entries = file.entries.filterNot { it.id == id }) }
    }

    suspend fun setBudget(yearMonth: String, amountKrw: Long?) {
        store.update { file ->
            val next = file.budgets.toMutableMap()
            if (amountKrw == null || amountKrw <= 0L) next.remove(yearMonth) else next[yearMonth] = amountKrw
            file.copy(budgets = next)
        }
    }

    suspend fun addCategory(name: String, group: CategoryGroup) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty())
        store.update { file ->
            val category = Category(
                key = "custom-${UUID.randomUUID()}",
                labelEn = trimmed,
                labelZh = trimmed,
                group = group,
                sortOrder = 1_000 + file.categories.count { it.custom },
                custom = true,
            )
            file.copy(categories = file.categories + category)
        }
    }

    suspend fun deleteCategory(key: String): Boolean {
        val file = store.records.value
        val category = file.categories.firstOrNull { it.key == key } ?: return false
        if (!category.custom || file.entries.any { it.categoryKey == key }) return false
        store.update { current ->
            current.copy(categories = current.categories.filterNot { it.key == key })
        }
        return true
    }
}
