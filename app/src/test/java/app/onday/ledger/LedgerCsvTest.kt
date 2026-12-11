package app.onday.ledger

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class LedgerCsvTest {
    @Test
    fun quotesAPlaceThatContainsAComma() {
        val entry = LedgerEntry(
            id = "1",
            kind = EntryKind.EXPENSE,
            amountKrw = 8500,
            pocket = Pocket.CARD,
            categoryKey = "food",
            meal = Meal.LUNCH,
            merchant = "Cafe, Seoul",
            occurredAt = Instant.parse("2026-12-10T10:00:00Z").toEpochMilli(),
        )
        val csv = LedgerCsv.write(listOf(entry), mapOf("food" to "Food"), ZoneOffset.UTC)
        assertTrue(csv.lineSequence().first().startsWith("date,kind,amount_krw"))
        assertTrue(csv.contains("2026-12-10,EXPENSE,8500,CARD,Food,LUNCH,\"Cafe, Seoul\""))
    }
}
