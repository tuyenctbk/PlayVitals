package com.example.system

import androidx.annotation.StringRes
import com.example.R
import com.example.data.model.GameItem
import com.example.data.model.GameSession

enum class GameSortMode(
    @param:StringRes val labelRes: Int
) {
    RECENT(R.string.sort_recent),
    MOST_PLAYED(R.string.sort_most_played),
    NAME_AZ(R.string.sort_name_az),
    BEST_SCORE(R.string.sort_best_score)
}

object GameLibraryFilter {

    fun filterAndSort(
        games: List<GameItem>,
        filterKey: String,
        searchQuery: String,
        sortMode: GameSortMode,
        favoritePackages: Set<String>,
        sessions: List<GameSession>
    ): List<GameItem> {
        val trimmedQuery = searchQuery.trim()
        val bestScoreByPkg = if (sortMode == GameSortMode.BEST_SCORE) {
            sessions.groupBy { it.packageName }
                .mapValues { (_, list) -> list.maxOfOrNull { it.overallScore } ?: 0 }
        } else {
            emptyMap()
        }

        val filtered = games.filter { game ->
            val matchesFilter = when (filterKey) {
                "ALL" -> true
                "FAVORITES" -> game.packageName in favoritePackages || game.isFavorite
                else -> game.tagList.contains(filterKey)
            }
            if (!matchesFilter) return@filter false
            if (trimmedQuery.isEmpty()) return@filter true

            game.displayName.contains(trimmedQuery, ignoreCase = true) ||
                game.title.contains(trimmedQuery, ignoreCase = true) ||
                game.tagList.any { it.contains(trimmedQuery, ignoreCase = true) }
        }

        return when (sortMode) {
            GameSortMode.RECENT -> filtered.sortedWith(
                compareByDescending<GameItem> { it.packageName in favoritePackages }
                    .thenByDescending { it.lastPlayedTimestamp }
                    .thenBy { it.displayName.lowercase() }
            )
            GameSortMode.MOST_PLAYED -> filtered.sortedWith(
                compareByDescending<GameItem> { it.totalPlaytimeMillis }
                    .thenByDescending { it.sessionCount }
                    .thenBy { it.displayName.lowercase() }
            )
            GameSortMode.NAME_AZ -> filtered.sortedBy { it.displayName.lowercase() }
            GameSortMode.BEST_SCORE -> filtered.sortedWith(
                compareByDescending<GameItem> { bestScoreByPkg[it.packageName] ?: 0 }
                    .thenByDescending { it.lastPlayedTimestamp }
                    .thenBy { it.displayName.lowercase() }
            )
        }
    }
}
