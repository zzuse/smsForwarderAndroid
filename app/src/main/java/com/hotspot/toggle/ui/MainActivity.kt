package com.hotspot.toggle.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.hotspot.toggle.R
import com.hotspot.toggle.databinding.ActivityMainBinding
import com.hotspot.toggle.service.ForwardingDestination
import com.hotspot.toggle.service.SmsForwarderService
import com.hotspot.toggle.viewmodel.SmsForwarderViewModel

/**
 * Main Activity with Start/Stop button and configuration for SMS Forwarding
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: SmsForwarderViewModel
    private lateinit var forwarderService: SmsForwarderService

    // Permission request launcher
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            Toast.makeText(this, "Permissions granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "SMS permission required for forwarding", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize service and ViewModel
        forwarderService = SmsForwarderService(applicationContext)
        viewModel = SmsForwarderViewModel(applicationContext, forwarderService)

        checkPermissions()
        setupUI()
        observeViewModel()
    }

    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.INTERNET,
            Manifest.permission.FOREGROUND_SERVICE,
            Manifest.permission.POST_NOTIFICATIONS
        )

        val notGranted = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (notGranted.isNotEmpty()) {
            permissionLauncher.launch(notGranted.toTypedArray())
        }
    }

    private fun setupUI() {
        // Start/Stop button
        binding.btnStartStop.setOnClickListener {
            viewModel.toggleService()
        }

        // Destination radio buttons
        binding.radioTelegram.setOnClickListener {
            viewModel.setDestination(ForwardingDestination.TELEGRAM)
        }

        binding.radioWhatsApp.setOnClickListener {
            viewModel.setDestination(ForwardingDestination.WHATSAPP)
        }

        binding.radioBoth.setOnClickListener {
            viewModel.setDestination(ForwardingDestination.BOTH)
        }

        // Save Telegram config button
        binding.btnSaveTelegram.setOnClickListener {
            val token = binding.etTelegramToken.text.toString().trim()
            val chatId = binding.etTelegramChatId.text.toString().trim()
            viewModel.updateTelegramConfig(token, chatId)
            Toast.makeText(this, "Telegram config saved", Toast.LENGTH_SHORT).show()
        }

        // Save WhatsApp config button
        binding.btnSaveWhatsApp.setOnClickListener {
            val phone = binding.etWhatsAppPhone.text.toString().trim()
            viewModel.updateWhatsAppConfig(phone)
            Toast.makeText(this, "WhatsApp config saved", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        // Observe running state
        viewModel.isRunning.observe(this) { isRunning ->
            updateUIForState(isRunning)
        }

        // Observe Telegram config
        viewModel.telegramToken.observe(this) { token ->
            if (binding.etTelegramToken.text.toString() != token) {
                binding.etTelegramToken.setText(token)
            }
        }

        viewModel.telegramChatId.observe(this) { chatId ->
            if (binding.etTelegramChatId.text.toString() != chatId) {
                binding.etTelegramChatId.setText(chatId)
            }
        }

        // Observe WhatsApp config
        viewModel.whatsAppPhone.observe(this) { phone ->
            if (binding.etWhatsAppPhone.text.toString() != phone) {
                binding.etWhatsAppPhone.setText(phone)
            }
        }

        // Observe destination
        viewModel.destination.observe(this) { destination ->
            when (destination) {
                ForwardingDestination.TELEGRAM -> binding.radioTelegram.isChecked = true
                ForwardingDestination.WHATSAPP -> binding.radioWhatsApp.isChecked = true
                ForwardingDestination.BOTH -> binding.radioBoth.isChecked = true
                null -> {} // No selection
            }
        }

        // Observe errors
        viewModel.errorMessage.observe(this) { error ->
            error?.let {
                Toast.makeText(this, it, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        // Observe success
        viewModel.successMessage.observe(this) { message ->
            message?.let {
                Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
                viewModel.clearSuccess()
            }
        }
    }

    private fun updateUIForState(isRunning: Boolean) {
        if (isRunning) {
            binding.btnStartStop.text = getString(R.string.stop_service)
            binding.btnStartStop.setBackgroundColor(ContextCompat.getColor(this, R.color.stop_button))
            binding.tvStatus.text = getString(R.string.status_running)
            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_running))
            binding.ivStatusIcon.setImageResource(R.drawable.ic_status_running)
        } else {
            binding.btnStartStop.text = getString(R.string.start_service)
            binding.btnStartStop.setBackgroundColor(ContextCompat.getColor(this, R.color.start_button))
            binding.tvStatus.text = getString(R.string.status_stopped)
            binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.status_stopped))
            binding.ivStatusIcon.setImageResource(R.drawable.ic_status_stopped)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadConfig()
    }
}
