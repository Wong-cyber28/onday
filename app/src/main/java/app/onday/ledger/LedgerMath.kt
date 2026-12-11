package app.onday.ledger

enum class EntryKind {
    EXPENSE,
    INCOME,
    REFUND,
    TRANSFER,
}

enum class Pocket {
    CARD,
    CASH,
}

enum class Meal {
    BREAKFAST,
    LUNCH,
    DINNER,
    LATE,
}

data class LedgerEntry(
    val id: String,
    val kind: EntryKind,
    val amountKrw: Long,
    val pocket: Pocket,
    val counterPocket: Pocket? = null,
    val categoryKey: String = "",
    val meal: Meal? = null,
    val merchant: String = "",
    val notificationKey: String? = null,
    val occurredAt: Long = 0L,
)

data class MonthTotals(
    val expenseKrw: Long,
    val incomeKrw: Long,
    val balanceKrw: Long,
)

object LedgerMath {
    fun accept(existing: List<LedgerEntry>, incoming: LedgerEntry): List<LedgerEntry> {
        require(incoming.amountKrw > 0) { "Amount must be a positive number of won." }
        if (incoming.kind == EntryKind.TRANSFER) {
            require(incoming.counterPocket != null && incoming.counterPocket != incoming.pocket) {
                "A cash withdrawal moves money between card and cash."
            }
        }
        val key = incoming.notificationKey
        if (key != null && existing.any { it.notificationKey == key }) {
            return existing
        }
        return existing + incoming
    }

    fun monthTotals(entries: List<LedgerEntry>): MonthTotals {
        var expense = 0L
        var income = 0L
        for (entry in entries) {
            when (entry.kind) {
                EntryKind.EXPENSE -> expense += entry.amountKrw
                EntryKind.REFUND -> expense -= entry.amountKrw
                EntryKind.INCOME -> income += entry.amountKrw
                EntryKind.TRANSFER -> Unit
            }
        }
        return MonthTotals(
            expenseKrw = expense,
            incomeKrw = income,
            balanceKrw = income - expense,
        )
    }

    fun pocketBalances(entries: List<LedgerEntry>): Map<Pocket, Long> {
        val balances = mutableMapOf(Pocket.CARD to 0L, Pocket.CASH to 0L)
        for (entry in entries) {
            when (entry.kind) {
                EntryKind.EXPENSE -> adjust(balances, entry.pocket, -entry.amountKrw)
                EntryKind.INCOME, EntryKind.REFUND -> adjust(balances, entry.pocket, entry.amountKrw)
                EntryKind.TRANSFER -> {
                    adjust(balances, entry.pocket, -entry.amountKrw)
                    adjust(balances, entry.counterPocket!!, entry.amountKrw)
                }
            }
        }
        return balances
    }

    fun budgetLeft(budgetKrw: Long, entries: List<LedgerEntry>): Long {
        return budgetKrw - monthTotals(entries).expenseKrw
    }

    fun expenseByCategory(entries: List<LedgerEntry>): Map<String, Long> {
        val sums = linkedMapOf<String, Long>()
        for (entry in entries) {
            when (entry.kind) {
                EntryKind.EXPENSE ->
                    sums[entry.categoryKey] = sums.getOrDefault(entry.categoryKey, 0L) + entry.amountKrw
                EntryKind.REFUND ->
                    sums[entry.categoryKey] = sums.getOrDefault(entry.categoryKey, 0L) - entry.amountKrw
                EntryKind.INCOME, EntryKind.TRANSFER -> Unit
            }
        }
        return sums.filterValues { it != 0L }
    }

    fun incomeByCategory(entries: List<LedgerEntry>): Map<String, Long> {
        val sums = linkedMapOf<String, Long>()
        for (entry in entries) {
            if (entry.kind == EntryKind.INCOME) {
                sums[entry.categoryKey] = sums.getOrDefault(entry.categoryKey, 0L) + entry.amountKrw
            }
        }
        return sums.filterValues { it != 0L }
    }

    fun suggestMeal(hour: Int): Meal {
        require(hour in 0..23)
        return when (hour) {
            in 5..10 -> Meal.BREAKFAST
            in 11..15 -> Meal.LUNCH
            in 16..21 -> Meal.DINNER
            else -> Meal.LATE
        }
    }

    private fun adjust(balances: MutableMap<Pocket, Long>, pocket: Pocket, delta: Long) {
        balances[pocket] = balances.getValue(pocket) + delta
    }
}
