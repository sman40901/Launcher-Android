package app.lawnchair.search.algorithms.data.units

import java.math.BigDecimal

/** All units that can be converted. Factors are exact, except where a unit has no exact definition. */
object MeasurementUnits {

    val all: List<MeasurementUnit> = buildList {
        // Base unit: meter
        with(UnitListBuilder(UnitCategory.LENGTH, this)) {
            unit("nm", "0.000000001", "nm, nanometer, nanometers, nanometre, nanometres")
            unit("µm", "0.000001", "µm, μm, um, micrometer, micrometers, micrometre, micrometres, micron, microns")
            unit("mm", "0.001", "mm, millimeter, millimeters, millimetre, millimetres")
            unit("cm", "0.01", "cm, centimeter, centimeters, centimetre, centimetres")
            unit("dm", "0.1", "dm, decimeter, decimeters, decimetre, decimetres")
            unit("m", "1", "m, meter, meters, metre, metres")
            unit("km", "1000", "km, kms, kilometer, kilometers, kilometre, kilometres")
            unit("in", "0.0254", "in, inch, inches, \", ″")
            unit("ft", "0.3048", "ft, foot, feet, ', ′")
            unit("yd", "0.9144", "yd, yds, yard, yards")
            unit("mi", "1609.344", "mi, mile, miles")
            unit("nmi", "1852", "nmi, nautical mile, nautical miles")
        }
        // Base unit: kilogram
        with(UnitListBuilder(UnitCategory.WEIGHT, this)) {
            unit("µg", "0.000000001", "µg, μg, ug, mcg, microgram, micrograms")
            unit("mg", "0.000001", "mg, milligram, milligrams")
            unit("g", "0.001", "g, gr, gram, grams, gramme, grammes")
            unit("kg", "1", "kg, kgs, kilo, kilos, kilogram, kilograms")
            unit("t", "1000", "t, tonne, tonnes, metric ton, metric tons")
            unit("oz", "0.028349523125", "oz, ounce, ounces")
            unit("lb", "0.45359237", "lb, lbs, pound, pounds")
            unit("st", "6.35029318", "st, stone, stones")
            unit("US ton", "907.18474", "ton, tons, us ton, us tons, short ton, short tons")
        }
        // Base unit: kelvin
        with(UnitListBuilder(UnitCategory.TEMPERATURE, this)) {
            unit("°C", "1", "c, °c, celsius, degree celsius, degrees celsius, degrees c, centigrade", offset = "273.15")
            unit("°F", "5", "f, °f, fahrenheit, degree fahrenheit, degrees fahrenheit, degrees f", divisor = "9", offset = "459.67")
            unit("K", "1", "k, kelvin, kelvins")
        }
        // Base unit: liter
        with(UnitListBuilder(UnitCategory.VOLUME, this)) {
            unit("ml", "0.001", "ml, milliliter, milliliters, millilitre, millilitres, cc")
            unit("cl", "0.01", "cl, centiliter, centiliters, centilitre, centilitres")
            unit("dl", "0.1", "dl, deciliter, deciliters, decilitre, decilitres")
            unit("l", "1", "l, liter, liters, litre, litres")
            unit("cm³", "0.001", "cm3, cm³, cm^3, cubic centimeter, cubic centimeters, cubic centimetre, cubic centimetres")
            unit("m³", "1000", "m3, m³, m^3, cubic meter, cubic meters, cubic metre, cubic metres")
            unit("in³", "0.016387064", "in3, in³, in^3, cu in, cubic inch, cubic inches")
            unit("ft³", "28.316846592", "ft3, ft³, ft^3, cu ft, cubic foot, cubic feet")
            unit("tsp", "0.00492892159375", "tsp, teaspoon, teaspoons")
            unit("tbsp", "0.01478676478125", "tbsp, tablespoon, tablespoons")
            unit("fl oz", "0.0295735295625", "fl oz, floz, oz, ounce, ounces, fluid ounce, fluid ounces")
            unit("cup", "0.2365882365", "cup, cups")
            unit("pt", "0.473176473", "pt, pts, pint, pints")
            unit("qt", "0.946352946", "qt, qts, quart, quarts")
            unit("gal", "3.785411784", "gal, gals, gallon, gallons, us gal, us gallon, us gallons")
            unit("UK pt", "0.56826125", "uk pt, uk pint, uk pints, imperial pint, imperial pints")
            unit("UK gal", "4.54609", "uk gal, uk gallon, uk gallons, imperial gallon, imperial gallons")
        }
        // Base unit: square meter
        with(UnitListBuilder(UnitCategory.AREA, this)) {
            unit("mm²", "0.000001", "mm2, mm², mm^2, sq mm, square millimeter, square millimeters, square millimetre, square millimetres")
            unit("cm²", "0.0001", "cm2, cm², cm^2, sq cm, square centimeter, square centimeters, square centimetre, square centimetres")
            unit("m²", "1", "m2, m², m^2, sqm, sq m, square meter, square meters, square metre, square metres")
            unit("km²", "1000000", "km2, km², km^2, sq km, square kilometer, square kilometers, square kilometre, square kilometres")
            unit("ha", "10000", "ha, hectare, hectares")
            unit("in²", "0.00064516", "in2, in², in^2, sq in, square inch, square inches")
            unit("ft²", "0.09290304", "ft2, ft², ft^2, sqft, sq ft, square foot, square feet")
            unit("yd²", "0.83612736", "yd2, yd², yd^2, sq yd, square yard, square yards")
            unit("mi²", "2589988.110336", "mi2, mi², mi^2, sq mi, square mile, square miles")
            unit("ac", "4046.8564224", "ac, acre, acres")
        }
        // Base unit: meter per second. Hours don't divide evenly, so those units have a divisor.
        with(UnitListBuilder(UnitCategory.SPEED, this)) {
            unit("m/s", "1", "m/s, mps, meter per second, meters per second, metre per second, metres per second")
            unit(
                "km/h",
                "1000",
                "km/h, kmh, kph, kmph, kilometer per hour, kilometers per hour, kilometre per hour, kilometres per hour",
                divisor = "3600",
            )
            unit("mph", "1609.344", "mph, mi/h, mile per hour, miles per hour", divisor = "3600")
            unit("kn", "1852", "kn, kt, kts, knot, knots", divisor = "3600")
            unit("ft/s", "0.3048", "ft/s, fps, foot per second, feet per second")
        }
        // Base unit: second. Months are left out because their length varies.
        with(UnitListBuilder(UnitCategory.TIME, this)) {
            unit("ms", "0.001", "ms, millisecond, milliseconds")
            unit("s", "1", "s, sec, secs, second, seconds")
            unit("min", "60", "min, mins, minute, minutes")
            unit("h", "3600", "h, hr, hrs, hour, hours")
            unit("d", "86400", "d, day, days")
            unit("wk", "604800", "wk, wks, week, weeks")
            unit("yr", "31536000", "y, yr, yrs, year, years")
        }
        // Base unit: byte. A bit is an eighth of a byte.
        with(UnitListBuilder(UnitCategory.DATA, this)) {
            unit("bit", "0.125", "bit, bits")
            unit("kbit", "125", "kbit, kbits, kilobit, kilobits", exact = "kb, Kb")
            unit("Mbit", "125000", "mbit, mbits, megabit, megabits", exact = "Mb")
            unit("Gbit", "125000000", "gbit, gbits, gigabit, gigabits", exact = "Gb")
            unit("B", "1", "b, byte, bytes")
            unit("KB", "1000", "kb, kilobyte, kilobytes", exact = "KB, kB")
            unit("MB", "1000000", "mb, megabyte, megabytes")
            unit("GB", "1000000000", "gb, gigabyte, gigabytes")
            unit("TB", "1000000000000", "tb, terabyte, terabytes")
            unit("PB", "1000000000000000", "pb, petabyte, petabytes")
            unit("KiB", "1024", "kib, kibibyte, kibibytes")
            unit("MiB", "1048576", "mib, mebibyte, mebibytes")
            unit("GiB", "1073741824", "gib, gibibyte, gibibytes")
            unit("TiB", "1099511627776", "tib, tebibyte, tebibytes")
        }
    }

    private val byName = all.flatMap { unit -> unit.names.map { it to unit } }.groupBy({ it.first }, { it.second })
    private val byExactName = all.flatMap { unit -> unit.exactNames.map { it to unit } }.groupBy({ it.first }, { it.second })

    /** Finds the units that [name] can mean. An ounce, for example, is both a weight and a volume. */
    fun find(name: String): List<MeasurementUnit> = byExactName[name] ?: byName[name.lowercase()].orEmpty()
}

private class UnitListBuilder(
    private val category: UnitCategory,
    private val units: MutableList<MeasurementUnit>,
) {
    fun unit(
        symbol: String,
        factor: String,
        names: String,
        exact: String = "",
        divisor: String = "1",
        offset: String = "0",
    ) {
        units += MeasurementUnit(
            category = category,
            symbol = symbol,
            factor = BigDecimal(factor),
            names = names.split(", ").toSet(),
            exactNames = exact.split(", ").filter { it.isNotEmpty() }.toSet(),
            divisor = BigDecimal(divisor),
            offset = BigDecimal(offset),
        )
    }
}
