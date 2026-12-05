package com.github.livingwithhippos.nullseek.ui.lists

import com.github.livingwithhippos.nullseek.utils.detectFileTypeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistTest {
    private fun file(
        name: String,
        url: String = "https://x/$name",
        error: String? = null,
    ) = UnlockedFile(name, 1, if (error == null) url else "", null, detectFileTypeCategory(name), error = error)

    private fun subLines(playlist: String) = playlist.lines().filter { it.startsWith("#EXTVLCOPT") }

    @Test
    fun playlistKeepsTheListOrderAndSkipsFailures() {
        val playlist =
            buildM3u8Playlist(
                listOf(file("Ep10.mkv"), file("Ep2.mkv"), file("Ep3.mkv", error = "Infringing file (error 35)"), file("Ep1.mkv")),
                sortByName = false,
            )
        assertEquals(
            "#EXTM3U\n" +
                "#EXTINF:-1,Ep10.mkv\nhttps://x/Ep10.mkv\n" +
                "#EXTINF:-1,Ep2.mkv\nhttps://x/Ep2.mkv\n" +
                "#EXTINF:-1,Ep1.mkv\nhttps://x/Ep1.mkv\n",
            playlist,
        )
    }

    @Test
    fun playlistCanBeSortedNaturally() {
        val playlist = buildM3u8Playlist(listOf(file("Ep10.mkv"), file("Ep2.mkv"), file("Ep1.mkv")), sortByName = true)
        val names = playlist.lines().filter { it.startsWith("#EXTINF") }.map { it.substringAfter(',') }
        assertEquals(listOf("Ep1.mkv", "Ep2.mkv", "Ep10.mkv"), names)
    }

    @Test
    fun naturalOrderIgnoresCaseAndReadsNumbers() {
        val sorted = listOf("show S01E10", "Show S01E2", "SHOW S01E01", "show S02E01").sortedWith(naturalNameOrder)
        assertEquals(listOf("SHOW S01E01", "Show S01E2", "show S01E10", "show S02E01"), sorted)
        assertTrue(naturalNameOrder.compare("a", "B") < 0)
    }

    @Test
    fun playlistNameIsSafe() {
        assertEquals("Show_ S01_E02_.m3u8", playlistFileName("Show: S01/E02?"))
        assertEquals("playlist.m3u8", playlistFileName("  "))
    }

    @Test
    fun onlyMediaFilesBecomeEntries() {
        val playlist = buildM3u8Playlist(listOf(file("info.nfo"), file("Movie.mkv"), file("Movie.srt"), file("theme.mp3")), sortByName = false)
        val names = playlist.lines().filter { it.startsWith("#EXTINF") }.map { it.substringAfter(',') }
        assertEquals(listOf("Movie.mkv", "theme.mp3"), names)
    }

    @Test
    fun subtitlesAreLeftOutWhenTheOptionIsOff() {
        val playlist = buildM3u8Playlist(listOf(file("Movie.mkv"), file("Movie.srt")), sortByName = false)
        assertEquals(emptyList<String>(), subLines(playlist))
    }

    @Test
    fun subtitleGoesRightBeforeItsVideoLink() {
        val playlist = buildM3u8Playlist(listOf(file("Movie.mkv"), file("Movie.srt")), sortByName = false, includeSubtitles = true)
        assertEquals(
            "#EXTM3U\n" +
                "#EXTINF:-1,Movie.mkv\n#EXTVLCOPT:sub-file=https://x/Movie.srt\nhttps://x/Movie.mkv\n",
            playlist,
        )
    }

    @Test
    fun eachEpisodeGetsItsOwnSubtitle() {
        val playlist =
            buildM3u8Playlist(
                listOf(file("Show E01.mkv"), file("Show E02.mkv"), file("Show E02.en.srt"), file("Show E01.srt"), file("Show E10.srt")),
                sortByName = false,
                includeSubtitles = true,
            )
        assertEquals(
            listOf("#EXTVLCOPT:sub-file=https://x/Show E01.srt", "#EXTVLCOPT:sub-file=https://x/Show E02.en.srt"),
            subLines(playlist),
        )
    }

    @Test
    fun suffixMatchNeedsASeparator() {
        // "Show E1" must not take "Show E10"'s subtitle
        val playlist =
            buildM3u8Playlist(listOf(file("Show E1.mkv"), file("Show E2.mkv"), file("Show E10.srt")), sortByName = false, includeSubtitles = true)
        assertEquals(emptyList<String>(), subLines(playlist))
    }

    @Test
    fun aSingleVideoTakesTheSubtitleWhateverItsName() {
        val playlist =
            buildM3u8Playlist(listOf(file("movie.2024.mkv"), file("English.srt"), file("theme.mp3")), sortByName = false, includeSubtitles = true)
        assertEquals(listOf("#EXTVLCOPT:sub-file=https://x/English.srt"), subLines(playlist))
    }

    @Test
    fun failedSubtitlesAreNotUsed() {
        val playlist =
            buildM3u8Playlist(listOf(file("Movie.mkv"), file("Movie.srt", error = "Infringing file")), sortByName = false, includeSubtitles = true)
        assertEquals(emptyList<String>(), subLines(playlist))
    }

    @Test
    fun onlySubtitlesOrOtherFilesAreNotPlayable() {
        assertFalse(listOf(file("Movie.srt"), file("info.nfo"), file("Movie.mkv", error = "x")).any { it.isPlayableMedia })
        assertTrue(file("Movie.mkv").isPlayableMedia)
        assertTrue(file("song.flac").isPlayableMedia)
    }
}
