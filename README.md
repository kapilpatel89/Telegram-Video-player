# Telegram Video Player (Android)

An advanced, native Android application built with Jetpack Compose that leverages the Telegram MTProto API (via TDLib) to seamlessly stream videos directly from Telegram channels. It provides a modern, TikTok/Reels-like vertical video feed and a full-featured video player using Media3 (ExoPlayer).

## 🚀 Features

*   **Telegram Authentication:** Securely log in using your Telegram account (Phone Number & OTP) powered by Native TDLib.
*   **Direct Video Streaming:** Streams video files exclusively from a configured Telegram channel via a local Ktor Proxy Server, bypassing the need to download the entire video first.
*   **TikTok/Reels-style Feed:** Infinite scrolling vertical video feed.
*   **Advanced Video Player:**
    *   Powered by AndroidX Media3 (ExoPlayer).
    *   Gesture-based controls for Volume and Brightness across the screen.
    *   Double-tap to seek (forward/backward).
    *   Immersive Full-Screen mode with auto-hiding system UI.
*   **Modern UI/UX:** Fully built with Jetpack Compose, featuring Material 3 design, smooth transitions, and dynamic themes.
*   **Offline Caching:** Uses Room Database to cache video metadata locally for faster loads.

## 🛠️ Technology Stack & Architecture

This project strictly adheres to **Clean Architecture** principles (Presentation, Domain, Data layers) and the MVVM pattern.

*   **UI Framework:** [Jetpack Compose](https://developer.android.com/jetpack/compose)
*   **Language:** Kotlin
*   **Asynchronous Programming:** Coroutines & Flow
*   **Dependency Injection:** [Dagger Hilt](https://dagger.dev/hilt/)
*   **Telegram API Integration:** [TDLib (Telegram Database Library)](https://core.telegram.org/tdlib) via standard JNI/Java wrappers.
*   **Video Playback:** [AndroidX Media3 (ExoPlayer)](https://developer.android.com/guide/topics/media/media3)
*   **Local Streaming Proxy:** [Ktor Server Netty](https://ktor.io/) (Used to pipe chunked TDLib file downloads securely into ExoPlayer).
*   **Local Storage:** [Room Database](https://developer.android.com/training/data-storage/room)
*   **Image Loading:** [Coil](https://coil-kt.github.io/coil/)

## 📂 Project Structure

```text
com.kaps.telegramvideo
├── data/
│   ├── local/        # Room Database entities, DAOs, and TypeConverters
│   ├── remote/       # TelegramClient (TDLib wrapper), Ktor Proxy Server
│   └── repository/   # Repository implementations (VideoRepo, AuthRepo)
├── domain/
│   ├── model/        # Domain business models (Video, AuthState)
│   └── repository/   # Repository interfaces
├── di/               # Dagger Hilt modules (AppModule, DatabaseModule)
└── presentation/
    ├── auth/         # Login, OTP Input, AuthViewModel
    ├── feed/         # Main Video Feed, FeedViewModel
    ├── player/       # ExoPlayer integration, Gesture Controls, PlayerScreen
    └── settings/     # App Configuration, Channel selection
```

## ⚙️ Setup & Installation

To run this project locally, you must provide your own Telegram API Database credentials.

### 1. Retrieve API Credentials
1. Go to [my.telegram.org](https://my.telegram.org) and log in.
2. Navigate to **API development tools**.
3. Create a new application (if you haven't already) to get your `api_id` and `api_hash`.

### 2. Configure the Project
Create a `local.properties` file in the root directory of the project (same level as `app/`) and add your credentials along with the Target Channel ID:

```properties
TELEGRAM_API_ID=your_api_id_here
TELEGRAM_API_HASH=your_api_hash_here
SOURCE_CHANNEL_ID=-100XXXXXXXXXX
```
*(Note: Replace with your actual credentials. The `SOURCE_CHANNEL_ID` is the channel from which the app will fetch videos. Must be a negative Supergroup/Channel ID).*

### 3. Build & Run
1. Open the project in **Android Studio (Giraffe or newer)**.
2. Sync Project with Gradle Files.
3. Make sure you have a physical device or emulator running **API 26 (Android 8.0) or higher**.
4. Click **Run** (`Shift + F10`).

> **Note on TDLib:** The Native `.so` files for TDLib are pre-configured in `app/src/main/jniLibs` and the Java wrapper is in `app/libs/tdlib.jar`.

## 🔐 Use Case & Data Privacy

*   **Who logs in?** The end-user of the app inputs their own phone number and receives their own OTP from Telegram. 
*   **Whose account streams the video?** The video files are fetched using the permissions of the account currently logged into the app.
*   **Why an API ID?** The `API_ID` and `API_HASH` simply identify the compiled Android App to the Telegram servers. It does not give you (the developer) access to the users' accounts, messages, or stream history.

## 📄 License

This project is open-source and available under the [MIT License](LICENSE).
