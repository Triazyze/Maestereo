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
        if (normalizedQuery.isEmpty()) return indexedTracks.map(IndexedTrack::track).sortedWith(trackOrder)

        val queryTokens = normalizedQuery.split(' ')
            return indexedTracks
                .mapNotNull { indexedTrack ->
                    score(indexedTrack, normalizedQuery, queryTokens)?.let { score ->
                        SearchMatch(indexedTrack.track, score)
                    }
                }
                .sortedWith(
                    compareByDescending<SearchMatch> { it.score }
                        .thenBy { SearchNormalizer.normalize(it.track.title) }
                        .thenBy { it.track.mediaId },
                )
                .map(SearchMatch::track)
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

    internal data class SearchField(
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
    }

    private data class SearchMatch(
        val track: MusicTrack,
        val score: Int,
    )

    private companion object {
        val trackOrder = compareBy<MusicTrack>({ SearchNormalizer.normalize(it.title) }, { it.mediaId })

        const val TITLE_WEIGHT = 100
        const val FILENAME_WEIGHT = 90
        const val ARTIST_WEIGHT = 85
        const val ALBUM_WEIGHT = 75
        const val GENRE_WEIGHT = 65
        const val FOLDER_WEIGHT = 55
        const val EXACT_MATCH_BONUS = 20
        const val PHRASE_MATCH_BONUS = 25
        const val EXACT_PHRASE_BONUS = 50
    }
}
