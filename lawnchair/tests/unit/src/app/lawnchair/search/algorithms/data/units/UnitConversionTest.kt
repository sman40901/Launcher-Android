package app.lawnchair.search.algorithms.data.units

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitConversionTest {

    private fun convert(query: String, locale: Locale = Locale.US): String? =
        ConversionQuery.parse(query, locale)?.let { UnitConverter.format(UnitConverter.convert(it), it.to, locale) }

    private fun check(vararg expected: Pair<String, String?>) {
        for ((query, result) in expected) assertEquals(query, result, convert(query))
    }

    @Test
    fun everyCategory() = check(
        "10 km to miles" to "6.213712 mi",
        "5 kg lb" to "11.023113 lb",
        "72 f in c" to "22.222222 °C",
        "1 gallon to liters" to "3.785412 l",
        "1 acre in m2" to "4046.856422 m²",
        "100 km/h to mph" to "62.137119 mph",
        "90 min to hours" to "1.5 h",
        "1 gib to mb" to "1073.741824 MB",
    )

    @Test
    fun temperatures() = check(
        "32 f to c" to "0 °C",
        "212°F in °C" to "100 °C",
        "-40 c to f" to "-40 °F",
        "0 k to c" to "-273.15 °C",
        "37 c f" to "98.6 °F",
        "20 degrees celsius to fahrenheit" to "68 °F",
        "-300 c to f" to null,
    )

    @Test
    fun inchesAndTheWordIn() = check(
        "10 in to cm" to "25.4 cm",
        "10 in in cm" to "25.4 cm",
        "10 in cm" to "25.4 cm",
        "1 ft in in" to "12 in",
        "2.54 cm in" to "1 in",
        "6 ' to \"" to "72 in",
    )

    @Test
    fun ouncesAreWeightOrVolume() = check(
        "8 oz to g" to "226.796185 g",
        "8 oz to ml" to "236.588237 ml",
        "8 fl oz to cups" to "1 cup",
    )

    @Test
    fun wordsOrderAndSpacing() = check(
        "10km to mi" to "6.213712 mi",
        "  10   KM   TO   Miles " to "6.213712 mi",
        "10km->mi" to "6.213712 mi",
        "10 km = mi" to "6.213712 mi",
        "500 square feet to square meters" to "46.45152 m²",
        "60 miles per hour in km/h" to "96.56064 km/h",
        "3 nautical miles to km" to "5.556 km",
    )

    @Test
    fun bitsAndBytes() = check(
        "100 Mb to MB" to "12.5 MB",
        "100 mb to gb" to "0.1 GB",
        "1 kb to b" to "125 B",
        "1 KB to bits" to "8000 bit",
        "1 tb to gib" to "931.322575 GiB",
    )

    @Test
    fun numbers() {
        check(
            "1,000 m to km" to "1 km",
            "1,234,567 m to km" to "1234.567 km",
            "1,234.5 m to km" to "1.2345 km",
            "1,5 km to m" to "1500 m",
            ".5 km to m" to "500 m",
            "0.125 km to m" to "125 m",
            "1.2.3 km to m" to null,
            "1,23,4 km to m" to null,
        )
        assertEquals("1000 m", convert("1 km in m", Locale.GERMANY))
        assertEquals("1500 m", convert("1,5 km in m", Locale.GERMANY))
        assertEquals("1000000 m", convert("1.000 km in m", Locale.GERMANY))
        assertEquals("6,213712 mi", convert("10 km in mi", Locale.GERMANY))
    }

    @Test
    fun largeAndSmallNumbers() = check(
        "1 nm to km" to "1E-12 km",
        "1 mm to km" to "0.000001 km",
        "3 g to t" to "0.000003 t",
        "1 pb to bits" to "8E15 bit",
        "0 km to mi" to "0 mi",
    )

    /** Searches for apps, equations and incomplete queries must not show a conversion. */
    @Test
    fun otherSearches() {
        val queries = listOf(
            "", " ", "maps", "2048", "10", "10 km", "10 km to", "10 km to kg", "km to miles", "7 zip", "1 password", "9 gag",
            "5 + 3", "5*3", "2 for 2", "360 security", "3 m", "24 h", "8 ball pool", "4 in a row", "1 to 1", "100 usd to eur",
            "10 km to miles please", "1e5 km to m", "99999".repeat(30) + " km to m",
        )
        for (query in queries) assertNull(query, convert(query))
    }

    @Test
    fun everyUnitCanBeFoundAndConvertedBack() {
        for (unit in MeasurementUnits.all) {
            for (name in unit.names + unit.exactNames + unit.symbol) {
                assertTrue("$name for ${unit.symbol}", unit in MeasurementUnits.find(name) || name in setOf("kb", "Kb"))
            }
        }
        for (category in UnitCategory.entries) {
            val units = MeasurementUnits.all.filter { it.category == category }
            for (from in units) {
                for (to in units) {
                    val there = UnitConverter.convert(ConversionQuery(1000.toBigDecimal(), from, to))
                    if (there.precision() < 6) continue
                    val back = UnitConverter.convert(ConversionQuery(there, to, from)).toDouble()
                    assertEquals("${from.symbol} to ${to.symbol}", 1000.0, back, 0.01)
                }
            }
        }
    }

    /** A name may mean two units, but only of different kinds. */
    @Test
    fun namesAreUnique() {
        for (unit in MeasurementUnits.all) {
            for (name in unit.names) {
                val same = MeasurementUnits.all.filter { name in it.names && it.category == unit.category }
                assertEquals(name, 1, same.size)
            }
        }
    }
}
