package com.hotspot.toggle.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real implementation of TelegramClient using Telegram Bot API
 */
class TelegramClientImpl : TelegramClient {

    companion object {
        private const val TELEGRAM_API_URL = "https://api.telegram.org/bot"
    }

    override fun sendMessage(botToken: String, chatId: String, message: String): ForwardResult {
        return try {
            val url = URL("${TELEGRAM_API_URL}${botToken}/sendMessage")
            val connection = url.openConnection() as HttpURLConnection
            
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            val postData = "chat_id=${URLEncoder.encode(chatId, "UTF-8")}" +
                    "&text=${URLEncoder.encode(message, "UTF-8")}" +
                    "&parse_mode=HTML"

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(postData)
                writer.flush()
            }

            val responseCode = connection.responseCode
            connection.disconnect()

            if (responseCode == 200) {
                ForwardResult.Success
            } else {
                ForwardResult.Error("Telegram API returned code: $responseCode")
            }
        } catch (e: Exception) {
            ForwardResult.Error("Telegram error: ${e.message}")
        }
    }

    /**
     * Suspend version for use with coroutines
     */
    suspend fun sendMessageAsync(botToken: String, chatId: String, message: String): ForwardResult {
        return withContext(Dispatchers.IO) {
            sendMessage(botToken, chatId, message)
        }
    }
}

/**
 * WhatsApp client implementation
 * 
 * Note: WhatsApp doesn't have a simple API like Telegram.
 * Options:
 * 1. WhatsApp Business API (requires business account)
 * 2. Open WhatsApp with pre-filled message (user needs to press send)
 * 3. Third-party services like Twilio
 * 
 * This implementation opens WhatsApp with the message pre-filled
 */
class WhatsAppClientImpl(private val contextProvider: () -> android.content.Context) : WhatsAppClient {

    override fun sendMessage(phoneNumber: String, message: String): ForwardResult {
        return try {
            val context = contextProvider()
            
            // Format phone number (remove + and spaces)
            val cleanNumber = phoneNumber.replace(Regex("[^0-9]"), "")
            
            // Create WhatsApp intent
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse(
                    "https://api.whatsapp.com/send?phone=$cleanNumber&text=${
                        java.net.URLEncoder.encode(message, "UTF-8")
                    }"
                )
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            }
            
            context.startActivity(intent)
            ForwardResult.Success
        } catch (e: Exception) {
            ForwardResult.Error("WhatsApp error: ${e.message}")
        }
    }
}
