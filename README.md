# Vaani Translate

**"Speak Freely. Understand Everyone."**

Vaani Translate is a native Android offline-first multilingual translator and live voice interpreter built with Kotlin, Jetpack Compose, and Material 3.

## Privacy & Offline Architecture

Core translation, speech recognition, OCR, and voice playback execute strictly on-device with zero cloud translation APIs, zero Gemini API calls, zero accounts, and zero microphone recording uploads.

- **On-Device Translation:** Google ML Kit Translation (`com.google.mlkit:translate:17.0.3`) via `RemoteModelManager`.
- **On-Device Language ID:** Google ML Kit Language Identification (`com.google.mlkit:language-id:17.0.6`).
- **Offline Speech Recognition:** Vosk Android (`com.alphacephei:vosk-android:0.3.75`) streaming 16 kHz PCM audio locally from `AudioRecord` with voice activity detection (VAD) and silence segmentation.
- **Offline Text-to-Speech:** Android `TextToSpeech` filtered strictly to local non-network voices (`!voice.isNetworkConnectionRequired`).
- **On-Device OCR:** CameraX + bundled ML Kit Text Recognition v2 scripts (Latin, Devanagari, Chinese, Japanese, Korean) plus zero-permission Android Photo Picker (`PickVisualMedia`).
- **Model Downloads:** WorkManager (`ModelDownloadWorker`) with Wi-Fi-only guard, Offline-only mode blocking, storage checks, zip-slip protection, integrity validation, and temporary file cleanup.
- **Local Storage:** Room Database (`VaaniDatabase`) for translation history/favourites and Jetpack DataStore for user settings.

## Key Limitations (Transparent Disclosure)

- Non-English translation pairs use English as an on-device pivot model in ML Kit Translation. Machine translation is not equivalent to a professional human translator.
- Speech recognition models are only offered for languages with verified official small models from `https://alphacephei.com/vosk/models/`. Unsupported languages are clearly labeled **Speech Recognition Unavailable** and remain usable via text entry or OCR.
- Languages not supported by ML Kit Translation (such as Assamese, Odia, Malayalam, Punjabi, Sanskrit, Nepali, Kashmiri, Sindhi, Konkani, Manipuri, Bodo, Dogri, and Santali) are honestly marked **Translation Unavailable**.
- On-device OCR supports bundled Latin, Devanagari, Chinese, Japanese, and Korean scripts.

## Project Structure

- `com.vaani.translate.data` — Room database, DAO, DataStore, repositories, and verified 52-language catalogue.
- `com.vaani.translate.domain` — Models (`LanguageInfo`, `LanguagePack`, `OfflineReadinessStatus`, `AppSettings`) and `EvaluateReadinessUseCase`.
- `com.vaani.translate.speech.asr` — `VoskAsrEngine`.
- `com.vaani.translate.speech.tts` — `OfflineTtsEngine`.
- `com.vaani.translate.translation.mlkit` — `MlKitTranslationEngine`.
- `com.vaani.translate.models.manager` — `OfflineModelManager` and `ModelDownloadWorker`.
- `com.vaani.translate.camera` — `OfflineOcrEngine`.
- `com.vaani.translate.ui` — Pixel-inspired Material 3 screens, components, ViewModels, and navigation.
