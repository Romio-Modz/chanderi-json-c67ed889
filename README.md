# Remote Control — ROMIO REMOTE CONTROL

Premium Liquid Glass remote-configuration console for Android.
Powered by ROMIO MODZ · Developed by Romio Shaikh.

Package: `com.romio.remotecontrol`

---

## Stack

- Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, JDK 17
- Jetpack Compose + Material 3 (BOM 2024.11.00)
- Room 2.6.1 (KSP)
- Retrofit 2.11 + OkHttp 4.12 + Gson
- Android Keystore (AES-256-GCM) for the GitHub token
- MVVM + repository pattern, manual DI (`AppContainer`)

## Build

1. Open the project folder in Android Studio (Ladybug or newer).
2. Use the bundled Gradle wrapper (pinned to Gradle 8.9): `./gradlew assembleDebug`
   or `gradlew.bat assembleDebug` on Windows.
3. Sync, then Run on a device/emulator running Android 8.0+ (minSdk 26).

Release build is minified; Gson DTOs and Room models are kept via
`app/proguard-rules.pro`.

> The wrapper is committed so CI does not generate one with a newer Gradle
> release. AGP 8.7.3 is validated against Gradle 8.9.

## What is real

- Every screen reads/writes Room; no placeholder arrays.
- GitHub connection validates the token against `GET /user` before accepting it.
- Publishing uses the GitHub Contents API: read SHA, PUT base64 content, retry
  once on 409 conflict, then derive the Raw URL from the confirmed
  owner/repo/branch/path. No fabricated URLs.
- Each publish also refreshes a single fixed release asset (`romio-live`). The
  shared link is
  `https://github.com/owner/repo/releases/download/romio-live/file.json`, which
  resolves through a `no-cache` redirect to the newest bytes — so key/config
  changes appear immediately instead of waiting for the 5-minute
  `raw.githubusercontent.com` cache. The raw file is still committed for normal
  GitHub browsing.
- Failed publishes are surfaced with the API error; nothing is marked published
  unless the commit succeeds.
- Hand-written JSON is never a dead end: unquoted dates (`09/12/2026`,
  `2026-12-09`, `09.12.2026`) and trailing commas are repaired automatically on
  Publish/Format/Import, and a still-quirky file is uploaded as written instead
  of being blocked.
- The JSON tab can publish without a manual repo selection: it creates its own
  repository per config (or uses the repo set in GitHub Manager) and falls back
  to the default branch.
- Raw URL Manager tests/fetches real HTTPS endpoints and validates JSON.
- Token stored encrypted with a non-exportable Keystore key; headers are
  redacted in OkHttp logs; cleartext traffic is disabled in the manifest.

## Project map

```
app/src/main/java/com/romio/remotecontrol/
├── MainActivity.kt              edge-to-edge Compose host
├── RomioApp.kt                  Application + AppContainer + VM factory
├── data/
│   ├── SettingsStore.kt         persisted settings + StateFlow
│   ├── local/                   Room entities, DAOs, database
│   ├── model/Models.kt          config + UI domain models
│   ├── remote/                  Retrofit API, DTOs, GitHub repository
│   └── repo/Repositories.kt     config assembly + first-run seeding
├── security/TokenVault.kt       Keystore AES/GCM vault
├── util/JsonCodec.kt            single source of truth for JSON shape
├── vm/                          eight ViewModels
└── ui/
    ├── components/              Liquid Glass kit + dialog chrome
    ├── navigation/AppNav.kt     routes + glass bottom bar
    ├── screens/                 dashboard, dialogs, features, JSON,
    │                            URLs, GitHub, settings, dialog editor
    └── theme/Theme.kt           dark/light schemes + typography
```

## Publishing workflow

1. **Dialog Manager** — create/edit dialogs (title, message, image,
   background, buttons, actions, priority, expiry, visibility, enable).
2. **Key & Feature Manager** — toggle feature flags, maintenance,
   update notifications, modules; add custom flags.
3. **JSON Editor** — Visual mode edits the same document as Raw mode.
   Raw mode has line numbers, JSON syntax coloring, validation, format,
   search/replace, undo/redo, copy, save, import/export via the system file
   picker, and dialog preview. `Sync from managers`
   folds the Room dialog/feature state into the document.
4. **GitHub Manager** — connect token, pick repo/branch, browse JSON files,
   or type a path, then save defaults.
5. **Publish Update** — validates, saves locally, reads remote SHA, commits,
   derives the real Raw URL, stores history + saved endpoint.
6. **Settings → Backups** — restore any previous version as a new document.

## Published JSON shape

```json
{
  "project": "romio-config",
  "version": 1733700000000,
  "dialog": {
    "enabled": true,
    "visible": true,
    "title": "ROMIO MODZ",
    "message": "New update available!",
    "image": "https://example.com/image.png",
    "background": "",
    "priority": 0,
    "buttons": [
      { "text": "UPDATE", "action": "open_url", "url": "https://example.com" },
      { "text": "CLOSE", "action": "dismiss" }
    ]
  },
  "features": {
    "premium_dialog": true,
    "update_notification": true,
    "maintenance_mode": false,
    "module_one": true,
    "module_two": false
  }
}
```

`version` inside the document is a generation timestamp; the console tracks a
separate monotonically increasing publish version in Settings/History.

## Client fetch (authorized apps)

```kotlin
// language: Kotlin
suspend fun fetchConfig(rawUrl: String): String? = withContext(Dispatchers.IO) {
    runCatching {
        val req = Request.Builder().url(rawUrl).build()
        OkHttpClient().newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code}")
            res.body?.string()
        }
    }.getOrNull()
}
```

Parse defensively: treat missing keys as defaults, check `dialog.expires_at`,
and respect `features.maintenance_mode` before rendering anything.

## Liquid Glass implementation note

The UI is a layered glass system: gradient canvas with radial light pools,
translucent panels, hairline refractive borders, a pulsing sweep-gradient edge
glow on active cards, press-scale feedback, animated toggles and a premium
loader. True backdrop blur of content *behind* a panel requires either Android
12+ `RenderEffect` capture or a library such as Haze; this project deliberately
ships without extra rendering dependencies, so the glass is composited from
translucency and gradients. Adding Haze is a drop-in upgrade if you want true
backdrop sampling.

## Token scope

Use a **classic** GitHub personal access token (`ghp_…`) with:

- `repo` — create repositories and read/write files
- `delete_repo` — optional, only if you want to delete repositories from the app
- `read:user` — optional, to detect the account name

That covers everything the app does. A fine-grained token also works, but then
it needs Contents + Administration write and is not required.

## Security posture

- HTTPS only (`usesCleartextTraffic=false`, URL validation for saved endpoints)
- Token sealed with Android Keystore, deleted on disconnect
- No token in published JSON, Raw URLs, or logs
- JSON validated before save/publish
- Publish history doubles as rollback source
- No private user data collected

## Branding

ROMIO REMOTE CONTROL
Powered By ROMIO MODZ
Developed By Romio Shaikh
