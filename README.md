# Companion for WhatsApp Web

A premium Kotlin/Jetpack Compose Android shell around **the unmodified official** `https://web.whatsapp.com/` experience. It is intentionally not a WhatsApp client and does not attempt to modify WhatsApp, automate QR authentication, inject JavaScript, extract messages, or bypass its security controls.

> **Independent project:** not affiliated with, endorsed by, or sponsored by WhatsApp or Meta.

## Included deliverables

- `WaCompanion-debug.apk` — debug APK built from this source; the SHA-256 for each distributable build is published in its GitHub Release
- `app/` — Android application source
- Gradle wrapper (`./gradlew`) and project configuration

## Product implementation

### Native companion shell
- Material 3 Compose UI with dynamic Material You colour, dark/light/system choices, rounded cards, edge-to-edge layout, haptics, accessibility labels, animated tab content, bottom navigation, drawer, searchable quick actions, and a settings surface.
- Android 13 adaptive launcher icon with a monochrome themed-icon layer, round launcher variant, and a dedicated white-silhouette notification icon. Native UI uses Material Symbols consistently; download-completion notifications use the companion’s own Android notification channel.
- Welcome/onboarding and in-app linking guide for both official WhatsApp Web methods: **Scan QR** and **Link with phone number**. The companion does not recreate either process—it keeps the official page unmodified. For number linking, the user selects *Link with phone number* on the official page, then confirms the eight-character code from their primary WhatsApp app via *Linked devices*. No phone number or linking code enters companion storage.
- Home dashboard with web-workspace state, last activity, download/storage summaries, shortcuts, and device-care status.
- Native Downloads and Media tabs backed by Room. The downloads tab has search, type filters, state/progress rows, cancellation and local-record deletion. Android's system `DownloadManager` owns transfers and its standard notification.
- Two explicitly separate messaging modes: **Personal Web Companion** for an official linked-device WebView session, and **Business Inbox** for a separately configured official WhatsApp Business Cloud API backend. Business mode never receives personal WebView cookies, QR codes, or linked chats.

### Secure official WebView
- `WebWorkspace.kt` embeds only the official HTTPS WhatsApp domains; other top-level links move to the user’s browser.
- Desktop user agent, DOM storage/cookies for session restoration, system file picker uploads, a download listener, and runtime camera/microphone/location mediation only after a request from an official WhatsApp origin.
- No JavaScript bridge or script injection; file-system access and mixed content are disabled, Safe Browsing is enabled where Android supports it, and TLS certificate errors are always cancelled.
- WhatsApp Web cookies are managed by the Android WebView profile. The companion stores only encrypted **metadata** (visited state / last sync timestamp) and never stores credentials.
- Logout removes WebView cookies and WebStorage only for the companion. It never signs the user out of WhatsApp on their phone.

### Privacy and local data
- Android Keystore-backed encrypted preferences for sensitive companion metadata; SQLCipher-encrypted Room storage for download records; DataStore for normal preferences; Hilt, ViewModels, coroutines, Flow and repository boundaries.
- App lock through AndroidX BiometricPrompt, supporting strong biometrics (including supported face unlock) or the device’s PIN/pattern/password. The lock control is unavailable unless the device has secure authentication enrolled.
- App-level options for Recents protection, thumbnail hiding, gallery suppression through `.nomedia`, private download deletion, screen-shot blocking, notification preference, and logout cleanup of WebView cookies, WebStorage, cache, form data and history.
- A native Privacy & storage report identifies encrypted records, local usage, cache use, and gallery exposure without exposing cookie values.
- `FLAG_SECURE` protects screenshots when chosen, and Android 13+ uses `setRecentsScreenshotEnabled(false)` for Recents protection.
- No analytics SDK is included. Backups are disabled and cleartext networking is prohibited.

## Optional Business Cloud API backend

`business-backend/` is a dependency-free Node 22 server starter for the official WhatsApp Business Cloud API. It validates Meta webhook signatures, encrypts retained normalized business records, and keeps Meta access tokens on the server. It requires a Meta Business portfolio, WABA, business phone number, HTTPS webhook, and server secrets before it can exchange real business messages. It cannot connect to a user’s QR- or phone-number-linked personal WhatsApp account. See [`business-backend/README.md`](business-backend/README.md).

## Build

### Requirements
- JDK 17
- Android SDK Platform 35 and Build Tools 35
- Android Studio Ladybug+ or Gradle 8.11.1

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/Android/Sdk
./gradlew :app:assembleDebug
```

The APK will be produced at `app/build/outputs/apk/debug/app-debug.apk`. The checked-in `WaCompanion-debug.apk` was built successfully with the command above.

## Install the APK

Use the direct `.apk` published on the project’s **Releases** page. Do **not** attempt to install a downloaded GitHub Actions artifact ZIP: extract it first, or preferably use the direct release APK.

- Requires Android 13 (API 33) or newer.
- Permit your browser or file manager to install unknown apps when Android asks.
- If Android reports **“There was a problem parsing the package”**, download the APK again, ensure the filename ends in `.apk` rather than `.zip`, and check the device is running Android 13+.
- Releases from v0.2.0 onward use the project’s persistent production signing key. If upgrading from an older debug-signed build, uninstall that old build once before installing the production-signed release.

See [INSTALL.md](INSTALL.md) for full troubleshooting.

## Continuous integration

`.github/workflows/android.yml` validates the Gradle wrapper, pins action revisions, uses Temurin JDK 17, builds and verifies the debug APK on every push and pull request, and builds a persistent-key **production-signed release APK** only on trusted pushes to `main`. It verifies ZIP integrity, Android signatures, and writes a SHA-256 file. Dependabot and a scheduled CodeQL Kotlin/Java analysis workflow are also configured.

## Architecture

```
ui/                    Compose shell, screens and WebView host
ui/theme/              Material 3 / Material You theme
data/                  DataStore preferences, encrypted session metadata, repository
data/local/            Room database and download entities
di/                    Hilt bindings
```

`AppViewModel` provides observable app settings, session metadata and download records. `WebViewViewModel` owns only hand-off of official-page downloads to the repository. This keeps the native UI separate from the official web content.

## Intentional boundaries and platform caveats

- Connection/login status is not inferred by scraping or injecting into WhatsApp Web. The page itself remains the source of truth.
- Android's platform `DownloadManager` provides cancel/progress/completion handling. Native pause/resume and byte-range retry are not consistently exposed for every server or Android release, so they should only be advertised when a future custom, resumable transfer implementation can verify server support.
- The gallery currently indexes local downloads managed by this companion; it does not read WhatsApp conversations or alter remote media.
- Camera, microphone, and location are never pre-granted. Android prompts the user only if the official website requests that capability.

## Verification

Source compilation and a full debug APK assembly completed successfully:

```text
./gradlew --no-daemon --max-workers=1 :app:assembleDebug
BUILD SUCCESSFUL
```
