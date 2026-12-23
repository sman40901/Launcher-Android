package app.lawnchair.search.algorithms

import app.lawnchair.search.algorithms.FuzzyMatcher.Companion.NO_MATCH
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzyMatcherTest {

    private fun score(query: String, name: String) = FuzzyMatcher(query).score(name)

    private fun finds(vararg pairs: Pair<String, String>) {
        for ((query, name) in pairs) assertNotEquals("$query in $name", NO_MATCH, score(query, name))
    }

    private fun misses(vararg pairs: Pair<String, String>) {
        for ((query, name) in pairs) assertEquals("$query in $name", NO_MATCH, score(query, name))
    }

    /** The names have to come out in the given order, the best one first. */
    private fun ranks(query: String, vararg names: String) {
        val scores = names.map { score(query, it) }
        assertTrue("$query: $scores", scores.zipWithNext().all { (a, b) -> a > b } && scores.last() != NO_MATCH)
    }

    @Test
    fun exactName() {
        assertEquals(100, score("chrome", "Chrome"))
        assertEquals(100, score("PLAY store", "Play Store"))
        assertEquals(100, score("  vlc ", "VLC"))
    }

    @Test
    fun typingMistakes() = finds(
        "crome" to "Chrome",
        "chorme" to "Chrome",
        "chrrome" to "Chrome",
        "yuotube" to "YouTube",
        "watsapp" to "WhatsApp",
        "calender" to "Calendar",
        "settigns" to "Settings",
        "wethr" to "Weather",
        "calculater" to "Calculator",
    )

    @Test
    fun mistakesWhileTheNameIsNotComplete() = finds(
        "crom" to "Chrome",
        "whtas" to "WhatsApp",
        "instgr" to "Instagram",
        "wikiepd" to "Wikipedia",
    )

    @Test
    fun shortTextAllowsNoMistakes() = misses(
        "x" to "VLC",
        "vk" to "VLC",
        "ab" to "Clock",
    )

    @Test
    fun partOfTheName() = finds(
        "c" to "Chrome",
        "insta" to "Instagram",
        "tube" to "YouTube",
        "reader" to "Adobe Acrobat Reader",
    )

    @Test
    fun oneLetterFitsOnlyTheStart() = misses("r" to "Chrome", "e" to "Google Maps")

    @Test
    fun severalWords() = finds(
        "maps google" to "Google Maps",
        "goo ma" to "Google Maps",
        "micrsoft outlok" to "Microsoft Outlook",
        "you tube" to "YouTube",
        "playstore" to "Play Store",
        "what app" to "WhatsApp",
        "fdroid" to "F-Droid",
        "k9 mail" to "K-9 Mail",
    )

    @Test
    fun everyWordHasToFit() = misses(
        "google maps" to "Google Photos",
        "google maps" to "Google",
        "play music" to "Play Store",
    )

    @Test
    fun accents() {
        finds(
            "cafe" to "Café Réservé",
            "réservé" to "Cafe Reserve",
            "lodz" to "Łódź Bilety",
            "istanbul" to "İstanbul Kart",
            "strasse" to "Straße",
            "ελλαδα" to "Ελλάδα Νέα",
            "елка" to "Ёлка",
        )
        assertEquals(100, score("meteo france", "Météo-France"))
    }

    @Test
    fun otherScripts() = finds(
        "москава" to "Москва Метро",
        "карты" to "Яндекс Карты",
        "付宝" to "支付宝",
        "宝" to "支付宝",
        "ポケモソ" to "ポケモン スリープ",
        "카카오" to "카카오톡",
        "지도" to "네이버 지도",
        "متصف" to "متصفح الإنترنت",
        "חדשות" to "חדשות היום",
        "कैमरा" to "कैमरा",
        "แผนที" to "แผนที่",
    )

    @Test
    fun vowelSignsMatter() {
        // Hindi: "ki" and "ku" are different syllables.
        assertTrue(score("किताब", "किताब") > score("कुताब", "किताब"))
    }

    @Test
    fun betterFitsComeFirst() {
        ranks("google", "Google", "Google Maps")
        ranks("cal", "Cal", "Calendar", "Medical")
        ranks("chrome", "Chrome", "Chrome Beta", "MyChrome", "Chorme")
        ranks("chrme", "Chrome", "Chromecast")
    }

    @Test
    fun unrelatedNames() = misses(
        "zzzz" to "Amazon Shopping",
        "qwerty" to "Weather",
        "bicycle" to "Calculator",
        "pizza" to "Spotify",
    )

    @Test
    fun emptyTexts() = misses("" to "Chrome", "   " to "Chrome", "?!" to "Chrome", "chrome" to "", "chrome" to "—")

    @Test
    fun turkishPhone() {
        val before = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("tr"))
            assertEquals(100, score("INSTAGRAM", "Instagram"))
        } finally {
            Locale.setDefault(before)
        }
    }

    @Test
    fun scoreStaysInRange() {
        val texts = listOf("a", "ab", "abc", "abcd", "google maps", "a b c d e f g", "abcdefghijklmnop", "微信", "é", "🎵", "🎵 music")
        for (query in texts) for (name in texts) assertTrue(score(query, name) in 0..100)
        for (text in texts) assertEquals(100, score(text, text))
    }
}
