package com.sreekar.metrofriend

import com.sreekar.metrofriend.data.PresetRoute
import com.sreekar.metrofriend.data.PresetSuggestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PresetSuggestionTest {
    private val work = PresetRoute("1", "Work", "chaitanyapuri", "durgam-cheruvu")
    private val home = PresetRoute("2", "Home", "durgam-cheruvu", "chaitanyapuri")
    private val all = listOf(work, home)

    @Test
    fun suggestsWorkFromHomeOrNearbyStations() {
        assertEquals(work, PresetSuggestion.suggest(all, "chaitanyapuri"))
        assertEquals(work, PresetSuggestion.suggest(all, "dilsukh-nagar"))
        assertEquals(work, PresetSuggestion.suggest(all, "nagole"))
    }

    @Test
    fun suggestsHomeFromWorkOrNearbyStations() {
        assertEquals(home, PresetSuggestion.suggest(all, "durgam-cheruvu"))
        assertEquals(home, PresetSuggestion.suggest(all, "madhapur"))
        assertEquals(home, PresetSuggestion.suggest(all, "hitec-city"))
    }

    @Test
    fun suggestsHomeFromAnyStationFarFromHome() {
        assertEquals(home, PresetSuggestion.suggest(all, "ameerpet"))
        assertEquals(home, PresetSuggestion.suggest(all, "miyapur"))
        assertEquals(home, PresetSuggestion.suggest(listOf(home), "nagole"))
    }

    @Test
    fun doesNotSuggestPresetWhenAlreadyNearItsDestination() {
        assertNull(PresetSuggestion.suggest(listOf(home), "chaitanyapuri"))
        assertNull(PresetSuggestion.suggest(listOf(home), "dilsukh-nagar"))
        assertNull(PresetSuggestion.suggest(listOf(work), "durgam-cheruvu"))
        assertNull(PresetSuggestion.suggest(listOf(work), "madhapur"))
    }

    @Test
    fun prefersExactStartWhenMultipleRoutesStartAtThisStation() {
        val gym = PresetRoute("3", "Gym", "miyapur", "ameerpet")
        val miyapurWork = PresetRoute("4", "Work", "miyapur", "hitec-city")
        assertEquals(miyapurWork, PresetSuggestion.suggest(listOf(miyapurWork, gym), "miyapur"))
    }
}
