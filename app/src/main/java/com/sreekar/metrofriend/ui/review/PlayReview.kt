package com.sreekar.metrofriend.ui.review

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.core.net.toUri
import com.google.android.play.core.review.ReviewManagerFactory
import com.sreekar.metrofriend.R
import com.sreekar.metrofriend.data.EventLog
import com.sreekar.metrofriend.data.ReviewPrompt

private const val PLAY_PACKAGE = "com.sreekar.metrofriend"
private const val PUBLIC_ON_PLAY = false

fun shareAvailable(context: Context): Boolean =
    PUBLIC_ON_PLAY || context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

private fun sharedPlayLink(campaign: String) =
    "https://play.google.com/store/apps/details?id=$PLAY_PACKAGE&referrer=utm_source%3Dapp_share%26utm_campaign%3D$campaign"

fun sendShareLink(context: Context) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_message, sharedPlayLink("link")))
    context.startActivity(Intent.createChooser(send, context.getString(R.string.share_title)))
}

fun requestPlayReview(activity: Activity, prompt: ReviewPrompt, log: EventLog) {
    if (!prompt.tryBegin()) return
    log.add("REVIEW", "Review flow requested after ${prompt.goodTrips} good trips.")
    val manager = ReviewManagerFactory.create(activity)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        if (!request.isSuccessful) {
            log.add("REVIEW", "Review flow not available: ${request.exception?.message ?: "unknown error"}. MetroFriend asks again later.")
            prompt.finish(asked = false)
            return@addOnCompleteListener
        }
        manager.launchReviewFlow(activity, request.result).addOnCompleteListener {
            log.add("REVIEW", "Review flow finished. MetroFriend does not ask again.")
            prompt.finish(asked = true)
        }
    }
}

fun openPlayListing(context: Context) {
    val market = Intent(Intent.ACTION_VIEW, "market://details?id=$PLAY_PACKAGE".toUri()).setPackage("com.android.vending")
    val web = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$PLAY_PACKAGE".toUri())
    try {
        context.startActivity(market)
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(web)
        } catch (_: ActivityNotFoundException) {
        }
    }
}
