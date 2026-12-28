package dev.lsy.vinylscrobbler.data.search

import dev.lsy.vinylscrobbler.domain.model.SearchHit
import java.text.Normalizer
import java.util.Locale

// Discogs marks name variations with "*" and same-named artists with a number: "Slam (2)".
private val DISCOGS_MARKS = Regex("""\*|\s*\(\d{1,4}\)(?=,|\s|$)""")
private val COMBINING_MARKS = Regex("""\p{M}+""")
private val NOT_A_WORD = Regex("""[^\p{L}\p{N}]+""")

/** Splits the "Artist - Title" line of a Discogs hit into artist and title. */
internal fun splitSearchTitle(raw: String): Pair<String, String> {
    val artist = raw.substringBefore(" - ", missingDelimiterValue = "")
    return artist.replace(DISCOGS_MARKS, "").trim() to raw.substringAfter(" - ").trim()
}

/** Lower case, without accents and punctuation, so "Grönemeyer" and "gronemeyer" compare equal. */
internal fun normalizeForSearch(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
        .replace(NOT_A_WORD, " ")
        .trim()

/**
 * Discogs ranks by its own relevance, which buries a band under albums that merely carry its name.
 * Records by exactly the searched artist come first, then those containing every word, then the
 * rest. Within each group the order Discogs chose stays.
 */
internal fun rankHits(query: String, hits: List<SearchHit>): List<SearchHit> {
    val wanted = normalizeForSearch(query)
    if (wanted.isEmpty()) return hits.sortedBy { if (it.artist.equals(query.trim(), ignoreCase = true)) 0 else 1 }
    val words = wanted.split(" ")
    return hits.sortedBy { hit ->
        val artist = normalizeForSearch(hit.artist)
        val everything = "$artist ${normalizeForSearch(hit.title)}"
        when {
            artist == wanted -> 0
            words.all { it in everything } -> 1
            else -> 2
        }
    }
}
