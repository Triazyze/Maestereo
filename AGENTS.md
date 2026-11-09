# Agent Instructions

## Source of truth

- Read `PROJECT.md` before planning or implementing substantial work. If the specification has not yet been renamed, read `music_player_project_spec.md` instead.
- Follow the current repository code and configuration when they differ from examples in the specification. Report material discrepancies rather than silently changing project direction.
- This file defines **how to work**; the project specification defines **what to build**.
- Keep changes within the requested task. Do not implement roadmap features early.

## Current scope

- Build a **local-first Android music player** using Kotlin and Jetpack Compose.
- The MVP includes local library discovery, metadata and folder-aware keyword search, local playback, background media controls, compatible Bluetooth headset/car stereo controls, queues, shuffle/repeat, and library refresh.
- This is a **general-purpose music player**. Bluetooth car stereo use is an important use case, not a car-only product. Do not introduce a mandatory driving mode, car-state detection, or location/speed-based restrictions.
- The MVP does **not** include SLM/LLM integration, voice recognition, YouTube, SoundCloud, remote APIs, a backend, cloud accounts, or streaming.
- Use MediaStore for local media discovery and Media3/ExoPlayer for playback.
- Start with an in-memory search index. Do not introduce Room/SQLite, a dependency-injection framework, or WorkManager without a demonstrated need and explicit scope approval.
- Preserve the future ability to add AI and external music sources, but do **not** create speculative interfaces, adapters, empty modules, or placeholders for those features now.

## Architecture: pragmatic by design

- Keep **one Android app module** and organize packages by feature/responsibility.
- Use Jetpack Compose for UI and screen-level ViewModels only when they provide a clear state/lifecycle benefit.
- Keep scanning, search ranking, and playback implementation outside Composables.
- The search engine must be testable without Android UI dependencies.
- Keep the one shared Media3 player and media session in an Android `MediaSessionService` so playback works independently of visible screens and external controllers operate on the same session.
- Prefer direct function calls and constructor injection over unnecessary abstraction layers.
- Do not introduce strict Clean Architecture, mandatory use-case classes, layers of DTO/entity/domain/UI model copies, or interfaces for classes with only one implementation and no meaningful boundary.
- Do not add a new file or layer merely to match a design pattern. Prefer the simplest cohesive solution.
- A small UI change should normally be local to the relevant screen/component and, if necessary, a string resource.
- Match existing project conventions before proposing structural changes.

## Language and code style

- Write **all project-authored content in English**: identifiers, UI strings, resources, comments, KDoc, documentation, tests, fixture descriptions, TODOs, issue/PR text, branch names, and commit messages.
- Preserve the original spelling and language of user-owned music titles, artist names, album names, filenames, and folder names.
- Follow official Kotlin style and any formatter already configured in the repository.
- Use `PascalCase` for types, `camelCase` for functions/properties, and `UPPER_SNAKE_CASE` for compile-time constants.
- Prefer descriptive names, immutable values (`val`), small focused functions, and explicit null handling.
- Avoid wildcard imports, magic constants, unexplained abbreviations, global mutable state, and unrelated refactoring.
- Comments should explain non-obvious **why**, constraints, and trade-offs, not narrate obvious code.
- Keep user-visible UI strings in Android string resources.
- Do not introduce new dependencies unless they solve a concrete problem. Explain the need and choose actively maintained, compatible libraries.

## Music search invariants

- Search indexed tracks by title, artist, album, available genre, filename, parent folder, and **every ancestor folder segment** in the relative path.
- Folder names are search clues, **not verified tags**. Never silently infer or overwrite an artist/genre/album from a folder name.
- Tracks without tags must remain searchable through their filenames and folders.
- Normalize indexed terms and queries consistently (case, accents, whitespace, and common punctuation).
- Keep result ranking deterministic and its weighting logic easy to find and test.
- Return only real indexed media entries; never fabricate results or metadata to satisfy a query.
- Use content URIs and supported Android storage APIs; do not assume raw file paths or unrestricted storage permissions.
- Handle permission denial, missing metadata, unreadable/deleted files, empty libraries, and no-match results gracefully.

## Media integration invariants

- Use Media3/ExoPlayer and a **single** `MediaSession` hosted by the playback service; do not create player instances inside Composables or ViewModels.
- Support Android-selected audio routes, including speakers, wired headsets, and paired Bluetooth outputs. Let Android manage Bluetooth pairing/routing; do not add custom Bluetooth protocols for normal media playback.
- Preserve standard media-button controls (play/pause/next/previous and seek when supported), background playback, lock-screen/system media controls, and a synchronized media notification.
- Publish accurate playback state and real track metadata through the media session; do not invent unknown tags.
- Handle audio focus changes and output-disconnection/noisy events so audio interruptions and route changes behave sensibly.
- Treat Android Auto browsing, Cast, playback resumption after service termination, Bluetooth microphone capture, and other advanced integrations as **separate features**, not implied by ordinary Bluetooth output support.
- Do not introduce voice recognition, microphone permissions, a wake-word listener, automatic car detection, or vehicle-specific UI restrictions in the current MVP.
- The future voice feature is **user-triggered via an in-app microphone button** and is planned to use an on-device SLM; do not build its implementation until explicitly requested.
- For playback changes, verify on available hardware where possible: Bluetooth playback, external media buttons, lock-screen/background controls, metadata, interruptions, and disconnection. Report untested cases honestly.

## Implementation workflow

1. Inspect the relevant existing files and project configuration before editing.
2. For nontrivial tasks, state a brief implementation approach; for small tasks, implement directly.
3. Make the **smallest coherent change** that fully satisfies the request. Reuse existing code before creating new classes.
4. Add or update focused tests for behavior changes, especially search normalization, folder matching, ranking, and missing-tag fallbacks.
5. Run the relevant checks available in the environment and report their results accurately.
6. At completion, summarize the implementation, important decisions, and any tests that could not be run.

## Build and verification

- Prefer the project's Gradle wrapper (`./gradlew` on Unix-like systems, `gradlew.bat` on Windows).
- Once the Android project exists, typical checks are `:app:assembleDebug` and `:app:testDebugUnitTest`.
- Run configured lint/format checks when available. Do not claim a task is verified if the checks were not actually run.
- If the Android SDK or other prerequisites are missing, state the limitation rather than inventing a successful build.
- Do not make broad formatting changes or alter generated files unnecessarily.
- Do not run destructive repository commands, delete user data, or change signing/secret configuration without an explicit request.

## Git conventions

- Use English Conventional Commit messages, for example:
  - `feat: add folder-aware search`
  - `fix: handle tracks without metadata`
  - `test: cover search ranking edge cases`
  - `refactor: simplify playback state`
- Keep commits narrowly scoped. Do not create commits unless requested.
- Never commit credentials, API keys, private media files, machine-local paths, or generated model binaries.

## Decision rule

When several implementations are possible, favor the option that is **correct, readable, testable, and easy to change** with the fewest justified moving parts. Future extensibility matters, but speculative architecture is not a feature.
