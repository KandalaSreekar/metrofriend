package com.sreekar.metrodost.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TrackingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_METRO_HOURS, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> StationTracker.sync(context)
        }
    }

    companion object {
        const val ACTION_METRO_HOURS = "com.sreekar.metrodost.action.METRO_HOURS"
    }
}
