package app.onday.ledger

import java.time.Instant
import java.time.ZoneId

object LedgerCsv {
    fun write(entries: List<LedgerEntry>, labels: Map<String, String>, zone: ZoneId): String {
        val header = "date,kind,amount_krw,pocket,category,meal,place"
        val lines = entries.sortedBy { it.occurredAt }.map { entry ->
            val date = Instant.ofEpochMilli(entry.occurredAt).atZone(zone).toLocalDate()
            listOf(
                date.toString(),
                entry.kind.name,
                entry.amountKrw.toString(),
                entry.pocket.name,
                labels[entry.categoryKey] ?: entry.categoryKey,
                entry.meal?.name.orEmpty(),
                csvField(entry.merchant),
            ).joinToString(",")
        }
        return (listOf(header) + lines).joinToString("\n")
    }

    private fun csvField(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.any { it == ',' || it == '"' || it == '\n' }) "\"$escaped\"" else escaped
    }
}
