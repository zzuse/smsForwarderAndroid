package com.hotspot.toggle.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.hotspot.toggle.service.ForwardResult
import com.hotspot.toggle.service.SmsForwarderService
import com.hotspot.toggle.service.TelegramClientImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver that listens for incoming SMS messages
 * and forwards them to configured destinations
 */
class SmsBroadcastReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsBroadcastReceiver"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            return
        }

        Log.d(TAG, "SMS received")

        // Extract SMS messages
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        
        if (messages.isNullOrEmpty()) {
            Log.w(TAG, "No messages in intent")
            return
        }

        // Combine multi-part messages
        val sender = messages[0].displayOriginatingAddress ?: "Unknown"
        val body = messages.joinToString("") { it.messageBody ?: "" }
        val timestamp = messages[0].timestampMillis

        Log.d(TAG, "SMS from: $sender, body length: ${body.length}")

        // Forward the message
        scope.launch {
            forwardMessage(context, sender, body, timestamp)
        }
    }

    private suspend fun forwardMessage(context: Context, sender: String, body: String, timestamp: Long) {
        try {
            val service = SmsForwarderService(context)
            service.loadConfig()

            if (!service.isRunning()) {
                Log.d(TAG, "Forwarding service is not running, skipping")
                return
            }

            // Set up the real Telegram client
            service.setTelegramClient(TelegramClientImpl())

            val result = service.forwardSms(sender, body, timestamp)

            when (result) {
                is ForwardResult.Success -> {
                    Log.i(TAG, "Message forwarded successfully")
                }
                is ForwardResult.Error -> {
                    Log.e(TAG, "Failed to forward: ${result.message}")
                }
                is ForwardResult.ServiceNotRunning -> {
                    Log.d(TAG, "Service not running")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error forwarding message", e)
        }
    }
}
