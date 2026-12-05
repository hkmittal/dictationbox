# DictationBox Privacy Policy

_Last updated: 2026-12-06._

DictationBox turns your speech into text and types it where your cursor is.

## What we collect
DictationBox has no servers of its own and collects no personal data.

## Audio
- When you dictate, the app records audio on your phone.
- The recording is sent to **Google Gemini** for transcription. It's sent with your own API key, and only so it can be converted to text.
- Those services' own privacy terms apply to that request.
- The recording is deleted from your phone as soon as transcription finishes. If transcription fails (for example, no connection), the recording is kept on your phone, excluded from backups, so you can retry it from History. It is deleted after a successful retry, when you delete it, or after 14 days.

## Text
- Your transcribed text is stored only on your phone, in the app's history. You can clear it at any time from the History tab.
- The text is also placed on your clipboard.

## API keys
- Your Google API key is stored on your phone in encrypted storage. It's sent only to Google.

## Backups
- DictationBox turns off Android backup and phone-to-phone transfer. Your history, failed recordings and API keys stay on this phone and are not copied to Google Drive or a new phone.

## Auto-paste (GitHub version only)
- The Play Store version copies your text to the clipboard and does not use Android's Accessibility service.
- The GitHub version can optionally type your text into the box where your cursor is. This uses Android's Accessibility service for that one purpose: it reads the focused text box only to place your text there, and it doesn't collect, store or send any screen content. You can turn it off in Settings.

## Optional sign-in and purchases (Play Store version only)
- Sign-in and purchases are not available yet. When they are, Firebase Authentication (for Google sign-in) and RevenueCat with Google Play (for purchases) will process them. Both will be optional.
- The GitHub version has no sign-in, no purchases, and no Google services.

## Contact
Questions: open an issue at https://github.com/hkmittal/dictationbox/issues
