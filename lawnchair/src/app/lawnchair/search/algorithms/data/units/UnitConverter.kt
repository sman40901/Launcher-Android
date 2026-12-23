package app.lawnchair.search.algorithms.data.units

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object UnitConverter {
    private const val MAX_DECIMALS = 6
    private val PRECISION = MathContext.DECIMAL128
    private val SMALL_NUMBER_PRECISION = MathContext(MAX_DECIMALS, RoundingMode.HALF_UP)
    private val LONG_NUMBER = BigDecimal("1e15")
    private val SHORT_NUMBER = BigDecimal("1e-9")

    fun convert(query: ConversionQuery): BigDecimal {
        val (value, from, to) = query
        val inBaseUnit = (value + from.offset) * from.factor
        // Dividing only once keeps results such as 32 °F = 0 °C exact.
        val numerator = inBaseUnit * to.divisor
        val denominator = from.divisor * to.factor
        return round(numerator.divide(denominator, PRECISION) - to.offset)
    }

    /** Formats a result with its unit, for example "6.213712 mi". */
    fun format(value: BigDecimal, unit: MeasurementUnit, locale: Locale): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val size = value.abs()
        val isPlain = value.signum() == 0 || (size < LONG_NUMBER && size >= SHORT_NUMBER)
        val pattern = if (isPlain) "0.${"#".repeat(MAX_DECIMALS + 9)}" else "0.######E0"
        return "${DecimalFormat(pattern, symbols).format(value)} ${unit.symbol}"
    }

    private fun round(value: BigDecimal): BigDecimal {
        val rounded = if (value.abs() >= BigDecimal.ONE) {
            value.setScale(MAX_DECIMALS, RoundingMode.HALF_UP)
        } else {
            // Numbers this close to zero are only left over from rounding.
            value.setScale(PRECISION.precision - MAX_DECIMALS, RoundingMode.HALF_UP).round(SMALL_NUMBER_PRECISION)
        }
        return if (rounded.signum() == 0) BigDecimal.ZERO else rounded.stripTrailingZeros()
    }
}
