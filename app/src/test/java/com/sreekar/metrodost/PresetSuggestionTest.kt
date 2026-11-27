package com.sreekar.metrodost

import com.sreekar.metrodost.data.PresetRoute
import com.sreekar.metrodost.data.PresetSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime

class PresetSuggestionTest {
    private val work = PresetRoute("1", "Work", "miyapur", "hitec-city", LocalTime.of(9, 0))
    private val gym = PresetRoute("2", "Gym", "miyapur", "ameerpet", LocalTime.of(7, 0))
    private val home = PresetRoute("3", "Home", "hitec-city", "miyapur", LocalTime.of(18, 30))
    private val all = listOf(work, gym, home)

    @Test
    fun picksThePresetFromThisStationWithTheNearestTime() {
        assertEquals(work, PresetSuggestion.suggest(all, "miyapur", LocalTime.of(8, 40)))
        assertEquals(gym, PresetSuggestion.suggest(all, "miyapur", LocalTime.of(7, 30)))
        assertEquals(home, PresetSuggestion.suggest(all, "hitec-city", LocalTime.of(19, 15)))
    }

    @Test
    fun noSuggestionAtStationsWhereNoPresetStarts() {
        assertNull(PresetSuggestion.suggest(all, "ameerpet", LocalTime.of(9, 0)))
    }

    @Test
    fun nearestTimeWrapsAroundMidnight() {
        val late = PresetRoute("4", "Late", "ameerpet", "uppal", LocalTime.of(23, 30))
        val early = PresetRoute("5", "Early", "ameerpet", "miyapur", LocalTime.of(6, 0))
        assertEquals(late, PresetSuggestion.suggest(listOf(early, late), "ameerpet", LocalTime.of(0, 30)))
    }
}
