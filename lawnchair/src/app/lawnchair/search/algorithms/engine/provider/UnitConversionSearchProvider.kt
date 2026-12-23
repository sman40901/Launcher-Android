package app.lawnchair.search.algorithms.engine.provider

import android.content.Context
import app.lawnchair.preferences.PreferenceManager
import app.lawnchair.search.algorithms.data.Calculation
import app.lawnchair.search.algorithms.data.units.ConversionQuery
import app.lawnchair.search.algorithms.data.units.UnitConverter
import app.lawnchair.search.algorithms.engine.SearchProvider
import app.lawnchair.search.algorithms.engine.SearchResult
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Converts units in queries such as "10 km to miles". */
object UnitConversionSearchProvider : SearchProvider {

    override val id: String = "unit_conversion"

    override fun search(
        context: Context,
        query: String,
    ): Flow<List<SearchResult>> = flow {
        val isEnabled = PreferenceManager.getInstance(context).searchResultUnitConversion.get()
        val conversion = if (isEnabled) convert(query, Locale.getDefault()) else null
        emit(listOfNotNull(conversion?.let { SearchResult.UnitConversion(it) }))
    }

    private fun convert(query: String, locale: Locale): Calculation? {
        val conversion = ConversionQuery.parse(query, locale) ?: return null
        return Calculation(
            equation = query.trim(),
            result = UnitConverter.format(UnitConverter.convert(conversion), conversion.to, locale),
            isValid = true,
        )
    }
}
