package com.hotspot.toggle.service

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.VisibleForTesting
import java.text.SimpleDateFormat
import java.util.*

/**
 * Forwarding destination options
 */
enum class ForwardingDestination {
    TELEGRAM,
    WHATSAPP,
    BOTH
}

/**
 * Result of a forwarding operation
 */
sealed class ForwardResult {
    data object Success : ForwardResult()
    data object ServiceNotRunning : ForwardResult()
    data class Error(val message: String) : ForwardResult()
}

/**
 * Interface for Telegram client
 */
interface TelegramClient {
    fun sendMessage(botToken: String, chatId: String, message: String): ForwardResult
}

/**
 * Interface for WhatsApp client
 */
interface WhatsAppClient {
    fun sendMessage(phoneNumber: String, message: String): ForwardResult
}

/**
 * SMS Forwarder Service
 * 
 * Handles receiving SMS and forwarding them to Telegram or WhatsApp
 */
class SmsForwarderService(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "sms_forwarder_prefs"
        private const val KEY_TELEGRAM_TOKEN = "telegram_token"
        private const val KEY_TELEGRAM_CHAT_ID = "telegram_chat_id"
        private const val KEY_WHATSAPP_PHONE = "whatsapp_phone"
        private const val KEY_DESTINATION = "destination"
        private const val KEY_IS_RUNNING = "is_running"
    }

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private var _isRunning = false
    private var _telegramToken: String = ""
    private var _telegramChatId: String = ""
    private var _whatsAppPhone: String = ""
    private var _destination: ForwardingDestination? = null

    @VisibleForTesting
    internal var telegramClient: TelegramClient? = null

    @VisibleForTesting
    internal var whatsAppClient: WhatsAppClient? = null

    /**
     * Check if the forwarding service is running
     */
    fun isRunning(): Boolean = _isRunning

    /**
     * Start the SMS forwarding service
     */
    fun startForwarding() {
        _isRunning = true
    }

    /**
     * Stop the SMS forwarding service
     */
    fun stopForwarding() {
        _isRunning = false
    }

    /**
     * Configure Telegram settings
     */
    fun setTelegramConfig(botToken: String, chatId: String) {
        _telegramToken = botToken
        _telegramChatId = chatId
    }

    /**
     * Get the configured Telegram bot token
     */
    fun getTelegramBotToken(): String = _telegramToken

    /**
     * Get the configured Telegram chat ID
     */
    fun getTelegramChatId(): String = _telegramChatId

    /**
     * Configure WhatsApp settings
     */
    fun setWhatsAppConfig(phoneNumber: String) {
        _whatsAppPhone = phoneNumber
    }

    /**
     * Get the configured WhatsApp phone number
     */
    fun getWhatsAppPhone(): String = _whatsAppPhone

    /**
     * Set the forwarding destination
     */
    fun setForwardingDestination(destination: ForwardingDestination) {
        _destination = destination
    }

    /**
     * Get the current forwarding destination
     */
    fun getForwardingDestination(): ForwardingDestination? = _destination

    /**
     * Set Telegram client (for testing)
     */
    @VisibleForTesting
    fun setTelegramClient(client: TelegramClient) {
        telegramClient = client
    }

    /**
     * Set WhatsApp client (for testing)
     */
    @VisibleForTesting
    fun setWhatsAppClient(client: WhatsAppClient) {
        whatsAppClient = client
    }

    /**
     * Format an SMS message for forwarding
     */
    fun formatSmsMessage(sender: String, body: String, timestamp: Long): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val formattedTime = dateFormat.format(Date(timestamp))
        
        return """
            📱 New SMS Received
            ━━━━━━━━━━━━━━━━━━
            From: $sender
            Time: $formattedTime
            ━━━━━━━━━━━━━━━━━━
            $body
        """.trimIndent()
    }

    /**
     * Forward an SMS to the configured destination
     */
    fun forwardSms(sender: String, body: String, timestamp: Long): ForwardResult {
        if (!_isRunning) {
            return ForwardResult.ServiceNotRunning
        }

        val destination = _destination ?: return ForwardResult.Error("No destination configured")
        val message = formatSmsMessage(sender, body, timestamp)

        return when (destination) {
            ForwardingDestination.TELEGRAM -> forwardToTelegram(message)
            ForwardingDestination.WHATSAPP -> forwardToWhatsApp(message)
            ForwardingDestination.BOTH -> {
                val telegramResult = forwardToTelegram(message)
                val whatsAppResult = forwardToWhatsApp(message)
                
                // Return success if at least one succeeded
                if (telegramResult is ForwardResult.Success || whatsAppResult is ForwardResult.Success) {
                    ForwardResult.Success
                } else {
                    ForwardResult.Error("Both forwarding attempts failed")
                }
            }
        }
    }

    private fun forwardToTelegram(message: String): ForwardResult {
        val client = telegramClient ?: return ForwardResult.Error("Telegram client not initialized")
        
        if (_telegramToken.isEmpty() || _telegramChatId.isEmpty()) {
            return ForwardResult.Error("Telegram not configured")
        }

        return client.sendMessage(_telegramToken, _telegramChatId, message)
    }

    private fun forwardToWhatsApp(message: String): ForwardResult {
        val client = whatsAppClient ?: return ForwardResult.Error("WhatsApp client not initialized")
        
        if (_whatsAppPhone.isEmpty()) {
            return ForwardResult.Error("WhatsApp not configured")
        }

        return client.sendMessage(_whatsAppPhone, message)
    }

    /**
     * Save configuration to SharedPreferences
     */
    fun saveConfig() {
        prefs.edit().apply {
            putString(KEY_TELEGRAM_TOKEN, _telegramToken)
            putString(KEY_TELEGRAM_CHAT_ID, _telegramChatId)
            putString(KEY_WHATSAPP_PHONE, _whatsAppPhone)
            putString(KEY_DESTINATION, _destination?.name)
            putBoolean(KEY_IS_RUNNING, _isRunning)
            apply()
        }
    }

    /**
     * Load configuration from SharedPreferences
     */
    fun loadConfig() {
        _telegramToken = prefs.getString(KEY_TELEGRAM_TOKEN, "") ?: ""
        _telegramChatId = prefs.getString(KEY_TELEGRAM_CHAT_ID, "") ?: ""
        _whatsAppPhone = prefs.getString(KEY_WHATSAPP_PHONE, "") ?: ""
        _isRunning = prefs.getBoolean(KEY_IS_RUNNING, false)
        
        val destName = prefs.getString(KEY_DESTINATION, null)
        _destination = destName?.let { 
            try { ForwardingDestination.valueOf(it) } catch (e: Exception) { null }
        }
    }
}
