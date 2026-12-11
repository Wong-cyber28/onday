package app.onday.ledger

import org.junit.Assert.assertEquals
import org.junit.Test

class LedgerMathTest {
    @Test
    fun monthExpenseIsTheSumOfCardAndCashSpending() {
        val entries = listOf(
            expense("lunch", 8_500, Pocket.CARD),
            expense("bus", 1_500, Pocket.CASH),
        )
        assertEquals(10_000L, LedgerMath.monthTotals(entries).expenseKrw)
    }

    @Test
    fun refundLowersExpenseAndReturnsMoneyToTheCard() {
        val entries = listOf(
            expense("shirt", 30_000, Pocket.CARD),
            LedgerEntry("refund", EntryKind.REFUND, 30_000, Pocket.CARD, categoryKey = "shopping"),
        )
        val totals = LedgerMath.monthTotals(entries)
        assertEquals(0L, totals.expenseKrw)
        assertEquals(0L, totals.incomeKrw)
        assertEquals(0L, LedgerMath.pocketBalances(entries).getValue(Pocket.CARD))
    }

    @Test
    fun allowanceIsIncomeAndDoesNotCountAsSpending() {
        val entries = listOf(
            LedgerEntry("allowance", EntryKind.INCOME, 1_000_000, Pocket.CARD, categoryKey = "allowance"),
            expense("rent", 400_000, Pocket.CARD),
        )
        val totals = LedgerMath.monthTotals(entries)
        assertEquals(1_000_000L, totals.incomeKrw)
        assertEquals(400_000L, totals.expenseKrw)
        assertEquals(600_000L, totals.balanceKrw)
    }

    @Test
    fun cashWithdrawalIsNotSpending() {
        val entries = listOf(
            LedgerEntry(
                id = "atm",
                kind = EntryKind.TRANSFER,
                amountKrw = 50_000,
                pocket = Pocket.CARD,
                counterPocket = Pocket.CASH,
            ),
            expense("kimbap", 4_000, Pocket.CASH),
        )
        assertEquals(4_000L, LedgerMath.monthTotals(entries).expenseKrw)
        val pockets = LedgerMath.pocketBalances(entries)
        assertEquals(-50_000L, pockets.getValue(Pocket.CARD))
        assertEquals(46_000L, pockets.getValue(Pocket.CASH))
    }

    @Test
    fun theSameBankNotificationIsRecordedOnce() {
        val first = expense("cafe", 6_000, Pocket.CARD, notificationKey = "hana-100")
        val stored = LedgerMath.accept(listOf(first), first.copy(id = "duplicate"))
        assertEquals(1, stored.size)
        assertEquals(6_000L, LedgerMath.monthTotals(stored).expenseKrw)
    }

    @Test
    fun budgetLeftShrinksOnlyWhenMoneyIsSpent() {
        val entries = listOf(
            LedgerEntry("pay", EntryKind.INCOME, 500_000, Pocket.CARD),
            expense("dinner", 12_000, Pocket.CARD),
        )
        assertEquals(88_000L, LedgerMath.budgetLeft(100_000, entries))
    }

    @Test
    fun refundsReduceTheCategoryTheyBelongTo() {
        val entries = listOf(
            expense("lunch", 8_000, Pocket.CARD),
            LedgerEntry("refund", EntryKind.REFUND, 3_000, Pocket.CARD, categoryKey = "food"),
            expense("bus", 1_500, Pocket.CARD).copy(categoryKey = "transport"),
        )
        assertEquals(mapOf("food" to 5_000L, "transport" to 1_500L), LedgerMath.expenseByCategory(entries))
    }

    @Test
    fun incomeIsGroupedApartFromSpending() {
        val entries = listOf(
            LedgerEntry("pay", EntryKind.INCOME, 400_000, Pocket.CARD, categoryKey = "allowance"),
            expense("lunch", 8_000, Pocket.CARD),
        )
        assertEquals(mapOf("allowance" to 400_000L), LedgerMath.incomeByCategory(entries))
        assertEquals(mapOf("food" to 8_000L), LedgerMath.expenseByCategory(entries))
    }

    @Test
    fun mealFollowsTheHourAndCanBeOverriddenByTheCaller() {
        assertEquals(Meal.BREAKFAST, LedgerMath.suggestMeal(8))
        assertEquals(Meal.LUNCH, LedgerMath.suggestMeal(12))
        assertEquals(Meal.DINNER, LedgerMath.suggestMeal(19))
        assertEquals(Meal.LATE, LedgerMath.suggestMeal(23))
    }

    private fun expense(
        id: String,
        amountKrw: Long,
        pocket: Pocket,
        notificationKey: String? = null,
    ) = LedgerEntry(
        id = id,
        kind = EntryKind.EXPENSE,
        amountKrw = amountKrw,
        pocket = pocket,
        categoryKey = "food",
        notificationKey = notificationKey,
    )
}
