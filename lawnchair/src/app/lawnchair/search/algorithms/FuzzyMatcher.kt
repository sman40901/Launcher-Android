package app.lawnchair.search.algorithms

import java.text.Normalizer
import java.util.Locale
import kotlin.math.min

/**
 * Compares app names with what the user typed, and forgives small mistakes.
 *
 * Both texts are split into words, without upper case, accents and punctuation. Every typed word has
 * to fit a word of the name: the whole word, its start, a part of it, or one of the first two with a
 * few typing mistakes. The order of the words does not matter. The texts are also compared without
 * the spaces, so that "you tube" finds "YouTube".
 *
 * Create one matcher for each query and use it for all names.
 */
class FuzzyMatcher(query: String) {
    private val queryWords = words(query)
    private val joinedQuery = queryWords.joinToString("")

    /**
     * Returns how well the name fits, from 1 to 100, or [NO_MATCH].
     */
    fun score(name: String): Int {
        if (queryWords.isEmpty()) return NO_MATCH
        val nameWords = words(name)
        if (nameWords.isEmpty()) return NO_MATCH

        val byWords = scoreWords(nameWords)
        if (queryWords.size == 1 && nameWords.size == 1) return byWords
        val joined = scoreWord(joinedQuery, nameWords.joinToString(""), allowInside = false)
        return maxOf(byWords, if (joined == NO_MATCH) NO_MATCH else joined - JOINED_PENALTY)
    }

    private fun scoreWords(nameWords: List<String>): Int {
        var total = 0
        for (queryWord in queryWords) {
            val best = nameWords.maxOf { scoreWord(queryWord, it, allowInside = true) }
            if (best == NO_MATCH) return NO_MATCH
            total += best * queryWord.length
        }
        // Prefers "Google" to "Google Maps" when the user types "google".
        val extraWords = (nameWords.size - queryWords.size).coerceIn(0, MAX_EXTRA_WORDS_PENALTY)
        return total / joinedQuery.length - extraWords
    }

    private fun scoreWord(typed: String, word: String, allowInside: Boolean): Int {
        if (word == typed) return EXACT
        if (word.startsWith(typed)) return START
        if (allowInside && (typed.length > 1 || Character.isIdeographic(typed[0].code)) && word.contains(typed)) return INSIDE

        val maxMistakes = maxMistakes(typed.length)
        if (maxMistakes == 0 || word.length < typed.length - maxMistakes) return NO_MATCH
        // Letters after this point can only belong to a part of the word that is not typed yet.
        val compared = word.take(typed.length + maxMistakes)
        val distances = distancesToStarts(typed, compared)

        val toWord = if (compared.length == word.length) distances[word.length] else Int.MAX_VALUE
        if (toWord <= maxMistakes) return WITH_MISTAKES - toWord * MISTAKE_PENALTY
        val toStart = distances.min()
        if (toStart <= maxMistakesInStart(typed.length)) return START_WITH_MISTAKES - toStart * MISTAKE_PENALTY
        return NO_MATCH
    }

    companion object {
        const val NO_MATCH = 0

        private const val EXACT = 100
        private const val START = 95
        private const val INSIDE = 85
        private const val WITH_MISTAKES = 80
        private const val START_WITH_MISTAKES = 60
        private const val MISTAKE_PENALTY = 8
        private const val JOINED_PENALTY = 2
        private const val MAX_EXTRA_WORDS_PENALTY = 4

        private fun maxMistakes(length: Int) = when {
            length < 3 -> 0
            length < 5 -> 1
            length < 9 -> 2
            else -> 3
        }

        /** Many words have a similar start, so this is stricter. */
        private fun maxMistakesInStart(length: Int) = when {
            length < 4 -> 0
            length < 8 -> 1
            else -> 2
        }

        /**
         * Returns the number of mistakes between the typed text and the first 0, 1, 2… letters of the
         * word. A mistake is a wrong, missing or extra letter, or two swapped neighbours.
         */
        private fun distancesToStarts(typed: String, word: String): IntArray {
            var beforePrevious = IntArray(word.length + 1)
            var previous = IntArray(word.length + 1) { it }
            var current = IntArray(word.length + 1)
            for (i in 1..typed.length) {
                current[0] = i
                for (j in 1..word.length) {
                    val replaced = previous[j - 1] + if (typed[i - 1] == word[j - 1]) 0 else 1
                    var best = min(replaced, min(previous[j], current[j - 1]) + 1)
                    if (i > 1 && j > 1 && typed[i - 1] == word[j - 2] && typed[i - 2] == word[j - 1]) {
                        best = min(best, beforePrevious[j - 2] + 1)
                    }
                    current[j] = best
                }
                val unused = beforePrevious
                beforePrevious = previous
                previous = current
                current = unused
            }
            return previous
        }

        internal fun words(text: String): List<String> {
            val result = mutableListOf<String>()
            val word = StringBuilder()
            for (char in simplify(text)) {
                if (char.isLetterOrDigit() || char.isSurrogate() || isMark(char)) {
                    word.append(char)
                } else if (word.isNotEmpty()) {
                    result += word.toString()
                    word.clear()
                }
            }
            if (word.isNotEmpty()) result += word.toString()
            return result
        }

        private fun simplify(text: String): String {
            val lower = text.lowercase(Locale.ROOT)
            if (lower.all { it.code < 128 }) return lower
            val simple = StringBuilder(lower.length)
            for (char in Normalizer.normalize(lower, Normalizer.Form.NFKD)) {
                when {
                    isAccent(char) -> Unit
                    else -> simple.append(PLAIN_LETTERS[char] ?: char)
                }
            }
            // Puts the letters that are more than a letter with an accent, such as Korean ones, together again.
            return Normalizer.normalize(simple, Normalizer.Form.NFC)
        }

        /** Signs that people often leave out. The vowel signs of other scripts, such as Hindi, are not among them. */
        private fun isAccent(char: Char) = isMark(char) &&
            (char in '\u0300'..'\u036F' || char in '\u0591'..'\u05C7' || char in '\u064B'..'\u0655')

        private fun isMark(char: Char) = when (Character.getType(char).toByte()) {
            Character.NON_SPACING_MARK, Character.COMBINING_SPACING_MARK, Character.ENCLOSING_MARK -> true
            else -> false
        }

        /** Letters that Unicode does not see as a plain letter with an accent. */
        private val PLAIN_LETTERS = mapOf(
            'ł' to "l",
            'ø' to "o",
            'đ' to "d",
            'ı' to "i",
            'ß' to "ss",
            'æ' to "ae",
            'œ' to "oe",
        )
    }
}
