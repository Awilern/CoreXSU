package me.weishu.kernelsu.data.model

import java.text.Collator
import java.util.Locale

enum class RepoSort {
    UPDATED,
    NAME,
    STARS;
    /** Returns [modules] in this order; ties (and unknown star counts) fall back to newest release first. */
    fun sort(modules: List<RepoModule>, locale: Locale = Locale.getDefault()): List<RepoModule> {
        if (modules.isEmpty()) return modules
        return when (this) {
            UPDATED -> modules.sortedByDescending { it.latestReleaseEpoch }
            NAME -> {
                val collator = Collator.getInstance(locale)
                modules.sortedWith(compareBy(collator) { it.moduleName })
            }
            // Unknown counts (null) sort after every known count, including 0.
            STARS -> modules.sortedWith(
                compareByDescending<RepoModule> { it.stars ?: -1 }.thenByDescending { it.latestReleaseEpoch }
            )
        }
    }

    companion object {
        /**
         * Restores the saved order. New versions store the enum name; older ones stored the
         * ordinal of `UPDATED, CREATED, NAME, STARS`, which is migrated here (CREATED no
         * longer exists and falls back to UPDATED).
         */
        fun fromStored(name: String?, legacyOrdinal: Int?): RepoSort {
            name?.let { n -> entries.firstOrNull { it.name == n }?.let { return it } }
            return when (legacyOrdinal) {
                2 -> NAME
                3 -> STARS
                else -> UPDATED
            }
        }
    }
}
