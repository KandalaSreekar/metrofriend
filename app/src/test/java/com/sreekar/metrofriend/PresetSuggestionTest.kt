package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.data.PresetSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresetSuggestionTest {
    private val work = PresetRoute("1", "Work", "miyapur", "hitec-city")
    private val gym = PresetRoute("2", "Gym", "miyapur", "ameerpet")
    private val home = PresetRoute("3", "Home", "hitec-city", "miyapur")
    private val all = listOf(work, gym, home)

    @Test
    fun suggestsTheRouteThatStartsAtThisStation() {
        assertEquals(home, PresetSuggestion.suggest(all, "hitec-city"))
    }

    @Test
    fun suggestsTheFirstSavedRouteWhenSeveralStartHere() {
        assertEquals(work, PresetSuggestion.suggest(all, "miyapur"))
    }

    @Test
    fun noSuggestionAtStationsWhereNoPresetStarts() {
        assertNull(PresetSuggestion.suggest(all, "ameerpet"))
    }
}
