package com.sreekar.metrofriend.tracking

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class TrackingReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = when (intent.action) {
            ACTION_METRO_HOURS -> "Metro hours changed"
            Intent.ACTION_BOOT_COMPLETED -> "Phone restarted"
            Intent.ACTION_MY_PACKAGE_REPLACED -> "App updated"
            else -> return
        }
        StationTracker.sync(context, reason)
    }

    companion object {
        const val ACTION_METRO_HOURS = "com.sreekar.metrofriend.action.METRO_HOURS"
    }
}
