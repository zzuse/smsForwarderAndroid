package com.hotspot.toggle.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.hotspot.toggle.R
import com.hotspot.toggle.ui.MainActivity

/**
 * Foreground Service that keeps the SMS forwarder running in the background
 */
class SmsForwarderForegroundService : Service() {

    companion object {
        const val CHANNEL_ID = "sms_forwarder_channel"
        const val NOTIFICATION_ID = 1001
        
        const val ACTION_START = "com.hotspot.toggle.ACTION_START"
        const val ACTION_STOP = "com.hotspot.toggle.ACTION_STOP"
    }

    private lateinit var forwarderService: SmsForwarderService

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        forwarderService = SmsForwarderService(applicationContext)
        forwarderService.loadConfig()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startForwarding()
            ACTION_STOP -> stopForwarding()
        }
        return START_STICKY
    }

    private fun startForwarding() {
        forwarderService.startForwarding()
        forwarderService.saveConfig()
        
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
    }

    private fun stopForwarding() {
        forwarderService.stopForwarding()
        forwarderService.saveConfig()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "SMS Forwarder",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the SMS forwarder running in the background"
                setShowBadge(false)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        // Intent to open the app
        val openIntent = Intent(this, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Intent to stop the service
        val stopIntent = Intent(this, SmsForwarderForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SMS Forwarder Active")
            .setContentText("Forwarding incoming messages...")
            .setSmallIcon(R.drawable.ic_sms_forward)
            .setOngoing(true)
            .setContentIntent(openPendingIntent)
            .addAction(R.drawable.ic_stop, "Stop", stopPendingIntent)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
