package com.filmex.app

import com.filmex.app.data.model.*
import com.filmex.app.following.*
import org.junit.Test
import org.junit.Assert.*

class FollowingTest {
    private val item = Series(8,"serie","سریال","",2024,0.0,0.0,null,"","",emptyList(),emptyList())
    private fun season(id:Int, vararg ids:Int) = Season(id,"فصل $id",
        ids.map { Episode(it,"قسمت $it","",null,"",emptyList()) })
    private val show = Subscription(item, chapters(listOf(season(1,1,2)))!!,1)
    @Test fun baselineAndMetadataNeverSendDuplicates() {
        val edited = chapters(listOf(season(1,2,1)))!!
        assertTrue(show.refresh(edited,10)!!.second.isEmpty())
        assertNull(show.refresh(edited.drop(1),10))
        assertNull(chapters(listOf(season(1,1,1))))
        assertNull(chapters(listOf(season(1,0))))
        assertTrue(show.copy(archive = emptyList()).refresh(edited,11)!!.second.isEmpty())
        assertTrue(show.refresh(edited.map {it.copy(number=15)},12)!!.second.isEmpty())
    }
    @Test fun multipleEpisodesAndNewSeasonUseBothIds() {
        val next = chapters(listOf(season(1,1,2,3),season(2,1,2)))!!
        val (fresh,added) = show.refresh(next,20)!!
        assertEquals(3,added.size)
        assertTrue(fresh.refresh(next.reversed(),21)!!.second.isEmpty())
        assertEquals(3,fresh.unseen.size)
        val seen = listOf(WatchedEpisode(8,1,1,1),WatchedEpisode(8,1,2,2))
        assertTrue(show.progress(seen, emptyList()).complete)
        assertEquals(.4f,fresh.progress(seen, emptyList()).fraction,.001f)
        assertEquals(3,fresh.progress(seen,emptyList()).next?.episode)
        val resume = WatchPoint(8,"","",2,1,position=12000,duration=15000,updated=50)
        assertEquals(2,fresh.progress(seen,listOf(resume)).next?.season)
    }

    @Test fun seriesPreviewPrefersTheShowAndThenTheSelectedSeason() {
        val first = season(1,1)
        val second = season(2,2).copy(trailer = "season")
        val rows = listOf(first.copy(episodes = first.episodes.map { it.copy(trailer = "episode") }), second)
        assertNull(item.previewFor(listOf(first), 0))
        assertEquals("series", item.copy(trailer = "series").previewFor(rows,1))
        assertEquals("season", item.previewFor(rows,1))
        assertEquals("episode", item.previewFor(rows,0))
        assertEquals("season", item.previewFor(listOf(first,second),0))
    }

    @Test fun seasonPrefixNeverBecomesEpisodeNumber() {
        val group = season(3,240,241)
        fun labels(first: String, second: String) = chapters(listOf(group.copy(episodes = listOf(
            group.episodes[0].copy(title = first), group.episodes[1].copy(title = second)
        ))))!!.map { it.seasonNumber to it.number }
        assertEquals(listOf(3 to 5, 3 to 6),labels("فصل ۳ قسمت ۵","S03E06"))
        assertEquals(listOf(3 to 1, 3 to 2),labels("قسمت ۱","قسمت ۱"))
        assertEquals(listOf(3 to 1, 3 to 2),labels("فصل ۳","نام قسمت"))
    }
}
