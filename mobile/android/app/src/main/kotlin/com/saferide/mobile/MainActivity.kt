package com.saferide.mobile

import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import io.flutter.embedding.android.FlutterActivity

class MainActivity : FlutterActivity() {
    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        createLocationNotificationChannel()
    }

    // The background location service posts its persistent "sharing your
    // location" notification on this channel. Android refuses to post to a
    // channel that was never registered via NotificationManager -- without
    // this, the service crashes the moment it tries to show its foreground
    // notification, then Android's watchdog tries to auto-restart it, which
    // itself fails (foreground location services can't be started from a
    // background context on Android 12+), taking the whole app process down.
    private fun createLocationNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "saferide_location_channel",
                "Location sharing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when SafeRide is sharing your location while you're online"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
