package com.hotspot.toggle.viewmodel

import android.content.Context
import android.content.Intent
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.hotspot.toggle.service.ForwardingDestination
import com.hotspot.toggle.service.SmsForwarderForegroundService
import com.hotspot.toggle.service.SmsForwarderService

/**
 * ViewModel for the SMS Forwarder UI
 */
class SmsForwarderViewModel(
    private val context: Context,
    private val forwarderService: SmsForwarderService
) : ViewModel() {

    // Service running state
    private val _isRunning = MutableLiveData(false)
    val isRunning: LiveData<Boolean> = _isRunning

    // Telegram configuration
    private val _telegramToken = MutableLiveData("")
    val telegramToken: LiveData<String> = _telegramToken

    private val _telegramChatId = MutableLiveData("")
    val telegramChatId: LiveData<String> = _telegramChatId

    // WhatsApp configuration
    private val _whatsAppPhone = MutableLiveData("")
    val whatsAppPhone: LiveData<String> = _whatsAppPhone

    // Selected destination
    private val _destination = MutableLiveData<ForwardingDestination?>(null)
    val destination: LiveData<ForwardingDestination?> = _destination

    // Error messages
    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    // Success messages
    private val _successMessage = MutableLiveData<String?>()
    val successMessage: LiveData<String?> = _successMessage

    init {
        loadConfig()
    }

    /**
     * Load saved configuration
     */
    fun loadConfig() {
        forwarderService.loadConfig()
        _isRunning.value = forwarderService.isRunning()
        _telegramToken.value = forwarderService.getTelegramBotToken()
        _telegramChatId.value = forwarderService.getTelegramChatId()
        _whatsAppPhone.value = forwarderService.getWhatsAppPhone()
        _destination.value = forwarderService.getForwardingDestination()
    }

    /**
     * Update Telegram configuration
     */
    fun updateTelegramConfig(token: String, chatId: String) {
        _telegramToken.value = token
        _telegramChatId.value = chatId
        forwarderService.setTelegramConfig(token, chatId)
        forwarderService.saveConfig()
    }

    /**
     * Update WhatsApp configuration
     */
    fun updateWhatsAppConfig(phone: String) {
        _whatsAppPhone.value = phone
        forwarderService.setWhatsAppConfig(phone)
        forwarderService.saveConfig()
    }

    /**
     * Set forwarding destination
     */
    fun setDestination(destination: ForwardingDestination) {
        _destination.value = destination
        forwarderService.setForwardingDestination(destination)
        forwarderService.saveConfig()
    }

    /**
     * Start the forwarding service
     */
    fun startService() {
        // Validate configuration
        val dest = _destination.value
        if (dest == null) {
            _errorMessage.value = "Please select a destination (Telegram or WhatsApp)"
            return
        }

        when (dest) {
            ForwardingDestination.TELEGRAM -> {
                if (_telegramToken.value.isNullOrBlank() || _telegramChatId.value.isNullOrBlank()) {
                    _errorMessage.value = "Please configure Telegram bot token and chat ID"
                    return
                }
            }
            ForwardingDestination.WHATSAPP -> {
                if (_whatsAppPhone.value.isNullOrBlank()) {
                    _errorMessage.value = "Please configure WhatsApp phone number"
                    return
                }
            }
            ForwardingDestination.BOTH -> {
                if (_telegramToken.value.isNullOrBlank() || _telegramChatId.value.isNullOrBlank()) {
                    _errorMessage.value = "Please configure Telegram settings"
                    return
                }
                if (_whatsAppPhone.value.isNullOrBlank()) {
                    _errorMessage.value = "Please configure WhatsApp phone number"
                    return
                }
            }
        }

        // Start foreground service
        val intent = Intent(context, SmsForwarderForegroundService::class.java).apply {
            action = SmsForwarderForegroundService.ACTION_START
        }
        context.startForegroundService(intent)
        
        _isRunning.value = true
        _successMessage.value = "SMS Forwarder started"
    }

    /**
     * Stop the forwarding service
     */
    fun stopService() {
        val intent = Intent(context, SmsForwarderForegroundService::class.java).apply {
            action = SmsForwarderForegroundService.ACTION_STOP
        }
        context.startService(intent)
        
        _isRunning.value = false
        _successMessage.value = "SMS Forwarder stopped"
    }

    /**
     * Toggle service state
     */
    fun toggleService() {
        if (_isRunning.value == true) {
            stopService()
        } else {
            startService()
        }
    }

    /**
     * Clear error message
     */
    fun clearError() {
        _errorMessage.value = null
    }

    /**
     * Clear success message
     */
    fun clearSuccess() {
        _successMessage.value = null
    }
}
