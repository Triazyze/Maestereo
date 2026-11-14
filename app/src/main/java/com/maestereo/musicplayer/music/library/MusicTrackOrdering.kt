package com.maestereo.musicplayer.music.library

import com.maestereo.musicplayer.music.model.MusicTrack
import com.maestereo.musicplayer.music.search.SearchNormalizer
import java.util.Locale

internal val musicTrackComparator: Comparator<MusicTrack> = compareBy<MusicTrack> {
    SearchNormalizer.normalize(it.title)
}.thenBy {
    it.title.lowercase(Locale.ROOT)
}.thenBy {
    it.mediaId
}
