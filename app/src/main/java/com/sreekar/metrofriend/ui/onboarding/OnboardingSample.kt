package com.sreekar.metrofriend.ui.onboarding

import com.sreekar.metrofriend.stations.MetroRoute
import com.sreekar.metrofriend.stations.RoutePlanner

object OnboardingSample {
    const val FROM_STATION_ID = "miyapur"
    const val TO_STATION_ID = "hitec-city"
    const val BUBBLE_STATION_ID = "ameerpet"

    fun route(): MetroRoute = requireNotNull(RoutePlanner.plan(FROM_STATION_ID, TO_STATION_ID))
}
