package app.lawnchair.search.algorithms.data.units

import java.math.BigDecimal

enum class UnitCategory { LENGTH, WEIGHT, TEMPERATURE, VOLUME, AREA, SPEED, TIME, DATA }

/**
 * A unit that values can be converted from and to.
 *
 * A value is converted to the base unit of its [category] with `(value + offset) * factor / divisor`.
 *
 * @param symbol how the unit is shown in results.
 * @param names what users can type for this unit, in lower case.
 * @param exactNames names whose upper and lower case letters matter, such as "Mb" and "MB".
 */
class MeasurementUnit(
    val category: UnitCategory,
    val symbol: String,
    val factor: BigDecimal,
    val names: Set<String>,
    val exactNames: Set<String> = emptySet(),
    val divisor: BigDecimal = BigDecimal.ONE,
    val offset: BigDecimal = BigDecimal.ZERO,
)
