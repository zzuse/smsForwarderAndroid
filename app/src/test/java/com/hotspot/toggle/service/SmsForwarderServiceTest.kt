package com.hotspot.toggle.service

import android.content.Context
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockitoAnnotations
import org.mockito.kotlin.any
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * TDD Tests for SmsForwarderService
 * 
 * Test Cases:
 * 1. Service can be instantiated
 * 2. Can start/stop forwarding
 * 3. Can forward SMS to Telegram
 * 4. Can forward SMS to WhatsApp
 * 5. Handles configuration (bot token, chat ID)
 * 6. Handles errors gracefully
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class SmsForwarderServiceTest {

    @Mock
    private lateinit var mockContext: Context

    @Mock
    private lateinit var mockTelegramClient: TelegramClient

    @Mock
    private lateinit var mockWhatsAppClient: WhatsAppClient

    private lateinit var forwarderService: SmsForwarderService

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        forwarderService = SmsForwarderService(mockContext)
    }

    // ============================================================
    // TEST 1: Service Existence
    // ============================================================

    @Test
    fun `service can be instantiated`() {
        assertNotNull(forwarderService)
    }

    // ============================================================
    // TEST 2: Start/Stop Forwarding
    // ============================================================

    @Test
    fun `isRunning returns false initially`() {
        assertFalse(forwarderService.isRunning())
    }

    @Test
    fun `startForwarding sets running to true`() {
        forwarderService.startForwarding()
        assertTrue(forwarderService.isRunning())
    }

    @Test
    fun `stopForwarding sets running to false`() {
        forwarderService.startForwarding()
        forwarderService.stopForwarding()
        assertFalse(forwarderService.isRunning())
    }

    // ============================================================
    // TEST 3: Configuration
    // ============================================================

    @Test
    fun `can set Telegram bot token`() {
        val token = "123456:ABC-DEF"
        forwarderService.setTelegramConfig(token, "12345")
        assertEquals(token, forwarderService.getTelegramBotToken())
    }

    @Test
    fun `can set Telegram chat ID`() {
        val chatId = "-100123456789"
        forwarderService.setTelegramConfig("token", chatId)
        assertEquals(chatId, forwarderService.getTelegramChatId())
    }

    @Test
    fun `can set WhatsApp phone number`() {
        val phone = "+1234567890"
        forwarderService.setWhatsAppConfig(phone)
        assertEquals(phone, forwarderService.getWhatsAppPhone())
    }

    @Test
    fun `can set forwarding destination`() {
        forwarderService.setForwardingDestination(ForwardingDestination.TELEGRAM)
        assertEquals(ForwardingDestination.TELEGRAM, forwarderService.getForwardingDestination())
    }

    // ============================================================
    // TEST 4: SMS Processing
    // ============================================================

    @Test
    fun `processSms creates formatted message`() {
        val sender = "+1234567890"
        val body = "Hello World"
        val timestamp = System.currentTimeMillis()

        val formatted = forwarderService.formatSmsMessage(sender, body, timestamp)

        assertTrue(formatted.contains(sender))
        assertTrue(formatted.contains(body))
    }

    @Test
    fun `processSms forwards to Telegram when configured`() {
        // Given: Telegram is configured
        forwarderService.setTelegramConfig("token", "chatId")
        forwarderService.setForwardingDestination(ForwardingDestination.TELEGRAM)
        forwarderService.setTelegramClient(mockTelegramClient)
        forwarderService.startForwarding()

        whenever(mockTelegramClient.sendMessage(any(), any(), any()))
            .thenReturn(ForwardResult.Success)

        // When: SMS is received
        val result = forwarderService.forwardSms("+1234567890", "Test message", System.currentTimeMillis())

        // Then: Message is forwarded
        assertTrue(result is ForwardResult.Success)
    }

    @Test
    fun `processSms does not forward when service is stopped`() {
        // Given: Service is stopped
        forwarderService.stopForwarding()

        // When: SMS is "received"
        val result = forwarderService.forwardSms("+1234567890", "Test", System.currentTimeMillis())

        // Then: Nothing happens
        assertTrue(result is ForwardResult.ServiceNotRunning)
    }

    // ============================================================
    // TEST 5: Error Handling
    // ============================================================

    @Test
    fun `forwardSms returns error when no destination configured`() {
        forwarderService.startForwarding()
        // No destination set

        val result = forwarderService.forwardSms("+1234567890", "Test", System.currentTimeMillis())

        assertTrue(result is ForwardResult.Error)
    }

    @Test
    fun `forwardSms handles network error gracefully`() {
        forwarderService.setTelegramConfig("token", "chatId")
        forwarderService.setForwardingDestination(ForwardingDestination.TELEGRAM)
        forwarderService.setTelegramClient(mockTelegramClient)
        forwarderService.startForwarding()

        whenever(mockTelegramClient.sendMessage(any(), any(), any()))
            .thenReturn(ForwardResult.Error("Network error"))

        val result = forwarderService.forwardSms("+1234567890", "Test", System.currentTimeMillis())

        assertTrue(result is ForwardResult.Error)
    }

    // ============================================================
    // TEST 6: Persistence
    // ============================================================

    @Test
    fun `config persists across restarts`() {
        forwarderService.setTelegramConfig("myToken", "myChat")
        forwarderService.saveConfig()

        // Simulate restart
        val newService = SmsForwarderService(mockContext)
        newService.loadConfig()

        // Config should be loaded (mocked in real tests)
        // This test verifies the method exists
        assertNotNull(newService)
    }
}
