# SMS Forwarder

An Android app that forwards incoming SMS messages to Telegram or WhatsApp.

## Features

- 📱 **Background Service** - Runs continuously to catch all incoming SMS
- 📨 **Telegram Integration** - Forward to Telegram via Bot API (automatic)
- 💬 **WhatsApp Integration** - Opens WhatsApp with pre-filled message
- 🔄 **Survives Reboot** - Auto-starts after device restart
- 🎨 **Dark Theme UI** - Modern, clean interface

## How It Works

1. **Start the service** - Tap the START button
2. **Configure destination** - Choose Telegram, WhatsApp, or both
3. **Enter credentials** - Add your Telegram bot token or WhatsApp number
4. **Receive SMS** - Messages are automatically forwarded

## Setup

### Telegram Setup

1. **Create a Telegram Bot:**
   - Message [@BotFather](https://t.me/botfather) on Telegram
   - Send `/newbot` and follow the prompts
   - Copy the bot token (looks like `123456:ABC-DEF...`)

2. **Get Your Chat ID:**
   - Message [@userinfobot](https://t.me/userinfobot)
   - It will reply with your chat ID

3. **Start a chat with your bot** - Send any message to your bot so it can message you

### WhatsApp Setup

Just enter the phone number you want to forward messages to.

**Note:** WhatsApp doesn't have a public API, so the app opens WhatsApp with a pre-filled message. You need to tap "Send" manually.

## Permissions Required

| Permission | Purpose |
|------------|---------|
| `RECEIVE_SMS` | Intercept incoming SMS |
| `READ_SMS` | Read message content |
| `INTERNET` | Send to Telegram API |
| `FOREGROUND_SERVICE` | Run in background |
| `POST_NOTIFICATIONS` | Show service notification |
| `RECEIVE_BOOT_COMPLETED` | Restart after reboot |

## Building

1. Open this project in Android Studio
2. Connect your Android 11+ device
3. Click Run

## Project Structure

```
app/src/main/java/com/hotspot/toggle/
├── service/
│   ├── SmsForwarderService.kt       # Core forwarding logic
│   ├── SmsForwarderForegroundService.kt  # Background service
│   └── MessagingClients.kt          # Telegram/WhatsApp clients
├── receiver/
│   ├── SmsBroadcastReceiver.kt      # SMS interceptor
│   └── BootReceiver.kt              # Auto-start on boot
├── viewmodel/
│   └── SmsForwarderViewModel.kt     # UI state management
└── ui/
    └── MainActivity.kt              # Main screen
```

## TDD

Tests are in `app/src/test/java/`:
- `SmsForwarderServiceTest.kt` - Core logic tests

## License

MIT License
