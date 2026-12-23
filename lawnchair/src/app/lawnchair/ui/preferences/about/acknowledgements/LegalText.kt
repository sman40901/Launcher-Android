package app.lawnchair.ui.preferences.about.acknowledgements

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import app.lawnchair.ui.preferences.components.layout.PreferenceLayoutLazyColumn
import com.android.launcher3.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The licence texts of the app itself. The build copies them from the root of the repository.
 */
enum class LegalText(@StringRes val label: Int, @StringRes val summary: Int, val asset: String) {
    NOTICE(R.string.legal_notice, R.string.legal_notice_summary, "legal/NOTICE"),
    GPL(R.string.legal_gpl, R.string.legal_gpl_summary, "legal/COPYING"),
    APACHE(R.string.legal_apache, R.string.legal_apache_summary, "legal/LICENSE.txt"),
}

@Composable
fun LegalTextScreen(
    legalText: LegalText,
    modifier: Modifier = Modifier,
) {
    val assets = LocalContext.current.assets
    val paragraphs by produceState(emptyList<String>(), legalText) {
        value = withContext(Dispatchers.IO) {
            toParagraphs(assets.open(legalText.asset).bufferedReader().use { it.readText() })
        }
    }

    PreferenceLayoutLazyColumn(
        label = stringResource(id = legalText.label),
        modifier = modifier,
    ) {
        items(paragraphs) { paragraph ->
            Text(
                text = paragraph,
                // The texts are in English, also when the app is in a right-to-left language.
                style = MaterialTheme.typography.bodyMedium.copy(
                    textAlign = TextAlign.Left,
                    textDirection = TextDirection.Ltr,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * The texts have hard line breaks for a wide screen. Joins the lines of running text, and keeps the
 * breaks in titles, lists and other short lines.
 */
internal fun toParagraphs(text: String): List<String> = text
    .split(Regex("\\r?\\n[ \\t]*\\r?\\n"))
    .map { block -> block.lines().map { it.trim() }.filter { it.isNotEmpty() } }
    .filter { it.isNotEmpty() }
    .map { lines ->
        val isRunningText = lines.none { it.startsWith("- ") } && lines.any { it.length >= MIN_WRAPPED_LENGTH }
        lines.joinToString(if (isRunningText) " " else "\n")
    }

private const val MIN_WRAPPED_LENGTH = 50
