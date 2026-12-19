package com.bareminimumstudios.temperandtang.smithing

/** Build searchable text once per open picker, including localized ingredient names. */
class PatternSearch(name: String, id: String, ingredients: String) {
    companion object {
        private val separators = Regex("[\\s_]+")
        fun tokens(text: String) = text.lowercase().split(separators).filter(String::isNotEmpty).distinct()
    }

    private val words = tokens(name)
    private val title = words.joinToString(" ")
    private val key = id.lowercase().replace('_', ' ')
    private val materials = ingredients.lowercase()

    fun rank(terms: List<String>): Int? = when {
        terms.size == words.size && words.containsAll(terms) -> 0
        terms.all(title::contains) -> 1
        terms.all { it in title || it in key } -> 2
        terms.all { it in title || it in key || it in materials } -> 3
        else -> null
    }
}
