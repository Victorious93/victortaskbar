package com.victorious.taskbar.audio

/** What a spoken phrase asks for. */
sealed interface VoiceIntent {
    /** "open spotify", "launch camera": launch the best-matching app. */
    data class Open(val query: String) : VoiceIntent
    /** Anything else, or "search for x": open the start menu filtered by [query]. */
    data class Search(val query: String) : VoiceIntent
}

/** Pure parsing and app matching for push-to-talk, unit-tested on the JVM. */
object VoiceCommands {
    private val OPEN_VERBS = listOf("open up", "go to", "open", "launch", "start", "run", "show")
    private val SEARCH_VERBS = listOf("search for", "look for", "search", "find")

    fun parse(text: String): VoiceIntent? {
        val t = text.trim().lowercase().replace(Regex("\\s+"), " ").trimEnd('.', '!', '?')
        if (t.isBlank() || t in OPEN_VERBS || t in SEARCH_VERBS) return null
        OPEN_VERBS.firstOrNull { t.startsWith("$it ") }?.let { verb ->
            val rest = t.removePrefix(verb).trim().removePrefix("the ").removeSuffix(" app").trim()
            return if (rest.isBlank()) null else VoiceIntent.Open(rest)
        }
        SEARCH_VERBS.firstOrNull { t.startsWith("$it ") }?.let { verb ->
            val rest = t.removePrefix(verb).trim()
            return if (rest.isBlank()) null else VoiceIntent.Search(rest)
        }
        return VoiceIntent.Search(t)
    }

    private fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]+"), "")

    /**
     * Index of the label that best matches [query], or null. Order: exact, starts with,
     * contains (shortest label wins), then every spoken word found in the label.
     */
    fun bestMatch(query: String, labels: List<String>): Int? {
        val q = norm(query)
        if (q.isEmpty()) return null
        val normed = labels.map(::norm)
        normed.indexOfFirst { it == q }.takeIf { it >= 0 }?.let { return it }
        fun shortest(pred: (String) -> Boolean): Int? =
            normed.withIndex().filter { pred(it.value) }.minByOrNull { it.value.length }?.index
        shortest { it.startsWith(q) }?.let { return it }
        shortest { it.contains(q) }?.let { return it }
        val words = query.lowercase().split(Regex("\\s+")).map(::norm).filter { it.isNotEmpty() }
        if (words.size > 1) shortest { label -> words.all { label.contains(it) } }?.let { return it }
        return null
    }
}
