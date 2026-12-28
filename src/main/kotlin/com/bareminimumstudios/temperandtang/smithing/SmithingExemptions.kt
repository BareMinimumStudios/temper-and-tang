package com.bareminimumstudios.temperandtang.smithing

/** Match recipe outputs, never ingredient IDs. Only a trailing wildcard within a namespace is valid. */
class SmithingExemptions private constructor(
    private val exact: Set<String>,
    private val prefixes: Set<String>
) {
    operator fun contains(id: String) = id in exact || prefixes.any { id.startsWith(it) }

    companion object {
        private val entry = Regex("[a-z0-9_.-]+:(?:[a-z0-9_./-]+[*]?|[*])")

        fun parse(setting: String, invalid: (String) -> Unit = {}): SmithingExemptions {
            val exact = mutableSetOf<String>()
            val prefixes = mutableSetOf<String>()
            for (part in setting.split(',')) {
                val id = part.trim()
                when {
                    id.isEmpty() -> continue
                    !entry.matches(id) -> invalid(id)
                    id.endsWith('*') -> prefixes.add(id.dropLast(1))
                    else -> exact.add(id)
                }
            }
            return SmithingExemptions(exact, prefixes)
        }
    }
}
