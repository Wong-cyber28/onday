package app.onday.data

import app.onday.ledger.Category
import app.onday.ledger.CategoryGroup
import app.onday.ledger.DefaultCategories
import app.onday.ledger.EntryKind
import app.onday.ledger.LedgerEntry
import app.onday.ledger.Meal
import app.onday.ledger.Pocket
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LedgerFile(
    val categories: List<Category> = DefaultCategories.all,
    val entries: List<LedgerEntry> = emptyList(),
    val budgets: Map<String, Long> = emptyMap(),
)

class LedgerStore(private val file: File) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(readOrSeed())
    val records: StateFlow<LedgerFile> = state

    suspend fun update(block: (LedgerFile) -> LedgerFile) {
        mutex.withLock {
            val next = block(state.value)
            file.parentFile?.mkdirs()
            file.writeText(next.toJson())
            state.value = next
        }
    }

    private fun readOrSeed(): LedgerFile {
        if (!file.exists()) {
            val seeded = LedgerFile()
            file.parentFile?.mkdirs()
            file.writeText(seeded.toJson())
            return seeded
        }
        return runCatching { ledgerFileFromJson(file.readText()) }.getOrElse { LedgerFile() }
    }
}

private fun LedgerFile.toJson(): String {
    val root = JSONObject()
    val categoryArray = JSONArray()
    categories.forEach { category ->
        categoryArray.put(
            JSONObject()
                .put("key", category.key)
                .put("labelEn", category.labelEn)
                .put("labelZh", category.labelZh)
                .put("group", category.group.name)
                .put("sortOrder", category.sortOrder)
                .put("custom", category.custom),
        )
    }
    val entryArray = JSONArray()
    entries.forEach { entry ->
        entryArray.put(
            JSONObject()
                .put("id", entry.id)
                .put("kind", entry.kind.name)
                .put("amountKrw", entry.amountKrw)
                .put("pocket", entry.pocket.name)
                .put("counterPocket", entry.counterPocket?.name ?: JSONObject.NULL)
                .put("categoryKey", entry.categoryKey)
                .put("meal", entry.meal?.name ?: JSONObject.NULL)
                .put("merchant", entry.merchant)
                .put("notificationKey", entry.notificationKey ?: JSONObject.NULL)
                .put("occurredAt", entry.occurredAt),
        )
    }
    val budgetObject = JSONObject()
    budgets.forEach { (month, amount) -> budgetObject.put(month, amount) }
    root.put("categories", categoryArray)
    root.put("entries", entryArray)
    root.put("budgets", budgetObject)
    return root.toString()
}

private fun ledgerFileFromJson(text: String): LedgerFile {
    val root = JSONObject(text)
    val categories = root.getJSONArray("categories").let { array ->
        List(array.length()) { index -> array.getJSONObject(index).toCategory() }
    }
    val entries = root.getJSONArray("entries").let { array ->
        List(array.length()) { index -> array.getJSONObject(index).toEntry() }
    }
    val budgetObject = root.optJSONObject("budgets") ?: JSONObject()
    val budgets = budgetObject.keys().asSequence().associateWith { budgetObject.getLong(it) }
    return LedgerFile(
        categories = categories.ifEmpty { DefaultCategories.all },
        entries = entries,
        budgets = budgets,
    )
}

private fun JSONObject.toCategory(): Category = Category(
    key = getString("key"),
    labelEn = getString("labelEn"),
    labelZh = getString("labelZh"),
    group = CategoryGroup.valueOf(getString("group")),
    sortOrder = getInt("sortOrder"),
    custom = getBoolean("custom"),
)

private fun JSONObject.toEntry(): LedgerEntry = LedgerEntry(
    id = getString("id"),
    kind = EntryKind.valueOf(getString("kind")),
    amountKrw = getLong("amountKrw"),
    pocket = Pocket.valueOf(getString("pocket")),
    counterPocket = optionalString("counterPocket")?.let(Pocket::valueOf),
    categoryKey = optString("categoryKey"),
    meal = optionalString("meal")?.let(Meal::valueOf),
    merchant = optString("merchant"),
    notificationKey = optionalString("notificationKey"),
    occurredAt = getLong("occurredAt"),
)

private fun JSONObject.optionalString(name: String): String? {
    if (!has(name) || isNull(name)) return null
    return getString(name)
}
