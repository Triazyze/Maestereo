package com.maestereo.musicplayer.music.search

import com.maestereo.musicplayer.music.model.MusicTrack

class MusicSearchEngine {
    fun createIndex(tracks: List<MusicTrack>): MusicSearchIndex =
        MusicSearchIndex(tracks.map { track -> IndexedTrack(track, searchableFields(track)) })

    fun search(tracks: List<MusicTrack>, query: String): List<MusicTrack> =
        createIndex(tracks).search(query)

    private fun searchableFields(track: MusicTrack): List<SearchField> = buildList {
        add(SearchField(track.title, TITLE_WEIGHT))
        add(SearchField(track.filename, FILENAME_WEIGHT))
        track.artist?.let { add(SearchField(it, ARTIST_WEIGHT)) }
        track.album?.let { add(SearchField(it, ALBUM_WEIGHT)) }
        track.genre?.let { add(SearchField(it, GENRE_WEIGHT)) }
        track.folderSegments.forEach { add(SearchField(it, FOLDER_WEIGHT)) }
    }

    inner class MusicSearchIndex internal constructor(
        private val indexedTracks: List<IndexedTrack>,
    ) {
        fun search(query: String): List<MusicTrack> {
            val normalizedQuery = SearchNormalizer.normalize(query)
            if (normalizedQuery.isEmpty()) return indexedTracks.map(IndexedTrack::track)

            return rankedMatches(query).map(SearchResult::track)
        }

        fun rankedMatches(query: String): List<SearchResult> {
            val normalizedQuery = SearchNormalizer.normalize(query)
            if (normalizedQuery.isEmpty()) return emptyList()

            val queryTokens = normalizedQuery.split(' ')
            val maximumScore = queryTokens.size * MAXIMUM_TOKEN_SCORE
            return indexedTracks
                .mapNotNull { indexedTrack ->
                    score(indexedTrack, normalizedQuery, queryTokens)?.let { score ->
                        SearchResult(
                            track = indexedTrack.track,
                            score = (score * PERCENTAGE_SCALE / maximumScore)
                                .coerceAtLeast(MINIMUM_DIRECT_MATCH_SCORE)
                                .coerceAtMost(PERCENTAGE_SCALE),
                            rankingScore = score,
                        )
                    }
                }
                .sortedWith(
                    compareByDescending<SearchResult> { it.rankingScore }
                        .thenBy { SearchNormalizer.normalize(it.track.title) }
                        .thenBy { it.track.mediaId },
                )
        }

        fun fuzzyMatches(query: String): List<SearchResult> {
            val normalizedQuery = SearchNormalizer.normalize(query)
            if (normalizedQuery.isEmpty()) return emptyList()

            return indexedTracks
                .map { indexedTrack ->
                    val score = fuzzyScore(indexedTrack, normalizedQuery)
                    SearchResult(indexedTrack.track, score, score)
                }
                .sortedWith(
                    compareByDescending<SearchResult> { it.rankingScore }
                        .thenBy { SearchNormalizer.normalize(it.track.title) }
                        .thenBy { it.track.mediaId },
                )
        }
    }

    private fun score(
        indexedTrack: IndexedTrack,
        normalizedQuery: String,
        queryTokens: List<String>,
    ): Int? {
        val fields = indexedTrack.searchableFields
        val tokenScore = queryTokens.sumOf { token ->
            val bestScore = fields.maxOfOrNull { field -> field.scoreFor(token) } ?: return null
            if (bestScore == 0) return null
            bestScore
        }
        val phraseScore = if (queryTokens.size > 1) {
            fields.maxOfOrNull { field -> field.phraseScoreFor(normalizedQuery) } ?: 0
        } else {
            0
        }
        return tokenScore + phraseScore
    }

    internal data class IndexedTrack(
        val track: MusicTrack,
        val searchableFields: List<SearchField>,
    )

    internal inner class SearchField(
        val value: String,
        val weight: Int,
    ) {
        private val normalizedValue = SearchNormalizer.normalize(value)

        fun scoreFor(token: String): Int = when {
            normalizedValue == token -> weight + EXACT_MATCH_BONUS
            normalizedValue.contains(token) -> weight
            else -> 0
        }

        fun phraseScoreFor(query: String): Int =
            if (normalizedValue == query) EXACT_PHRASE_BONUS
            else if (normalizedValue.contains(query)) PHRASE_MATCH_BONUS
            else 0

        fun fuzzyScoreFor(queryToken: String): Double =
            normalizedValue
                .split(' ')
                .filter(String::isNotBlank)
                .maxOfOrNull { value -> similarity(queryToken, value) * weight }
                ?: 0.0

        fun compactFuzzyScoreFor(compactQuery: String): Double =
            similarity(compactQuery, normalizedValue.replace(" ", "")) * weight
    }

    data class SearchResult(
        val track: MusicTrack,
        val score: Int,
        internal val rankingScore: Int,
    )

    private fun fuzzyScore(indexedTrack: IndexedTrack, normalizedQuery: String): Int {
        val queryTokens = normalizedQuery.split(' ')
        val tokenScore = queryTokens
            .map { token ->
                indexedTrack.searchableFields.maxOf { field -> field.fuzzyScoreFor(token) }
            }
            .average()
        val compactQuery = normalizedQuery.replace(" ", "")
        val compactScore = indexedTrack.searchableFields.maxOf { field ->
            field.compactFuzzyScoreFor(compactQuery)
        }
        return maxOf(tokenScore, compactScore).toInt().coerceIn(0, PERCENTAGE_SCALE)
    }

    private fun similarity(first: String, second: String): Double {
        if (first.isEmpty() || second.isEmpty()) return 0.0
        if (first == second) return 1.0

        val previousRow = IntArray(second.length + 1) { it }
        val currentRow = IntArray(second.length + 1)
        first.forEachIndexed { firstIndex, firstCharacter ->
            currentRow[0] = firstIndex + 1
            second.forEachIndexed { secondIndex, secondCharacter ->
                currentRow[secondIndex + 1] = minOf(
                    currentRow[secondIndex] + 1,
                    previousRow[secondIndex + 1] + 1,
                    previousRow[secondIndex] + if (firstCharacter == secondCharacter) 0 else 1,
                )
            }
            currentRow.copyInto(previousRow)
        }
        return 1.0 - previousRow[second.length].toDouble() / maxOf(first.length, second.length)
    }

    private companion object {
        const val TITLE_WEIGHT = 100
        const val FILENAME_WEIGHT = 90
        const val ARTIST_WEIGHT = 85
        const val ALBUM_WEIGHT = 75
        const val GENRE_WEIGHT = 65
        const val FOLDER_WEIGHT = 55
        const val EXACT_MATCH_BONUS = 20
        const val PHRASE_MATCH_BONUS = 25
        const val EXACT_PHRASE_BONUS = 50
        const val MAXIMUM_TOKEN_SCORE = TITLE_WEIGHT + EXACT_MATCH_BONUS
        const val MINIMUM_DIRECT_MATCH_SCORE = 60
        const val PERCENTAGE_SCALE = 100
    }
}
