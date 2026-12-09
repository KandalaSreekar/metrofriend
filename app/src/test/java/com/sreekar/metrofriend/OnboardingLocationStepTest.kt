package com.sreekar.metrofriend

import com.sreekar.metrofriend.ui.onboarding.LocationStep
import com.sreekar.metrofriend.ui.onboarding.locationStep
import com.sreekar.metrofriend.ui.setup.SetupState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OnboardingLocationStepTest {
    private fun state(location: Boolean = false, background: Boolean = false, battery: Boolean = false) = SetupState(
        location = location,
        backgroundLocation = background,
        overlay = false,
        notifications = false,
        battery = battery,
        locationDenied = false,
    )

    @Test
    fun asksForLocationFirst() {
        assertEquals(LocationStep.LOCATION, locationStep(state(), emptySet()))
    }

    @Test
    fun asksForBackgroundAfterLocation() {
        assertEquals(LocationStep.BACKGROUND, locationStep(state(location = true), emptySet()))
    }

    @Test
    fun asksForBatteryAfterBackground() {
        assertEquals(LocationStep.BATTERY, locationStep(state(location = true, background = true), emptySet()))
    }

    @Test
    fun skippingLocationAlsoSkipsBackground() {
        assertEquals(LocationStep.BATTERY, locationStep(state(), setOf(LocationStep.LOCATION)))
    }

    @Test
    fun skippingOneStepMovesToTheNext() {
        assertEquals(LocationStep.BATTERY, locationStep(state(location = true), setOf(LocationStep.BACKGROUND)))
    }

    @Test
    fun noStepWhenAllGrantedOrSkipped() {
        assertNull(locationStep(state(location = true, background = true, battery = true), emptySet()))
        assertNull(locationStep(state(), LocationStep.entries.toSet()))
    }
}
