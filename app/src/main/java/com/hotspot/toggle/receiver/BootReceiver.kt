package com.hotspot.toggle.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hotspot.toggle.service.SmsForwarderForegroundService
import com.hotspot.toggle.service.SmsForwarderService

/**
 * Broadcast receiver that starts the SMS forwarder service after device boot
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Check if service was running before
            val service = SmsForwarderService(context)
            service.loadConfig()
            
            if (service.isRunning()) {
                // Restart the foreground service
                val serviceIntent = Intent(context, SmsForwarderForegroundService::class.java).apply {
                    action = SmsForwarderForegroundService.ACTION_START
                }
                context.startForegroundService(serviceIntent)
            }
        }
    }
}
