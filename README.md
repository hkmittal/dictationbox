# DictationBox

A floating mic for Android. Tap it over any app, talk, and your words land where you were typing.

**[See how it works and download](https://hkmittal.github.io/dictationbox/)**

<p>
  <img src="docs/screenshots/01-home-signature.jpg" width="200" alt="Home screen, Signature theme">
  <img src="docs/screenshots/02-home-pink-signature.jpg" width="200" alt="Home screen, Pink Signature theme">
  <img src="docs/screenshots/03-home-light.jpg" width="200" alt="Home screen, Light theme">
  <img src="docs/screenshots/04-home-dark.jpg" width="200" alt="Home screen, Dark theme">
</p>

## What it does

- **Floating button over any app.** A short capsule that stretches while you talk. Drag it to either edge.
- **English and Hinglish together.** No language to choose. Hindi comes out in Roman script.
- **Types at your cursor** (optional auto-paste), and always copies to the clipboard.
- **Never lose a recording.** If transcription fails, retry it from History for up to 14 days.
- **Double-tap for a screenshot** (optional).
- **Four themes.**

Android 8 or newer.

## Your key, your data

DictationBox has no servers. You use your own free Google Gemini key, which needs a Google account.
Recordings go straight from your phone to Google Gemini to be turned into text. See [PRIVACY.md](PRIVACY.md).

## Install

1. Download the APK from the [latest release](https://github.com/hkmittal/dictationbox/releases/latest) and open it. Allow your browser to install apps if Android asks.
2. Get a key at [Google AI Studio](https://aistudio.google.com/apikey).
3. Open DictationBox and allow the microphone and "display over other apps".
4. Paste the key under **Settings → API configuration** and tap **Test key**.
5. For auto-paste, enable DictationBox under Android's **Accessibility** settings. If it's greyed out, open **App info → ⋮ → Allow restricted settings** first.
6. Turn on **Floating Bubble** on the Home screen.

## Build it yourself

You need JDK 17 and the Android SDK (API 36). Set `sdk.dir` in `local.properties`, then:

```bash
./gradlew assembleGithubDebug
```

```bash
./gradlew testGithubDebugUnitTest
```

The code has two flavors. `github` is the app released here: your own key, optional auto-paste, no Google services or purchases.
`play` is the Play Store variant: clipboard only, with Firebase and RevenueCat. Its Firebase config file is not included.

## Where to look when reviewing

| File (under `app/src/`) | What it does |
|---|---|
| `main/.../cloud/CloudInferenceManager.kt` | The calls to Gemini |
| `main/.../pipeline/DictationPipeline.kt` | Recording to text, history, deleting recordings |
| `main/.../security/SecurityManager.kt` | Storing your key |
| `main/.../service/FloatingWindowService.kt` | The floating button |
| `github/.../service/DictationAccessibilityService.kt` | Auto-paste and double-tap screenshot |

## Licence

[PolyForm Strict License 1.0.0](LICENSE.md). The source is public so you can see what the app does. It is not open source:
you may use it for personal and other non-commercial purposes, but you may not sell it, redistribute it or publish changed versions.

Copyright Himanshu Pawan.
