# 🎬 Telegram Video Streaming App — Complete AI Prompt Guide

> **How to use this prompt**: Copy each section in order into your AI coding assistant
> (Cursor, Windsurf, Claude, Gemini, ChatGPT, GitHub Copilot Chat).
> Feed them one section at a time. Start with the MASTER PROMPT, then use
> the individual PHASE prompts as follow-ups.

---

---

## ═══════════════════════════════════════
## MASTER PROMPT — Paste this first
## ═══════════════════════════════════════

```
You are a senior Android engineer specialising in Kotlin, Jetpack Compose,
TDLib (Telegram Database Library), and ExoPlayer / Media3.

I am building a native Android application in Android Studio that does the
following:

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
CORE FEATURES
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
1. AUTHENTICATION
   - Phone number input screen (country code picker + number field)
   - OTP verification screen (6-digit code sent by Telegram)
   - All auth is done through TDLib's built-in MTProto flow — no custom
     backend, no Firebase Auth, no third-party login
   - Persist session across app restarts using TDLib's local database

2. VIDEO FEED
   - After login, fetch all messages from a specified Telegram channel,
     group, or bot chat (configurable via a constant or settings screen)
   - Filter messages that contain video files (MessageVideo type in TDLib)
   - Display a scrollable grid (2 columns) of video cards, each showing:
       • Thumbnail image (from video.thumbnail, decoded from JPEG bytes)
       • Video title / caption (first line of message text if present)
       • Duration badge (mm:ss formatted)
       • File size badge
       • Date sent
   - Implement infinite scroll / pagination using getChatHistory with
     from_message_id offsets
   - Cache fetched message metadata in a local Room database

3. VIDEO STREAMING PLAYER
   - Tapping a video card opens a full-screen player screen
   - Use TDLib's progressive file download: call downloadFile() with
     priority=32 and stream the file to ExoPlayer / Media3 while it
     downloads — do NOT wait for the full download to finish
   - Player controls: play/pause, seek bar, current time / total duration,
     fullscreen toggle, back button
   - Show a loading spinner while the initial buffer fills
   - Handle errors gracefully (network loss, file not found)

4. SEARCH
   - A search bar at the top of the feed screen
   - Filter the local Room cache by caption/title in real time

5. SETTINGS
   - Change the source channel/group ID
   - Clear local cache
   - Logout (call TDLib's logOut and clear session)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
TECHNOLOGY STACK — use EXACTLY these
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
| Concern              | Library / Tool                              |
|----------------------|---------------------------------------------|
| Language             | Kotlin (no Java files except TDLib JNI)     |
| UI framework         | Jetpack Compose (Material 3)                |
| TDLib integration    | TDLib prebuilt AAR + Kotlin coroutine wrap  |
| Video player         | Media3 ExoPlayer (androidx.media3)          |
| Image loading        | Coil 2.x (coil-compose)                    |
| Local DB / cache     | Room 2.x + Kotlin coroutines                |
| DI                   | Hilt (hilt-android)                         |
| Navigation           | Compose Navigation (navigation-compose)     |
| Async                | Kotlin Coroutines + Flow                   |
| Architecture         | MVVM + Clean Architecture (3 layers)        |
| Serialization        | kotlinx.serialization                       |
| Build system         | Gradle (Kotlin DSL — build.gradle.kts)      |
| Min SDK              | 26 (Android 8.0)                            |
| Target SDK           | 34                                          |

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
PROJECT STRUCTURE
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
app/
├── src/main/
│   ├── cpp/                     # TDLib .so files go here (arm64-v8a etc.)
│   ├── java/com/yourapp/
│   │   ├── data/
│   │   │   ├── local/           # Room DB, DAOs, entities
│   │   │   ├── remote/          # TDLib client wrapper
│   │   │   └── repository/      # Repository implementations
│   │   ├── domain/
│   │   │   ├── model/           # Pure Kotlin data classes
│   │   │   ├── repository/      # Repository interfaces
│   │   │   └── usecase/         # Business logic use cases
│   │   ├── presentation/
│   │   │   ├── auth/            # Auth screens + ViewModels
│   │   │   ├── feed/            # Feed screen + ViewModel
│   │   │   ├── player/          # Player screen + ViewModel
│   │   │   ├── search/          # Search screen
│   │   │   ├── settings/        # Settings screen + ViewModel
│   │   │   └── common/          # Shared composables, theme
│   │   ├── di/                  # Hilt modules
│   │   └── MainActivity.kt
│   └── res/

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
CONSTRAINTS & RULES
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- Every file must compile with zero errors and zero warnings
- No deprecated APIs — use Media3, not ExoPlayer 2.x standalone
- All TDLib calls must be made off the main thread
- Use sealed classes for UI state (Loading, Success, Error)
- Every ViewModel must expose StateFlow<UiState>, not LiveData
- All coroutine scopes must be properly cancelled (viewModelScope only)
- Coil must load thumbnails from TDLib byte arrays, not URLs
- Handle TDLib's asynchronous callback model by converting it to
  suspending functions using suspendCancellableCoroutine
- Room queries must return Flow<List<T>> for reactivity
- Use @Immutable on all Compose data classes
- Never call TDLib on the main thread — wrap in withContext(Dispatchers.IO)
- TDLib files directory must be set to context.filesDir.absolutePath

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
WHAT I WANT YOU TO OUTPUT
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Start by confirming you understand the full spec. Then I will ask you
to generate each phase one at a time. Do not write any code yet.
Reply only: "Ready. Specify which phase to begin."
```

---

---

## ═══════════════════════════════════════
## PHASE 1 — Project Setup & Dependencies
## ═══════════════════════════════════════

```
Generate Phase 1: Project Setup & Dependencies.

Output the following files in full, with zero placeholders:

──────────────────────────────────────────
FILE 1: settings.gradle.kts
──────────────────────────────────────────
- pluginManagement with all required plugin versions
- dependencyResolutionManagement with Google + MavenCentral repos
- include(":app")

──────────────────────────────────────────
FILE 2: build.gradle.kts (root)
──────────────────────────────────────────
- Hilt plugin at the correct version that works with Kotlin 1.9.x
- All plugin version constants as vals at the top
- DO NOT apply plugins here, just declare them

──────────────────────────────────────────
FILE 3: app/build.gradle.kts
──────────────────────────────────────────
Apply these plugins:
  com.android.application
  org.jetbrains.kotlin.android
  com.google.dagger.hilt.android
  com.google.devtools.ksp
  org.jetbrains.kotlin.plugin.compose
  org.jetbrains.kotlin.plugin.serialization

Dependencies block must include EXACT Maven coordinates and versions for:
  - Jetpack Compose BOM (latest stable)
  - compose.ui, compose.material3, compose.ui.tooling
  - navigation-compose
  - hilt-android + hilt-navigation-compose + hilt-compiler (KSP)
  - Room runtime + Room KTX + Room compiler (KSP)
  - Media3 ExoPlayer + Media3 UI + Media3 Session
  - Coil 2.x: coil-compose
  - kotlinx.serialization.json
  - kotlinx.coroutines.android
  - Lifecycle: viewmodel-compose, runtime-compose
  - DataStore preferences
  - Accompanist (permissions)
  - TDLib: files() dependency pointing to libs/tdlib.jar
    with jniLibs.srcDirs pointing to src/main/jniLibs

Add abiFilters for arm64-v8a and x86_64.
Add packagingOptions to exclude META-INF duplicates.

──────────────────────────────────────────
FILE 4: app/src/main/AndroidManifest.xml
──────────────────────────────────────────
Permissions required:
  INTERNET, READ_EXTERNAL_STORAGE (maxSdk 32),
  POST_NOTIFICATIONS (for download progress)

Application tag:
  - name: .TelegramVideoApp (Hilt application class)
  - theme: @style/Theme.TelegramVideo (Material3 dynamic colour)
  - MainActivity with intent-filter MAIN + LAUNCHER

──────────────────────────────────────────
FILE 5: gradle/libs.versions.toml  (version catalog)
──────────────────────────────────────────
Every dependency above declared as a version catalog entry.
Group related entries (compose, room, media3, hilt, etc.)

──────────────────────────────────────────
FILE 6: local.properties (template)
──────────────────────────────────────────
# sdk.dir=/path/to/sdk
# TELEGRAM_API_ID=YOUR_API_ID
# TELEGRAM_API_HASH=YOUR_API_HASH
# SOURCE_CHANNEL_ID=-1001234567890

──────────────────────────────────────────
FILE 7: Step-by-step instructions to download TDLib
──────────────────────────────────────────
Write numbered instructions for:
1. Visiting https://tdlib.github.io/td/build.html
2. Selecting Android as the target platform
3. Building or downloading the prebuilt binary
4. Where to place tdlib.jar → app/libs/
5. Where to place the .so files →
   app/src/main/jniLibs/arm64-v8a/libtdjni.so
   app/src/main/jniLibs/x86_64/libtdjni.so
6. How to get a Telegram API ID and API hash from my.telegram.org

After all files, output a "Phase 1 checklist" with checkboxes.
```

---

---

## ═══════════════════════════════════════
## PHASE 2 — TDLib Client Wrapper
## ═══════════════════════════════════════

```
Generate Phase 2: TDLib Client Wrapper.

This is the most critical layer. It bridges TDLib's C++ callback model
to Kotlin coroutines and Flow.

──────────────────────────────────────────
FILE 1: data/remote/TelegramClient.kt
──────────────────────────────────────────
Create a singleton class annotated with @Singleton and @Inject constructor.

It must:

1. INITIALISE TDLIB
   - Load "tdjni" native library in a companion object init block
   - Store a clientId: Int created by Client.create()
   - In an init block, call Client.execute() with
     SetLogVerbosityLevel(1) to suppress verbose logs
   - Set TDLib parameters using SetTdlibParameters:
       • database_directory: context.filesDir.absolutePath + "/tdlib"
       • use_message_database: true
       • use_secret_chats: false
       • api_id and api_hash: read from BuildConfig
       • system_language_code, device_model, system_version, application_version
       • enable_storage_optimizer: true

2. RECEIVE LOOP
   - Start a coroutine in a dedicated dispatcher (Dispatchers.IO) that
     calls Client.receive(timeout = 10.0) in an infinite loop
   - Dispatch each received TdApi.Object to a SharedFlow<TdApi.Object>
     named updates

3. SEND HELPER
   - suspend fun <T : TdApi.Object> send(function: TdApi.Function<T>): T
   - Use suspendCancellableCoroutine
   - Call Client.send(clientId, function) with a ResultHandler
   - In the handler: if result is TdApi.Error → throw TelegramException
   - Else: resume the continuation with the result cast to T

4. AUTHENTICATION FLOW
   - suspend fun setPhoneNumber(phone: String): Unit
     → send(TdApi.SetAuthenticationPhoneNumber(phone, null))
   - suspend fun submitOtp(code: String): Unit
     → send(TdApi.CheckAuthenticationCode(code))
   - suspend fun checkPassword(password: String): Unit
     → send(TdApi.CheckAuthenticationPassword(password))
   - val authState: StateFlow<TdApi.AuthorizationState?>
     that maps the updates SharedFlow filtering for
     TdApi.UpdateAuthorizationState and extracting .authorizationState

5. LOGOUT
   - suspend fun logOut(): Unit
     → send(TdApi.LogOut())

──────────────────────────────────────────
FILE 2: data/remote/TelegramException.kt
──────────────────────────────────────────
class TelegramException(val code: Int, message: String) : Exception(message)

──────────────────────────────────────────
FILE 3: data/remote/MessageSource.kt
──────────────────────────────────────────
A class with @Inject constructor(private val client: TelegramClient)

Functions:

  suspend fun getMessages(
    chatId: Long,
    fromMessageId: Long = 0,
    limit: Int = 50
  ): List<TdApi.Message>
  - call client.send(TdApi.GetChatHistory(chatId, fromMessageId, 0, limit, false))
  - return messages.messages.toList()

  suspend fun downloadFilePart(
    fileId: Int,
    priority: Int = 32
  ): Flow<TdApi.File>
  - call client.send(TdApi.DownloadFile(fileId, priority, 0, 0, true))
  - then return a flow that filters client.updates for
    TdApi.UpdateFile where file.id == fileId
    and maps to update.file
  - complete the flow when file.local.isDownloadingCompleted == true

  suspend fun getThumbnailBytes(thumbnail: TdApi.Thumbnail): ByteArray?
  - if thumbnail.file.local.isDownloadingCompleted:
      read File(thumbnail.file.local.path).readBytes()
  - else:
      send DownloadFile for the thumbnail's fileId with priority 1
      wait for UpdateFile where completed == true
      then read bytes

──────────────────────────────────────────
FILE 4: di/TelegramModule.kt
──────────────────────────────────────────
@Module @InstallIn(SingletonComponent::class) object TelegramModule
- @Provides @Singleton fun provideTelegramClient(@ApplicationContext ctx: Context): TelegramClient
- @Provides @Singleton fun provideMessageSource(client: TelegramClient): MessageSource
```

---

---

## ═══════════════════════════════════════
## PHASE 3 — Data Layer (Room + Repository)
## ═══════════════════════════════════════

```
Generate Phase 3: Data Layer — Room Database and Repositories.

──────────────────────────────────────────
FILE 1: data/local/entity/VideoEntity.kt
──────────────────────────────────────────
@Entity(tableName = "videos")
data class VideoEntity(
  @PrimaryKey val messageId: Long,
  val chatId: Long,
  val fileId: Int,
  val thumbnailFileId: Int?,
  val caption: String,
  val durationSeconds: Int,
  val fileSizeBytes: Long,
  val width: Int,
  val height: Int,
  val dateUnix: Int,
  val mimeType: String,
  val localFilePath: String?,
  val isCached: Boolean = false
)

──────────────────────────────────────────
FILE 2: data/local/dao/VideoDao.kt
──────────────────────────────────────────
@Dao interface VideoDao:
  @Query("SELECT * FROM videos WHERE chatId = :chatId ORDER BY dateUnix DESC")
  fun observeAll(chatId: Long): Flow<List<VideoEntity>>

  @Query("SELECT * FROM videos WHERE chatId = :chatId AND caption LIKE '%' || :query || '%'")
  fun search(chatId: Long, query: String): Flow<List<VideoEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(videos: List<VideoEntity>)

  @Query("UPDATE videos SET localFilePath = :path, isCached = 1 WHERE fileId = :fileId")
  suspend fun markCached(fileId: Int, path: String)

  @Query("DELETE FROM videos WHERE chatId = :chatId")
  suspend fun clearAll(chatId: Long)

  @Query("SELECT MAX(messageId) FROM videos WHERE chatId = :chatId")
  suspend fun getOldestMessageId(chatId: Long): Long?

──────────────────────────────────────────
FILE 3: data/local/AppDatabase.kt
──────────────────────────────────────────
@Database(entities = [VideoEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun videoDao(): VideoDao
}

──────────────────────────────────────────
FILE 4: domain/model/VideoItem.kt
──────────────────────────────────────────
@Immutable
data class VideoItem(
  val messageId: Long,
  val chatId: Long,
  val fileId: Int,
  val thumbnailFileId: Int?,
  val caption: String,
  val durationSeconds: Int,
  val fileSizeBytes: Long,
  val width: Int,
  val height: Int,
  val dateUnix: Int,
  val mimeType: String,
  val localFilePath: String?
)

Add extension fun VideoEntity.toDomain(): VideoItem
Add extension fun TdApi.Message.toEntity(chatId: Long): VideoEntity?
  (return null if content is not MessageVideo)

──────────────────────────────────────────
FILE 5: domain/repository/VideoRepository.kt (interface)
──────────────────────────────────────────
interface VideoRepository {
  fun observeVideos(chatId: Long): Flow<List<VideoItem>>
  fun searchVideos(chatId: Long, query: String): Flow<List<VideoItem>>
  suspend fun fetchAndCacheVideos(chatId: Long, fromMessageId: Long = 0): Result<Int>
  suspend fun getStreamableUri(fileId: Int): Result<String>
  suspend fun clearCache(chatId: Long)
}

──────────────────────────────────────────
FILE 6: data/repository/VideoRepositoryImpl.kt
──────────────────────────────────────────
@Singleton class VideoRepositoryImpl @Inject constructor(
  private val messageSource: MessageSource,
  private val videoDao: VideoDao
) : VideoRepository

Implement each method:

fetchAndCacheVideos:
  - call messageSource.getMessages(chatId, fromMessageId)
  - map each TdApi.Message to VideoEntity using toEntity()
  - filter non-null, insert with videoDao.insertAll()
  - return Result.success(count of inserted videos)
  - wrap everything in try/catch, returning Result.failure on exception

getStreamableUri:
  - check if localFilePath exists → return "file://$localFilePath"
  - else: collect messageSource.downloadFilePart(fileId) flow
  - when the first UpdateFile arrives with downloadedPrefixSize > 0,
    return the local.path as a "file://" URI immediately
    (streaming starts before full download)
  - also call videoDao.markCached() when download completes

observeVideos / searchVideos:
  - delegate to DAO, map Flow<List<VideoEntity>> to Flow<List<VideoItem>>
    using .map { list -> list.map { it.toDomain() } }

──────────────────────────────────────────
FILE 7: di/DatabaseModule.kt
──────────────────────────────────────────
@Module @InstallIn(SingletonComponent::class) object DatabaseModule:
  @Provides @Singleton fun provideDatabase(@ApplicationContext ctx: Context): AppDatabase
  @Provides fun provideVideoDao(db: AppDatabase): VideoDao

──────────────────────────────────────────
FILE 8: di/RepositoryModule.kt
──────────────────────────────────────────
Bind VideoRepositoryImpl to VideoRepository interface.
```

---

---

## ═══════════════════════════════════════
## PHASE 4 — Auth Screens (Compose + ViewModel)
## ═══════════════════════════════════════

```
Generate Phase 4: Authentication UI — Compose screens and ViewModel.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
UI STATE CLASSES
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

sealed class AuthUiState {
  object Idle : AuthUiState()
  object Loading : AuthUiState()
  object WaitingForCode : AuthUiState()
  object WaitingForPassword : AuthUiState()
  object Authenticated : AuthUiState()
  data class Error(val message: String) : AuthUiState()
}

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: presentation/auth/AuthViewModel.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@HiltViewModel class AuthViewModel @Inject constructor(
  private val client: TelegramClient
) : ViewModel()

State:
  val uiState: StateFlow<AuthUiState>

Actions:
  fun submitPhoneNumber(phone: String)
  fun submitOtp(code: String)
  fun submitPassword(password: String)
  fun resetError()

In init block:
  - collect client.authState in viewModelScope
  - map TdApi.AuthorizationState subclasses to AuthUiState:
      AuthorizationStateWaitPhoneNumber → Idle
      AuthorizationStateWaitCode → WaitingForCode
      AuthorizationStateWaitPassword → WaitingForPassword
      AuthorizationStateReady → Authenticated
      AuthorizationStateClosed / Closing → Idle

Each action function:
  - Set state to Loading
  - Launch in viewModelScope
  - Call the appropriate TelegramClient suspend function
  - Catch TelegramException → set Error state
  - Auth state transitions happen automatically via the collector above

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: presentation/auth/PhoneScreen.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
A full Compose screen:
  - Telegram logo (vector drawable asset) at top
  - "Enter your phone number" heading (Material3 headlineMedium)
  - Subtitle text explaining this uses Telegram's own login system
  - OutlinedTextField for country code (prefix, non-editable, "+")
  - OutlinedTextField for phone number (KeyboardType.Phone,
    ImeAction.Done, request focus on launch)
  - A "Send Code" FilledButton
  - CircularProgressIndicator shown when state == Loading
  - Error Snackbar when state == Error
  - LaunchedEffect: if state == WaitingForCode → navigate to OTP screen

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 3: presentation/auth/OtpScreen.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- "Check your Telegram" heading
- Subtitle: "We sent a code to your Telegram app (or SMS)"
- A row of 5 individual BasicTextField boxes (OTP-style input)
  auto-advancing focus to the next box after each digit
- Alternatively: single OutlinedTextField with maxLength = 5,
  centred, large font (headlineSmall), numeric keyboard
- "Verify" FilledButton
- "Resend code" TextButton
- Back to phone screen TextButton
- Loading / Error handling same as PhoneScreen
- LaunchedEffect: if state == Authenticated → navigate to Feed

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 4: presentation/auth/PasswordScreen.kt (2FA)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
- Shown when state == WaitingForPassword (Telegram 2FA cloud password)
- OutlinedTextField with password visual transformation + toggle
- "Enter cloud password" heading
- Submit button
- Error Snackbar

All screens must use:
  - Scaffold + TopAppBar where appropriate
  - Material3 components only (no Material2)
  - Remember state hoisting: TextField values as remember { mutableStateOf("") }
  - viewModel() obtained via hiltViewModel()
```

---

---

## ═══════════════════════════════════════
## PHASE 5 — Feed Screen (Video Grid)
## ═══════════════════════════════════════

```
Generate Phase 5: Video Feed Screen.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
UI STATE
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
data class FeedUiState(
  val videos: List<VideoItem> = emptyList(),
  val isLoading: Boolean = false,
  val isLoadingMore: Boolean = false,
  val error: String? = null,
  val searchQuery: String = "",
  val chatId: Long = DEFAULT_CHAT_ID,   // from BuildConfig or DataStore
  val endReached: Boolean = false
)

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: presentation/feed/FeedViewModel.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@HiltViewModel class FeedViewModel @Inject constructor(
  private val videoRepository: VideoRepository
) : ViewModel()

StateFlow<FeedUiState> exposed as uiState.

In init:
  - Collect videoRepository.observeVideos(chatId) → update uiState.videos
  - Call loadMore() initially

fun loadMore():
  - If already loading or endReached → return
  - Set isLoadingMore = true
  - Get the smallest messageId in current list (for pagination offset)
  - Call videoRepository.fetchAndCacheVideos(chatId, fromMessageId)
  - If result count < 50 → set endReached = true
  - Set isLoadingMore = false

fun onSearchQueryChange(query: String):
  - Update searchQuery in state
  - Cancel any previous search job
  - Debounce 300ms
  - If query is blank: switch back to observeVideos
  - Else: switch to videoRepository.searchVideos(chatId, query)

fun refreshFeed():
  - call videoRepository.clearCache(chatId)
  - reset state, call loadMore()

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: presentation/feed/FeedScreen.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Full Compose screen:

Layout:
  Scaffold {
    Column {
      TopAppBar (
        title = { Text("Videos") },
        actions = { IconButton(settings navigation) }
      )
      SearchBar() — see below
      VideoGrid() — see below
    }
  }

SearchBar composable:
  OutlinedTextField(
    value = query, onValueChange = viewModel::onSearchQueryChange,
    placeholder = "Search videos…",
    leadingIcon = SearchIcon,
    trailingIcon = if query.isNotEmpty() ClearIcon else null,
    modifier = Modifier.fillMaxWidth().padding(horizontal=16.dp, vertical=8.dp),
    singleLine = true
  )

VideoGrid composable:
  LazyVerticalGrid(
    columns = GridCells.Fixed(2),
    contentPadding = PaddingValues(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    items(
      items = videos,
      key = { it.messageId }
    ) { video ->
      VideoCard(video = video, onClick = { navController.navigate("player/${video.fileId}/${video.chatId}/${video.messageId}") })
    }
    if (isLoadingMore) {
      item(span = { GridItemSpan(2) }) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Center) {
          CircularProgressIndicator()
        }
      }
    }
  }

Infinite scroll: use LazyGridState + derivedStateOf to detect when
  lastVisibleItemIndex >= totalItemsCount - 3 → call viewModel.loadMore()

PullRefreshIndicator for swipe-to-refresh.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 3: presentation/feed/VideoCard.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@Composable fun VideoCard(video: VideoItem, onClick: () -> Unit)

Layout (Card with elevation=2.dp, rounded corners 12.dp):
  Box {
    // Thumbnail
    AsyncImage(
      model = ImageRequest.Builder(ctx)
        .data(video.thumbnailFileId)   // custom Coil fetcher handles this
        .crossfade(true)
        .build(),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxWidth().aspectRatio(16f/9f)
    )

    // Play icon overlay
    Icon(Icons.Rounded.PlayCircleFilled, ...,
      modifier = Modifier.align(Center).size(48.dp),
      tint = White.copy(alpha = 0.85f)
    )

    // Duration badge (bottom-right)
    Surface(
      modifier = Modifier.align(BottomEnd).padding(6.dp),
      color = Black.copy(alpha=0.7f),
      shape = RoundedCornerShape(4.dp)
    ) {
      Text(video.durationSeconds.toMMSS(), color=White, fontSize=11.sp,
        modifier = Modifier.padding(horizontal=5.dp, vertical=2.dp))
    }
  }

  // Below thumbnail
  Column(Modifier.padding(8.dp)) {
    Text(video.caption.ifBlank { "Video" },
      maxLines = 2, overflow = TextOverflow.Ellipsis,
      style = MaterialTheme.typography.bodyMedium)
    Spacer(4.dp)
    Row(horizontalArrangement = Arrangement.SpaceBetween) {
      Text(video.fileSizeBytes.toReadableSize(), style=labelSmall, color=secondary)
      Text(video.dateUnix.toRelativeDate(), style=labelSmall, color=secondary)
    }
  }

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 4: data/remote/TelegramThumbnailFetcher.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
A custom Coil Fetcher<Int> (where Int = thumbnailFileId):
  - Implement Fetcher<Int> and FetcherFactory<Int>
  - In fetch(): call messageSource.getThumbnailBytes(fileId)
  - Return SourceResult wrapping the byte array as a BufferedSource
  - Register in a custom ImageLoader in di/CoilModule.kt:
      @Provides @Singleton fun provideImageLoader(ctx, factory): ImageLoader

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
UTILITY EXTENSIONS (presentation/common/Extensions.kt)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
fun Int.toMMSS(): String   // 150 → "2:30"
fun Long.toReadableSize(): String  // 15_000_000 → "14.3 MB"
fun Int.toRelativeDate(): String   // unix timestamp → "2 hours ago"
```

---

---

## ═══════════════════════════════════════
## PHASE 6 — Player Screen
## ═══════════════════════════════════════

```
Generate Phase 6: Full-Screen Video Player Screen.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: presentation/player/PlayerViewModel.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@HiltViewModel class PlayerViewModel @Inject constructor(
  private val videoRepository: VideoRepository,
  savedStateHandle: SavedStateHandle
) : ViewModel()

Extract fileId: Int, chatId: Long, messageId: Long from SavedStateHandle.

sealed class PlayerState {
  object Loading : PlayerState()
  data class Ready(val uri: String, val video: VideoItem) : PlayerState()
  data class Error(val message: String) : PlayerState()
}

val playerState: StateFlow<PlayerState>

init:
  - set Loading
  - launch in viewModelScope + Dispatchers.IO:
      val uriResult = videoRepository.getStreamableUri(fileId)
      if uriResult.isSuccess:
          set Ready(uri, video metadata)
      else:
          set Error(uriResult.exceptionOrNull()?.message ?: "Failed")

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: presentation/player/PlayerScreen.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Full Compose screen for video playback:

1. LOCK ORIENTATION TO LANDSCAPE
   val context = LocalContext.current
   DisposableEffect(Unit) {
     val activity = context as Activity
     activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
     onDispose { activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
   }

2. HIDE SYSTEM BARS
   Use WindowInsetsControllerCompat to hide system bars (immersive mode)
   Restore on dispose.

3. BUILD EXOPLAYER
   val exoPlayer = remember {
     ExoPlayer.Builder(context).build().apply {
       playWhenReady = true
       videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING
     }
   }
   DisposableEffect(uri) {
     val mediaItem = MediaItem.fromUri(Uri.parse(uri))
     exoPlayer.setMediaItem(mediaItem)
     exoPlayer.prepare()
     onDispose { exoPlayer.release() }
   }

4. PLAYER VIEW
   AndroidView(
     factory = { ctx ->
       PlayerView(ctx).apply {
         player = exoPlayer
         useController = true
         controllerAutoShow = true
         controllerShowTimeoutMs = 3000
         setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
       }
     },
     modifier = Modifier.fillMaxSize().background(Color.Black)
   )

5. OVERLAY — top bar (visible on tap)
   AnimatedVisibility(controlsVisible) {
     TopAppBar(
       title = { Text(video.caption, maxLines=1, overflow=Ellipsis) },
       navigationIcon = { IconButton(onClick=back) { Icon(ArrowBack) } },
       colors = TopAppBarDefaults.topAppBarColors(containerColor=Black.copy(0.6f))
     )
   }

6. HANDLE STATES
   Loading → Box(fillMaxSize, Black) { CircularProgressIndicator(Modifier.align(Center)) }
   Error   → ErrorMessage composable with retry button

7. KEEP SCREEN ON
   DisposableEffect(Unit) {
     val window = (context as Activity).window
     window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
     onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
   }
```

---

---

## ═══════════════════════════════════════
## PHASE 7 — Navigation & App Entry Point
## ═══════════════════════════════════════

```
Generate Phase 7: Navigation graph, MainActivity, and Application class.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: presentation/navigation/NavGraph.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Define a sealed class or object Screen with:
  object Phone : Screen("auth/phone")
  object Otp : Screen("auth/otp")
  object Password : Screen("auth/password")
  object Feed : Screen("feed")
  data class Player(...) : Screen("player/{fileId}/{chatId}/{messageId}")
  object Settings : Screen("settings")

NavHost with startDestination determined by the current TDLib auth state:
  - If AuthorizationStateReady → start at Feed
  - Else → start at Phone

Composable destinations:
  composable(Screen.Phone.route) { PhoneScreen(navController) }
  composable(Screen.Otp.route) { OtpScreen(navController) }
  composable(Screen.Password.route) { PasswordScreen(navController) }
  composable(Screen.Feed.route) { FeedScreen(navController) }
  composable(
    route = "player/{fileId}/{chatId}/{messageId}",
    arguments = listOf(
      navArgument("fileId") { type = NavType.IntType },
      navArgument("chatId") { type = NavType.LongType },
      navArgument("messageId") { type = NavType.LongType }
    )
  ) { PlayerScreen(navController) }
  composable(Screen.Settings.route) { SettingsScreen(navController) }

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: MainActivity.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@AndroidEntryPoint class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TelegramVideoTheme {
        val navController = rememberNavController()
        NavGraph(navController)
      }
    }
  }
}

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 3: TelegramVideoApp.kt (Application class)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@HiltAndroidApp
class TelegramVideoApp : Application() {
  override fun onCreate() {
    super.onCreate()
    // TDLib initialised lazily via TelegramClient singleton
  }
}

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 4: presentation/theme/Theme.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Material3 theme with:
  - Dynamic colour (Android 12+) with fallback colour scheme
  - Dark theme support (isSystemInDarkTheme())
  - Font family: use a Google Font (e.g. Nunito) loaded via
    GoogleFont provider or bundled .ttf asset
  - Custom typography scale (headlineMedium, bodyMedium, labelSmall)
```

---

---

## ═══════════════════════════════════════
## PHASE 8 — Settings Screen
## ═══════════════════════════════════════

```
Generate Phase 8: Settings Screen.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: presentation/settings/SettingsViewModel.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
@HiltViewModel using:
  - DataStore<Preferences> for storing chatId (Long)
  - VideoRepository for cache clearing
  - TelegramClient for logout

Expose:
  val currentChatId: StateFlow<Long>

fun saveChatId(newId: Long)
fun clearCache()
fun logout() → client.logOut() then navigate to Phone

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: presentation/settings/SettingsScreen.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Scaffold with TopAppBar ("Settings", back arrow)

LazyColumn of settings items:

Section: "Source"
  - OutlinedTextField for Channel/Group ID (Long input)
  - Helper text: "Negative ID for channels, e.g. -1001234567890"
  - Save button

Section: "Cache"
  - ListItem "Clear video cache"
    - trailing: IconButton(delete icon)
    - onClick: viewModel.clearCache() with confirmation AlertDialog

Section: "Account"
  - ListItem "Log out"
    - trailing: Icon(ExitToApp)
    - onClick: show AlertDialog → confirm → viewModel.logout()

Section: "About"
  - ListItem "Version" + trailing Text(BuildConfig.VERSION_NAME)
  - ListItem "Powered by TDLib" + trailing Text("Official Telegram Library")
```

---

---

## ═══════════════════════════════════════
## PHASE 9 — Error Handling & Edge Cases
## ═══════════════════════════════════════

```
Generate Phase 9: Comprehensive error handling and edge cases.

For each scenario below, write the complete Kotlin handling code:

1. NETWORK LOSS DURING STREAMING
   - ExoPlayer listener: onPlayerError → show Snackbar "Connection lost"
   - Add retry button that calls exoPlayer.prepare() + exoPlayer.play()
   - Use Player.Listener override in a DisposableEffect

2. TDLib NOT INITIALISED
   - In TelegramClient.send(), if clientId == 0 → throw
     TelegramException(0, "TDLib not initialised")
   - AuthViewModel catches this and shows a user-friendly error

3. FILE TOO LARGE (> 2GB)
   - In VideoRepositoryImpl.getStreamableUri(), check fileSizeBytes
   - If > 2_000_000_000L → return Result.failure with
     "File too large to stream (>2GB)"

4. EMPTY CHANNEL (no video messages)
   - FeedUiState: add val isEmpty: Boolean = videos.isEmpty() && !isLoading
   - In FeedScreen: show EmptyState composable when isEmpty == true
   - EmptyState: centered icon (VideoOff), text "No videos found",
     "Refresh" button

5. AUTH CODE EXPIRED
   - TelegramClient catches TdApi.Error code 400 "PHONE_CODE_EXPIRED"
   - Re-throw as TelegramException(400, "Code expired — request a new one")
   - OtpScreen Snackbar shows this message

6. SESSION EXPIRED (kicked out remotely)
   - Collect client.authState in NavGraph-level ViewModel
   - If state transitions to AuthorizationStateClosed unexpectedly:
     navigate to Phone screen, show "Session ended" Snackbar

7. THUMBNAIL LOAD FAILURE
   - Coil ImageRequest: .error(R.drawable.ic_video_placeholder)
   - .placeholder(shimmer effect using AnimatedVisibility + gradient)

8. ROOM DATABASE MIGRATION
   - Since version = 1, add a comment block explaining how to handle
     future migrations using Migration(1, 2) { ... }
```

---

---

## ═══════════════════════════════════════
## PHASE 10 — Testing
## ═══════════════════════════════════════

```
Generate Phase 10: Unit and integration tests.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 1: test/FeedViewModelTest.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Use:
  - JUnit 4
  - Mockito-Kotlin (mock<VideoRepository>())
  - Kotlin Coroutines Test (TestDispatcher, runTest)
  - Turbine (flow testing)

Tests:
  - initial state is Loading
  - loadMore() populates videos list
  - loadMore() sets endReached when fewer than 50 items returned
  - onSearchQueryChange() debounces and calls searchVideos
  - refreshFeed() clears cache then reloads

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 2: test/VideoRepositoryImplTest.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Mock MessageSource + VideoDao
Tests:
  - fetchAndCacheVideos filters non-video messages correctly
  - fetchAndCacheVideos inserts only VideoEntity items into DAO
  - getStreamableUri returns file:// path for cached files
  - getStreamableUri starts download for non-cached files

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 3: androidTest/VideoDaoTest.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Use Room in-memory database:
  Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

Tests:
  - insertAll then observeAll emits correct list
  - search filters by caption correctly
  - markCached updates localFilePath and isCached
  - clearAll removes all rows for a chatId

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FILE 4: test/ExtensionsTest.kt
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Tests for utility extensions:
  - 0.toMMSS() == "0:00"
  - 90.toMMSS() == "1:30"
  - 3661.toMMSS() == "61:01"
  - 1_048_576L.toReadableSize() == "1.0 MB"
  - 500L.toReadableSize() == "500 B"
```

---

---

## ═══════════════════════════════════════
## PHASE 11 — Final Integration Checklist
## ═══════════════════════════════════════

```
Generate Phase 11: Final integration checklist and common pitfalls.

Output a detailed checklist covering:

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
TDLIB SETUP CHECKLIST
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
[ ] libtdjni.so present in jniLibs/arm64-v8a/
[ ] libtdjni.so present in jniLibs/x86_64/
[ ] tdlib.jar added to app/libs/ and included in build.gradle.kts
[ ] System.loadLibrary("tdjni") called before any TDLib usage
[ ] TDLib database directory set to context.filesDir (not cache dir)
[ ] API_ID and API_HASH set in local.properties + BuildConfig fields
[ ] SetTdlibParameters called before any other TDLib function
[ ] All TDLib calls are off the main thread

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
COMMON PITFALLS & FIXES
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
PITFALL: "libtdjni.so not found" at runtime
FIX: Ensure packagingOptions does not strip .so files.
     Add: packagingOptions { jniLibs.keepDebugSymbols.add("**/libtdjni.so") }

PITFALL: TDLib callback never fires
FIX: The Client.receive() loop must run continuously in a coroutine.
     Do not call receive() on the main thread. Check that the coroutine
     is not cancelled prematurely.

PITFALL: ExoPlayer shows "Source error" immediately
FIX: The file:// URI must point to a file that exists and is readable.
     Check TDLib's local.isDownloadingActive / downloadedPrefixSize > 0
     before passing the URI to ExoPlayer.

PITFALL: Thumbnails never load
FIX: TDLib thumbnails are small files and must be downloaded before
     they can be read. Call DownloadFile with the thumbnail's fileId
     first. Check that the custom Coil fetcher is registered in the
     ImageLoader before any AsyncImage calls.

PITFALL: Room crash: "Cannot access database on the main thread"
FIX: All DAO suspend functions must be called from a coroutine with
     Dispatchers.IO context. Room suspend functions handle this
     automatically, but check that no @Query is called synchronously.

PITFALL: Hilt "cannot find symbol" compilation errors
FIX: Ensure KSP (not KAPT) is used for both Hilt and Room.
     Check that hilt-compiler and room-compiler use the ksp() config.

PITFALL: OTP screen not receiving code
FIX: TDLib sends the code to the Telegram app (or SMS).
     After SetAuthenticationPhoneNumber succeeds, the user must open
     their Telegram app to find the code. The UpdateAuthorizationState
     will emit AuthorizationStateWaitCode when ready.

PITFALL: Channel messages not loading
FIX: The chatId for a channel must be negative (e.g. -1001234567890).
     Call GetChat(chatId) first to ensure the chat is joined/subscribed
     in TDLib's local cache before calling GetChatHistory.

PITFALL: Compose recomposition causing ExoPlayer to reset
FIX: Create ExoPlayer inside remember { } and release in
     DisposableEffect. Never create ExoPlayer directly in composition.

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
PERFORMANCE CHECKLIST
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
[ ] LazyVerticalGrid items keyed by messageId (key = { it.messageId })
[ ] AsyncImage uses .crossfade(true) + .memoryCacheKey(fileId.toString())
[ ] Room Flow queries collected with lifecycleScope.repeatOnLifecycle
[ ] StateFlow updates use .update { copy(...) } not assignment
[ ] Search debounce set to 300ms minimum
[ ] TDLib receive loop uses timeout = 10.0 seconds
[ ] ExoPlayer uses SurfaceView (default) not TextureView for performance

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
PROGUARD RULES (app/proguard-rules.pro)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
Output the exact ProGuard rules needed to prevent TDLib, Room,
ExoPlayer, and Hilt classes from being stripped in release builds.

-keep class org.drinkless.tdlib.** { *; }
-keepclassmembers class org.drinkless.tdlib.TdApi** { *; }
-keep class androidx.media3.** { *; }
-dontwarn org.drinkless.**

━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
FINAL SIGN-OFF PROMPT (paste at the end)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
"Review all generated code. Find any file that:
 (a) has an unresolved import,
 (b) uses a deprecated API,
 (c) calls TDLib on the main thread,
 (d) has a missing @HiltViewModel or @Inject annotation,
 (e) creates a coroutine without a proper scope.
List each issue with file name, line description, and the corrected code.
Then confirm: READY TO BUILD."
```

---

*End of prompt guide. Feed phases to your AI assistant one at a time,
 starting with the MASTER PROMPT.*
