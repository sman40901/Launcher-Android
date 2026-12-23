package app.lawnchair.search.algorithms.data.units

import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale

/** A search query such as "10 km to miles". */
data class ConversionQuery(
    val value: BigDecimal,
    val from: MeasurementUnit,
    val to: MeasurementUnit,
) {
    companion object {
        private const val MAX_LENGTH = 80
        private val NUMBER_AND_UNITS = Regex("""([-+−]?[0-9][0-9.,]*|[-+−]?[.,][0-9]+)\s*(.+)""")
        private val SPACES = Regex("""\s+""")
        private val CONNECTORS = setOf("to", "in", "into", "as", "=", "->", "→")

        /** Returns null if [query] is anything else, for example the name of an app. */
        fun parse(query: String, locale: Locale): ConversionQuery? {
            if (query.length > MAX_LENGTH) return null
            val match = NUMBER_AND_UNITS.matchEntire(query.trim()) ?: return null
            val (number, units) = match.destructured
            val value = parseNumber(number, locale) ?: return null
            val (from, to) = parseUnits(units) ?: return null
            return ConversionQuery(value, from, to).takeIf { it.isPossible() }
        }

        /**
         * Splits the text into two units of the same kind, with an optional word between them. "in"
         * can be that word or an inch, so all ways to split the text are tried.
         */
        private fun parseUnits(text: String): Pair<MeasurementUnit, MeasurementUnit>? {
            val words = text.replace("->", " -> ").replace("→", " → ").replace("=", " = ").trim().split(SPACES)
            for (fromEnd in words.size - 1 downTo 1) {
                val from = MeasurementUnits.find(words.subList(0, fromEnd).joinToString(" "))
                if (from.isEmpty()) continue
                val rest = words.subList(fromEnd, words.size)
                val to = (if (rest.first().lowercase() in CONNECTORS) findUnits(rest.drop(1)) else emptyList())
                    .ifEmpty { findUnits(rest) }
                for (fromUnit in from) {
                    val toUnit = to.find { it.category == fromUnit.category } ?: continue
                    return fromUnit to toUnit
                }
            }
            return null
        }

        private fun findUnits(words: List<String>) = MeasurementUnits.find(words.joinToString(" "))

        /** Parses a number that is written with points or commas. */
        private fun parseNumber(text: String, locale: Locale): BigDecimal? {
            val digits = text.replace('−', '-')
            val lastSeparator = digits.indexOfLast { it == '.' || it == ',' }
            if (lastSeparator == -1) return digits.toBigDecimalOrNull()

            val separator = digits[lastSeparator]
            val hasBoth = '.' in digits && ',' in digits
            val isRepeated = digits.count { it == separator } > 1
            if (hasBoth && isRepeated) return null

            val isGrouping = if (hasBoth) {
                false
            } else {
                val groups = digits.trimStart('-', '+').split(separator)
                val looksGrouped = groups.first().length in 1..3 && groups.first() != "0" && groups.drop(1).all { it.length == 3 }
                if (isRepeated && !looksGrouped) return null
                isRepeated || (looksGrouped && DecimalFormatSymbols.getInstance(locale).groupingSeparator == separator)
            }
            val normalized = if (isGrouping) {
                digits.filter { it != separator }
            } else {
                digits.filter { (it != '.' && it != ',') || it == separator }.replace(separator, '.')
            }
            return normalized.toBigDecimalOrNull()
        }

        private fun ConversionQuery.isPossible() = when (from.category) {
            // Nothing is colder than absolute zero.
            UnitCategory.TEMPERATURE -> value + from.offset >= BigDecimal.ZERO

            else -> true
        }
    }
}
