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
}
