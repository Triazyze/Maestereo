# Music Player — Project Specification

> **Status:** MVP definition  
> **Platform:** Android  
> **Product name:** Maestereo  
> **Document language:** English  
> **Implementation language:** Kotlin

## 1. Project overview

Build a **local-first, general-purpose Android music player** with a useful, reliable search engine. The first release focuses on finding and playing music stored on the device, even when audio metadata is missing or incomplete. Playback must also work with Android's standard wired, speaker, and Bluetooth audio routes, including ordinary Bluetooth car stereos **without Android Auto**.

One of the motivations is selecting music conveniently when using a car stereo, but the product is **not car-only** and must work equally well with headphones, speakers, and the phone itself. Do not add automatic driving detection, a mandatory car mode, or location-based feature restrictions.

The long-term vision is an **intelligent music assistant** that accepts natural-language and voice requests, understands musical intent using an on-device small language model (SLM), and searches across local music and compatible external providers. **That is the destination, not the initial scope.**

### Product principles

- **Music first:** the app must be a good player before becoming an AI assistant.
- **Local first:** core playback and search must work offline.
- **Standard media integration:** support system media controls and compatible wired/Bluetooth peripheral buttons without custom device-specific pairing code.
- **General-purpose experience:** do not design the entire product around driving or require Android Auto.
- **Folder-aware search:** folder names and the complete relative directory hierarchy are searchable data.
- **No fabricated matches:** search returns real indexed tracks; if nothing matches, show an empty state.
- **Simple, maintainable implementation:** choose straightforward code over architecture for its own sake.
- **Future-friendly boundaries:** keep UI, search, playback, and music-source integration separate without prebuilding unused infrastructure.

## 2. MVP scope

### 2.1 In scope

1. **Discover local audio files** through Android's media index (MediaStore).
2. **Read available audio metadata:** title, artist, album, genre when available, duration, and artwork when available.
3. **Preserve file context:** filename, parent folder, and full relative folder path.
4. **Display a music library:** browsable track list with sensible placeholders for missing tags or artwork.
5. **Search using typed keywords** across titles, artists, albums, genres, filenames, and all relevant folder names.
6. **Normalize queries** (case, accents, redundant whitespace and common punctuation) and support basic typo tolerance where practical.
7. **Rank matches** so exact or strong metadata matches usually outrank weaker matches; make results deterministic and explainable during development.
8. **Play local music** with play/pause, previous/next, seeking, queue management, shuffle, and repeat.
9. **Continue playback in the background** and expose the current track, artwork when available, playback state, and transport controls through a Media3 media session, Android system controls, and compatible Bluetooth devices (including car stereos).
10. **Refresh the library** on app startup and through a manual refresh action. Handle moved, deleted, or newly added files.
11. **Handle failures gracefully:** permission denial, empty library, deleted files, unreadable media, missing metadata, and unsupported audio formats.
12. **Provide user-triggered on-device speech-to-text** through Android's `SpeechRecognizer` when the device supports it, then submit the transcript to the existing search flow.

### 2.2 Explicitly out of scope for the MVP

- SLM, LLM, generative AI, prompt handling, or semantic/vector search.
- Continuous microphone input, wake words, background microphone capture, or system-wide voice commands.
- Natural-language commands such as `Play something like Skyrim`. The MVP is **keyword search**, not an assistant.
- YouTube, SoundCloud, streaming providers, online catalogs, or provider account sign-in.
- Cloud sync, user accounts, a dedicated backend, or remote databases.
- AI audio classification, mood detection, or automatic genre inference from waveforms.
- Automatic editing of files' embedded tags.
- Complex user-created metadata/tag management, playlist synchronization, or recommendations.
- A separate iOS application.
- Android Auto's navigable car UI, Google Cast, and custom Bluetooth pairing/protocol implementations.
- Automatic driving detection, speed monitoring, location-based restrictions, or a required car-specific interface.

**Scope rule:** any feature added to the MVP must improve local music discovery or playback directly.

### 2.3 Android system and Bluetooth integration (required in MVP)

The player is a **regular Android media application**, not a Bluetooth manager. Android handles Bluetooth pairing and audio routing. Use Media3's media-session integration to participate in standard media transport controls; do not request Bluetooth permissions or implement Bluetooth protocols merely to play audio through an already connected output device.

**Required behavior:**

- Play audio through the device speaker, wired headphones, and the Android-selected Bluetooth output (headsets, speakers, and ordinary car stereos).
- Support standard external media commands where the device exposes them: play, pause, next, previous, and seek when supported.
- Keep playback available while the phone is locked, the screen is off, or another app is visible, subject to normal Android lifecycle behavior.
- Publish actual track title, artist when known, artwork when available, duration/position, playback state, and available controls through the `MediaSession` and system media notification.
- Keep a **single playback owner** in the Media3 service; Compose screens and external controllers must operate on the same playback session rather than creating separate players.
- Request and respond to audio focus appropriately (e.g., calls, navigation prompts, or another audio application), including pause/duck/resume behavior according to Android conventions.
- Handle an audio output becoming noisy, such as when headphones or a Bluetooth route disconnect, to avoid unexpected playback through the phone speaker.
- Keep playback and UI state synchronized after commands from external devices, the notification, or the lock screen.

**Compatibility expectations and limits:**

- The feature target is **standard Android Bluetooth media playback**, including ordinary car stereos, **not** Android Auto integration.
- Available buttons, seeking support, metadata display, and reconnection behavior vary by device and Android version. Do not promise universal Bluetooth compatibility without physical-device testing.
- A Bluetooth stereo accepting music over A2DP does not necessarily expose its microphone to a future speech-recognition feature; music output and microphone input are separate concerns.
- Resuming playback **after the media service has been destroyed or the phone restarted** is a distinct enhancement that requires explicitly implementing Media3 playback resumption and persistence. Do not claim it works merely because background playback works.

### 2.4 Voice interaction

- Provide a **user-triggered microphone button** in the app. It uses Android's on-device `SpeechRecognizer` only when that capability is available on the device.
- Pass the resulting transcript through the same keyword-search flow as typed text. No semantic interpretation is added at this stage.
- The first version is push-to-talk. Android determines the end of speech; the app does not implement its own voice activity detection.
- Show clear feedback for unavailable recognition, missing microphone permission, no speech, and recognition errors.
- A future optional **Voice mode** may listen for a Maestereo-specific wake word while the app is already running. It must be explicitly enabled from a visible Maestereo screen; it is not a system-wide assistant trigger.
- Sherpa-ONNX remains a candidate to evaluate later for guaranteed offline recognition, keyword spotting, and voice activity detection. Its model size, latency, battery use, and Android compatibility must be validated before adoption.
- Keep the app useful outside a car. No automatic restrictions or separate driving mode are required by this product specification.
- Future voice input may use the phone microphone; use of a connected car's Bluetooth microphone must be validated separately and is **not guaranteed** by music playback support.

## 3. Search behavior and data rules

### 3.1 Searchable information

For each track, collect what is available from the device:

| Information | Source | Notes |
|---|---|---|
| Media ID and content URI | MediaStore | Identify and open the track; do not depend on raw filesystem paths. |
| Title | Audio metadata / MediaStore | If empty, display a cleaned filename stem. |
| Artist | Audio metadata / MediaStore | Optional; do not invent one. |
| Album | Audio metadata / MediaStore | Optional. |
| Genre | Audio metadata / MediaStore | Optional and potentially unreliable. |
| Duration | MediaStore | Used by player and UI. |
| Artwork | Embedded metadata / Android media APIs | Optional; use placeholder when absent. |
| Filename | MediaStore display name | Searchable even without audio tags. |
| Relative directory path | MediaStore `RELATIVE_PATH` | Split into **all folder segments**, not just the parent folder. |
| Parent folder | Derived from relative path | Searchable, but not automatically treated as a genre or artist. |

**Important:** folder names are *search clues*, not verified metadata. A song located under `Rock/` can match `rock`, but the app must not silently rewrite its genre to `Rock`.

### 3.2 Folder-aware examples

```text
Music/
├── Rock/
│   └── AC-DC/
│       └── Highway to Hell.mp3
├── Metal/
│   └── Sabaton/
│       └── The Last Stand.flac
└── Soundtracks/
    └── Video Games/
        └── Skyrim/
            └── Far Horizons.flac
```

Even if all embedded tags are missing:

- Searching `rock` can find `Highway to Hell.mp3` through the folder path.
- Searching `sabaton` can find `The Last Stand.flac` through the folder path.
- Searching `skyrim` or `video games` can find `Far Horizons.flac` through ancestor folders.
- Searching `far horizons` can find the track through its filename.

A folder named `Metal` is not assumed to be an artist, and a folder named `Skyrim` is not assumed to be an album. For the MVP, both are indexed as searchable text.

### 3.3 MVP search pipeline

```text
Typed query
   ↓
Normalize query
   ↓
Match title / artist / album / genre / filename / folder segments
   ↓
Calculate relevance score
   ↓
Sort and show existing tracks
```

Suggested ranking principles, subject to real testing:

1. Exact title match or strong filename match.
2. Strong artist and album matches.
3. Genre matches.
4. Folder path matches, including ancestor folders.
5. Partial matches and typo-tolerant matches.

These are **guidelines**, not hardcoded scores or a claim that filenames always outrank folder matches. Search should consider whether the query is a single category term or multiple words. Keep ranking weights in one place and cover them with tests.

Normalize text consistently for both indexing and querying. Do not implement an elaborate NLP parser in v1. Begin with substring/token matching; add a limited fuzzy-matching algorithm only after establishing a reliable baseline. Avoid expensive fuzzy comparisons against every track on each keystroke: debounce input or use a staged candidate filter when needed.

### 3.4 Indexing and persistence decision

**MVP decision: use MediaStore plus an in-memory search index. Do not add Room/SQLite initially.**

- MediaStore is the source of truth for device audio entries.
- Build an in-memory `MusicTrack` collection and pre-normalized search fields after scanning.
- Rescan on startup and when the user requests refresh.
- Move to Room/SQLite (optionally FTS) **only if** library size, load time, persistent enrichment, or user-added data makes it worthwhile.
- Keep the scan/index interface narrow enough to replace the in-memory implementation later without rewriting the UI.

Android constraints: use **content URIs** to access files and respect scoped storage. `RELATIVE_PATH` is available on Android 10 (API 29) and later. The exact audio read permission varies by Android version, e.g. `READ_MEDIA_AUDIO` on Android 13+ and older compatible storage permissions when relevant.

## 4. Technology decisions

| Area | Technology | MVP status | Reason |
|---|---|---|---|
| Language | **Kotlin** | **Use** | Modern, first-class Android language. |
| UI | **Jetpack Compose** | **Use** | Native declarative Android UI. |
| Build system | **Gradle Kotlin DSL** | **Use** | Native Android project tooling and dependency management. |
| Playback | **AndroidX Media3 / ExoPlayer** | **Use** | Local media decoding, playback, queues, media sessions. |
| Background playback and external controls | **Media3 MediaSessionService + MediaSession** | **Use** | One player/session for background playback, lock-screen controls, and compatible Bluetooth media buttons. |
| Library discovery | **Android MediaStore** | **Use** | Locate media and retrieve indexed metadata and relative paths. |
| Additional tag/artwork reading | **MediaMetadataRetriever**, only where needed | **Optional in MVP** | Fill gaps not covered by MediaStore; avoid unnecessary repeated extraction. |
| Async operations | **Kotlin Coroutines / Flow / StateFlow** | **Use as needed** | Non-blocking scanning/search and observable UI/player state. |
| UI state | **Android ViewModel** | **Use selectively** | Screen-level state that benefits from lifecycle-aware management. |
| Local database | **Room + SQLite** | **Deferred** | Avoid redundant persistence before it solves a real problem. |
| Dependency injection | Manual constructor wiring | **Use initially** | Fewer files and lower complexity than a DI framework. |
| DI framework | Hilt | **Deferred** | Introduce only if dependency wiring becomes difficult to maintain. |
| Background jobs | WorkManager | **Deferred** | Not needed for basic startup/manual library scanning. |
| Speech-to-text | Android `SpeechRecognizer` (on-device where available) | **Use** | Uses the phone's recognition service for user-triggered voice search without bundling a model. |
| Wake word and guaranteed offline recognition | Sherpa-ONNX (candidate) | **Future** | Evaluate its model size, VAD, latency, battery use, and Android compatibility before adoption. |
| On-device SLM | Model/runtime to be benchmarked | **Future** | Natural-language intent and structured commands. |
| Online music providers | Official/authorized provider APIs | **Future** | API access, authentication, terms and playback restrictions must be reviewed separately. |

**Platform baseline:** Android 10 (API 29) or newer is a reasonable proposed minimum because of `RELATIVE_PATH` and scoped-storage behavior. Confirm this choice against device targets when creating the project. Choose current supported compile/target SDK and compatible dependency versions during setup; do not freeze version numbers in this specification.

### Clarification: these are not separate application layers

- **Media3** is a collection of Android media libraries; **ExoPlayer** is its playback engine.
- **MediaStore** is Android's media catalog, not an application database.
- **Room** would be a convenience layer over **SQLite**, not another database.
- **Compose** draws the UI; a **ViewModel** is an optional screen-state holder, not the music engine.

## 5. Architecture

### 5.1 Chosen approach

**Single Android app, one Gradle app module, organized by feature, with lightweight MVVM at the UI boundary.**

This is a **modular monolith by code organization**, not an invitation to create many Gradle modules.

- Compose screens display state and forward user actions.
- Screen-level ViewModels manage UI-specific state where needed.
- Library scanning, search ranking, and playback live outside the UI.
- Playback and its media session live in one media service so they survive leaving the player screen and accept external media commands.
- The UI uses a controller to interact with that session; do not create a second player in a screen.
- Let Android handle audio routing, including Bluetooth; do not add a vehicle-specific abstraction to ordinary playback.
- Shared domain models stay small and practical.
- The project does **not** adopt full Clean Architecture, strict hexagonal layering, or a mandatory UseCase class for every action.

### 5.2 Proposed directory layout

```text
app/src/main/java/<package>/
├── MainActivity.kt
├── ui/
│   ├── library/
│   ├── search/
│   ├── player/
│   ├── components/
│   └── theme/
├── music/
│   ├── model/
│   │   └── MusicTrack.kt
│   ├── library/
│   │   ├── MusicScanner.kt
│   │   └── MusicLibrary.kt
│   ├── search/
│   │   ├── MusicSearchEngine.kt
│   │   └── SearchNormalizer.kt
│   └── playback/
│       ├── PlaybackService.kt
│       └── PlaybackController.kt
└── app/
    └── AppContainer.kt  # only if simple manual wiring needs a home

app/src/test/java/<package>/
└── music/search/
```

The tree is an **initial guide, not a required class inventory**. Do not create placeholder files just to match it. Prefer colocating small helpers with the code that uses them.

### 5.3 Architectural rules

1. **UI must not implement search ranking, media scanning, or playback internals.**
2. **Search logic must not depend on Compose or Android UI classes.** It should be unit-testable with ordinary `MusicTrack` inputs.
3. **Do not create interfaces for every class.** Introduce interfaces for genuine boundaries (e.g. scanner/storage, future external music providers, future SLM engine) when an alternative implementation or test requires them.
4. **Do not duplicate models by default.** Add UI-specific or API-specific models only where a real transformation is needed.
5. **No `UseCase` class per action.** Small operations can be functions in an existing component.
6. **Prefer constructor injection and explicit dependencies** to a dependency-injection framework at MVP scale.
7. **UI-only changes should normally stay in one screen/component.** If adding display text requires edits across six layers, simplify the design.
8. **No backend and no network dependency for MVP functionality.**

### 5.4 Future extension points (design for, do not build yet)

- A future microphone button can trigger speech-to-text, which supplies the same text/command flow used by typed queries; it does not require continuous listening.
- A future `MusicAssistant` can translate text/voice into a **structured search request** instead of directly controlling UI widgets.
- A future provider adapter can implement a small search contract for local, SoundCloud, YouTube, or other authorized sources.
- A future federated search service can merge, deduplicate, and rank results from enabled providers.
- Different providers may require **different playback strategies**; finding a result does not guarantee that its audio can be played inside our app.
- Some APIs require confidential credentials and could justify a small authentication/backend proxy. This must be decided provider by provider.

**Do not create empty adapters, factories, SLM interfaces, or backend services in the MVP.** Keep boundaries clean so they can be introduced when implementation begins.

## 6. Code and repository conventions

### 6.1 Language policy: English everywhere

All project-owned text must be written in **English**, including:

- Package, class, function, variable, constant, and file names.
- User-facing text and string resources (English is the initial UI language).
- Comments, documentation, KDoc, TODO/FIXME notes, and error messages.
- Git commit messages, branch names, pull-request titles/descriptions, and issue descriptions.
- Tests, test names, fixtures, and sample data descriptions written by the team.

Music titles, artist names, album names, and folder names are **user data** and must remain in their original language and spelling where possible. Never translate a user's media metadata as part of indexing.

### 6.2 Kotlin naming and formatting

- Follow the official Kotlin style conventions and use automated formatting (`ktlint` or an equivalent configured formatter).
- Use `PascalCase` for classes, interfaces, objects, and type aliases.
- Use `camelCase` for functions, variables, properties, and parameters.
- Use `UPPER_SNAKE_CASE` for compile-time constants.
- Use descriptive names (`relativeFolderPath`, `normalizedTitle`) instead of unexplained abbreviations.
- Prefer `val` and immutable data structures; use `var` only for necessary mutable state.
- Prefer small, cohesive classes and functions. No arbitrary one-class-per-file or one-function-per-layer rule.
- Avoid wildcard imports, giant utility classes, unnecessary extension functions, and premature abstractions.
- Prefer Kotlin null-safety and explicit handling of missing metadata over placeholder fabricated values in the data model.

### 6.3 Comments and documentation

- Comments explain **why**, constraints, non-obvious behavior, or trade-offs, not what self-explanatory code does.
- Write KDoc for public or subtle APIs that need a contract; do not add boilerplate KDoc to every private helper.
- Keep `TODO` notes specific and actionable, in English; link an issue when appropriate.
- Update this document or an ADR when an important technology or architecture decision changes.

### 6.4 Errors, concurrency, and Android behavior

- Avoid blocking the main thread with file scans, metadata extraction, or heavy search work.
- Use structured concurrency; do not launch unmanaged global coroutines.
- Preserve coroutine cancellation and report meaningful errors to the UI.
- Do not swallow exceptions silently or log personally sensitive file locations unnecessarily.
- Follow Android permission and service lifecycle requirements; release media/session resources correctly.
- Preserve external media controls, audio focus handling, audio-becoming-noisy behavior, and consistent session metadata when changing playback code.
- Do not add Bluetooth-specific permissions, custom device pairing, or driving-state detection without a feature that actually requires them. The user-triggered voice-search feature is the explicit exception that requires microphone permission.
- Centralize UI strings in Android resources rather than hardcoding screen copy throughout Composables.

### 6.5 Tests and quality checks

- Prioritize unit tests for query normalization, folder-segment extraction, ranking, filename fallbacks, and no-match behavior.
- Include fixtures with missing tags, accented words, mixed-case names, duplicate titles, deep folders, and punctuation.
- Add integration/instrumentation tests for MediaStore access and playback behavior where practical.
- Verify playback using wired and Bluetooth outputs, headset/car media buttons, locked-screen controls, background playback, disconnect/reconnect, and interruption by calls or other audio apps on real devices when possible.
- Before merging, run compilation, formatting checks, and relevant tests.
- Avoid adding a test framework or mocking library unless it removes more complexity than it adds.

### 6.6 Git conventions

Use **Conventional Commits**, in English, with short imperative descriptions:

```text
feat: add folder-aware music search
fix: handle tracks with missing artist tags
refactor: simplify playback state handling
test: cover accented filename search
docs: document media indexing decisions
chore: update Android dependencies
```

Recommended branch names:

```text
feat/local-library
feat/music-search
fix/missing-metadata
refactor/playback-service
```

- Keep commits focused and reasonably small.
- Do not mix unrelated formatting changes into feature commits.
- Never commit API secrets, personal media files, machine-specific configuration, or large generated model files.
- Use English commit bodies when additional rationale is needed.

## 7. Implementation milestones

### Milestone 1 — Android player foundation

- Create Kotlin/Compose project and establish formatting/testing conventions.
- Request the appropriate audio permission for the Android version.
- Scan and display local tracks using MediaStore.
- Read essential metadata and preserve filename/folder information.
- Implement Media3 playback with one media session, media notification, and background controls.
- Provide track metadata and working standard transport commands to system and compatible Bluetooth controllers.
- Implement appropriate audio focus and audio-becoming-noisy handling.

**Done when:** a user can open the app, find a local track, play it through a paired Bluetooth output, and use supported external play/pause/skip controls while the phone is locked or another app is visible.

### Milestone 2 — Reliable keyword search

- Create a pure, independently testable search engine.
- Add query normalization, case/accent-insensitive matching, and filename fallback.
- Search all relative folder path segments as well as audio metadata.
- Implement transparent, deterministic ranking and empty states.
- Add unit tests with poorly tagged media.

**Done when:** searches such as `rock`, `sabaton`, `skyrim`, and `far horizons` find the expected tracks from the example directory tree, even with no embedded tags.

### Milestone 3 — Player usability and resilience

- Add search-to-play flow, queue, previous/next, seek, shuffle, and repeat.
- Add library refresh and sensible loading/error states.
- Verify larger libraries, moved/deleted files, and permission changes.
- Refine the UI without changing search or playback logic unnecessarily.

**Done when:** the MVP is usable as an everyday offline music player across phone, wired, and compatible Bluetooth outputs, and remains stable with incomplete metadata.

## 8. MVP acceptance checklist

- [ ] Application starts and works without Internet access.
- [ ] Library scan uses supported Android media APIs and handles permission denial.
- [ ] MP3, FLAC, and other supported local formats can be played on target devices.
- [ ] Background playback and system media controls work, including with the phone locked and another app in the foreground.
- [ ] Audio plays through Android-selected wired and Bluetooth routes (headphones, speaker, and a conventional Bluetooth car stereo where available).
- [ ] Compatible headset/car controls can play, pause, and skip tracks via the media session.
- [ ] Media metadata, artwork if available, playback state, and progress remain consistent across UI, system notification, and compatible external displays.
- [ ] Audio focus interruptions are handled appropriately, and disconnecting an output does not unexpectedly blast music through the phone speaker.
- [ ] Bluetooth and media-button behavior is validated on at least one real compatible device; device-specific limitations are documented.
- [ ] Search includes title, artist, album, genre, filename, parent folder, and ancestor folders.
- [ ] Tracks with no useful embedded metadata are still findable through filename and folders.
- [ ] Searches are case-insensitive and accent-tolerant.
- [ ] Search returns real indexed tracks and a clear empty state for no matches.
- [ ] Sorting is stable and core search rules are unit-tested.
- [ ] Playback controls and queue behave predictably.
- [ ] Refresh updates added, moved, and removed media.
- [ ] Source code, comments, documentation, tests, branches, and commits are in English.
- [ ] No SLM, streaming integration, backend, or unnecessary database was introduced into the MVP.

## 9. Post-MVP roadmap (not committed to a delivery order)

1. **Advanced query understanding:** structured commands, synonyms, and eventually an on-device SLM.
2. **Voice interaction:** a user-triggered microphone button for speech-to-text feeding the same assistant/search flow. Optionally evaluate an explicitly enabled Maestereo wake-word Voice mode that can continue through device lock/background while its foreground service remains active; it is not a system-wide assistant trigger.
3. **Richer local metadata:** optional user tags, aliases, genre/universe relationships, playlists, and persistent indexing when needed.
4. **Audio understanding:** optional embeddings or acoustic classification for mood/style-based search.
5. **Federated search:** local library plus compatible online sources through authorized APIs.
6. **Provider-specific playback:** honor each provider's licensing, SDK, authentication, and playback restrictions.
7. **Optional platform integrations:** consider media-library browsing for Android Auto, Cast, and post-service playback resumption only when explicitly scoped; none is required for ordinary Bluetooth playback.

A future SLM should **interpret intent**, not invent tracks. The application should validate its structured output, search the actual available sources, and return playable or clearly labeled external results.

## 10. Current decisions summary

| Decision | Status |
|---|---|
| Native Android in Kotlin/Compose | **Adopted** |
| Local-only keyword search for first release | **Adopted** |
| Search full folder hierarchy | **Required** |
| MediaStore as device media source | **Adopted** |
| Media3/ExoPlayer with one MediaSessionService for playback | **Adopted** |
| Bluetooth audio and compatible external media controls | **Required for MVP** |
| General-purpose app; car Bluetooth is one use case | **Required** |
| Android Auto / Cast / car-only features | **Not in MVP** |
| User-triggered on-device speech-to-text | **Adopted** |
| SLM, wake word, and continuous voice mode | **Deferred** |
| In-memory index, no app SQLite initially | **Adopted for MVP** |
| Feature-based modular monolith | **Adopted** |
| Lightweight MVVM only where beneficial | **Adopted** |
| Full Clean/hexagonal architecture | **Not adopted** |
| English for all code, comments, docs, and commits | **Required** |
| YouTube/SoundCloud and hybrid search | **Deferred** |

---

*This specification records the current project direction. Keep the implementation pragmatic: build the simplest useful thing, test the search behavior carefully, and introduce complexity only when a concrete requirement justifies it.*
