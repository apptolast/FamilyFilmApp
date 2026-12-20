![GitHub Workflow Status (with event)](https://img.shields.io/github/actions/workflow/status/apptolast/FamilyFilmApp/build.yml)
![GitHub top language](https://img.shields.io/github/languages/top/apptolast/FamilyFilmApp)

![GitHub contributors](https://img.shields.io/github/contributors/apptolast/FamilyFilmApp)
![GitHub issues](https://img.shields.io/github/issues/apptolast/FamilyFilmApp)
![GitHub pull requests](https://img.shields.io/github/issues-pr/apptolast/FamilyFilmApp)


# Fliksy

[Google Play](https://play.google.com/store/apps/details?id=com.apptolast.familyfilmapp) ·
[App Store](https://apps.apple.com/app/fliksy/id6770247680) ·
Privacy policy ([EN](https://albertohidalgo.apptolast.com/en/privacy/family-film) / [ES](https://albertohidalgo.apptolast.com/es/privacy/family-film))

### Description

Fliksy solves the common problem of deciding what movies or TV series to watch when multiple people gather together. It's often difficult to reach consensus since someone has usually already seen what the majority wants to watch, or everyone has different preferences.

The app lets you track the movies and series you've watched and add others to your watchlist. It crosses that information across all group members and recommends titles everyone will enjoy during your next movie night or family gathering. An AI assistant (Gemini) answers movie and series questions and suggests what to watch.

The repository, Gradle module and package name (`com.apptolast.familyfilmapp`) keep the project's original name, FamilyFilmApp.

# Architecture and Technologies

Fliksy ships on **Android and iOS** from a single Kotlin Multiplatform
codebase rooted at `composeApp/`. The Xcode project under `iosApp/` embeds the
KMP framework via the standard `:composeApp:embedAndSignAppleFrameworkForXcode`
Gradle task. There is no CocoaPods integration.

## Design Pattern
**MVVM + Clean Architecture**: stateful Screen + stateless Content + UiState +
ViewModel per feature in `commonMain`. ViewModels are platform-agnostic (no
`@HiltViewModel`, no Android types).

## State Management
**StateFlow + Coroutines** in commonMain. Composables collect with
`.collectAsStateWithLifecycle()`. UI state is exposed as immutable data
classes / sealed interfaces.

## Dependency Injection
**Koin** (BOM 4.2.2). Three modules: `dataModule`, `presentationModule`,
`platformModule` (the latter `expect`/`actual`). Constructor injection only;
`viewModelOf(::X)` plus `koinViewModel<X>()` in composables.

## Firebase (GitLive Multiplatform 3.0)
- **Auth**: email/password, Google (Credential Manager on Android,
  GoogleSignIn-iOS on iOS) and Sign in with Apple (iOS), email verification,
  account deletion
- **Firestore**: real-time `Flow` listeners; structure
  `FFA/{buildType}/users|usernames|groups|movies`, with per-member statuses in
  `groups/{id}/movieStatuses`
- **Storage**: group images
- **Functions**: `chatComplete` (AI assistant, Gemini on Vertex AI),
  `revokeAppleToken` (Sign in with Apple revocation on account deletion) and
  `cleanupDeletedUser` (deletes a user's groups, lists, username and chat
  counter when their Auth account is deleted); see [Cloud Functions](#cloud-functions)
- **Cloud Messaging**: push notifications about new releases, one topic per
  language (`new_releases_es` / `new_releases_en`)
- **Analytics**: `Firebase.analytics.logEvent` in commonMain
- **Crashlytics**: release-only; commonMain wrapper at `firebase/CrashReporter.kt`
- **App Check**: Play Integrity on Android, App Attest on iOS (debug
  provider in debug builds)

## Main Libraries
- **Kotlin 2.5** and **Compose Multiplatform 1.13**: the same UI runs on both platforms
- **Ktor Client 3.6** (OkHttp on Android, Darwin on iOS) for the TMDB API
- **Jetpack Navigation Compose MP 2.10** with `@Serializable` routes
- **Room KMP 2.8** + `sqlite-bundled` 2.7: offline-first local DB
- **Coil 3.7** multiplatform images with the ktor3 network engine
- **kotlinx-coroutines / kotlinx-serialization / kotlinx-datetime**
- **multiplatform-settings 1.3**: SharedPreferences (Android) /
  NSUserDefaults (iOS) façade
- **BuildKonfig 6.1.2**: secrets from `local.properties` into commonMain
- **AdMob**: `play-services-ads` 25.6 on Android, `GoogleMobileAds` on iOS
  (banner, native and app-open ads), with the User Messaging Platform for
  consent and App Tracking Transparency on iOS
- **RevenueCat**: 11.10 on Android, `RevenueCat` 5.x on iOS ("remove ads"
  and the premium AI assistant)
- **Tests**: `kotlin-test` + Mokkery 3.7 in `commonTest`
- **CI/CD**: GitHub Actions; release pipelines driven by Fastlane and
  triggered by `v*` Git tags
- **ktlint** via [jlleitschuh](https://github.com/JLLeitschuh/ktlint-gradle)
  with Compose-specific rules from `io.nlopez.compose.rules:ktlint`

## How to participate?
### Fork the project
To participate in this project, we recommend:

*  **Fork** the project and give it a **star** to support and increase repo visibility.
*  **Create a branch** for developing improvements or new features. Why use a branch? It's better to develop changes in a separate branch to keep your fork clean, allowing you to pull updates we make to the main repository.
*  Merge changes into your branch, resolving any conflicts that may arise.
*  Create a **Pull Request** from your branch to our **develop** branch.
*  We will then review your PR, suggest changes, or accept it to merge your changes into the main repository.

### Configuration

The Kotlin Multiplatform module pulls every secret it needs from the
git-ignored `local.properties` at the project root, exposes them in
`commonMain` via [BuildKonfig](https://github.com/gmazzo/gradle-buildconfig-plugin),
and reads `composeApp/google-services.json` through the Google Services
plugin. Copy `local.properties.example` to `local.properties` and fill in
the keys before running Gradle:

| Key                                    | Where to get it                                                          |
|----------------------------------------|--------------------------------------------------------------------------|
| `sdk.dir`                              | Local Android SDK path (e.g. `~/Library/Android/sdk`)                    |
| `WEB_ID_CLIENT`                        | Firebase console → Authentication → Sign-in providers → Google → Web SDK |
| `TMDB_ACCESS_TOKEN`                    | themoviedb.org → Settings → API → v4 read access token                   |
| `ADMOB_APPLICATION_ID`                 | AdMob console → App settings (Android app)                               |
| `ADMOB_BOTTOM_BANNER_ID`               | AdMob console → Ad units → bottom banner (Android)                       |
| `ADMOB_APP_OPEN_ID`                    | AdMob console → Ad units → app open (Android)                            |
| `ADMOB_NATIVE_HOME_ID`                 | AdMob console → Ad units → native, home (Android)                        |
| `ADMOB_*_IOS` (same four keys)         | The same AdMob values for the iOS app                                    |
| `REVENUECAT_PLAY_SDK_KEY`              | RevenueCat dashboard → Project settings → API keys (Play, prod)          |
| `REVENUECAT_PLAY_SDK_KEY_TEST`         | RevenueCat dashboard → Project settings → API keys (Play, sandbox)       |
| `REVENUECAT_APPSTORE_SDK_KEY`          | RevenueCat dashboard → Project settings → API keys (App Store)           |

Access them from Kotlin (`commonMain`) as
`com.apptolast.familyfilmapp.BuildConfig.TMDB_ACCESS_TOKEN`, etc.

#### Firebase

Create a Firebase project, register the Android app, add your SHA-1 key
under the General tab, download `google-services.json` and drop it into
`composeApp/`. iOS uses the same Firebase project: drag
`GoogleService-Info.plist` into `iosApp/iosApp/` from Xcode and make sure it
belongs to the `iosApp` target. In CI both files are decoded from base64
secrets (see `.github/workflows/`).

#### iOS dependencies (Swift Package Manager)

This project does **not** use CocoaPods. The iOS-native packages are already
declared in `iosApp/iosApp.xcodeproj`; Xcode resolves them on the first build:

| Package | URL | Minimum version | Used for |
|---------|-----|-----------------|----------|
| Firebase iOS SDK | `https://github.com/firebase/firebase-ios-sdk` | 13.2.0 | Auth, Firestore, Functions, Storage, Analytics, Crashlytics, Messaging, App Check |
| Google Mobile Ads | `https://github.com/googleads/swift-package-manager-google-mobile-ads.git` | 13.13.0 | AdMob banner, native and app-open ads |
| User Messaging Platform | `https://github.com/googleads/swift-package-manager-google-user-messaging-platform.git` | 3.1.0 | AdMob consent form |
| RevenueCat | `https://github.com/RevenueCat/purchases-ios-spm.git` | 5.105.0 | In-app purchases |
| GoogleSignIn-iOS | `https://github.com/google/GoogleSignIn-iOS.git` | 10.1.0 | Google sign-in |

The Firebase SDKs that GitLive needs on iOS come through a local package,
`iosApp/KotlinMultiplatformLinkedPackage`, generated by the Kotlin SwiftPM
import. After changing the GitLive version or any other Kotlin dependency
with Swift packages, regenerate it with:

```bash
./gradlew :composeApp:integrateLinkagePackage
```

`iosApp/iosApp/Info.plist` holds `GADApplicationIdentifier` (the iOS AdMob
app id), `GIDClientID` (the iOS OAuth client id), `SKAdNetworkItems` and
`NSUserTrackingUsageDescription`.

#### Native iOS bridges

Features that need an iOS SDK with no Kotlin binding are written in Swift
under `iosApp/iosApp/` and handed to Kotlin at startup from `iOSApp.swift`.
Each one implements a Kotlin interface declared in `iosMain`:

| Feature | Kotlin interface (`iosMain`) | Swift implementation |
|---------|------------------------------|----------------------|
| Google sign-in | `IosGoogleSignInBridge` | `GoogleSignInBridgeImpl.swift` |
| Sign in with Apple | `IosAppleSignInBridge` | `AppleSignInBridgeImpl.swift` |
| RevenueCat purchases | `IosRevenueCatPurchaseBridge` | `RevenueCatPurchaseBridgeImpl.swift` |
| Banner and native ads | `BannerAdViewFactory`, `NativeAdViewFactory` (registered in `BannerAdBridge` / `NativeAdBridge`) | `BannerAdViewFactoryImpl.swift`, `NativeAdBridgeImpl.swift` |
| App-open ads | n/a (Swift only) | `AppOpenAdManager.swift` |
| Ads consent + ATT | n/a (Swift only) | `ConsentManager.swift` |

## Building and running

```bash
# Android: debug build + unit tests
./gradlew :composeApp:assembleDebug :composeApp:testDebugUnitTest

# Android instrumented Compose tests (requires an emulator/device)
./gradlew :composeApp:connectedDebugAndroidTest

# iOS: open the Xcode project and Build/Run; Xcode invokes
# :composeApp:embedAndSignAppleFrameworkForXcode for you
open iosApp/iosApp.xcodeproj

# Auto-format before pushing
./gradlew :composeApp:ktlintFormat
```

Toolchain: JDK 17, Gradle 9.9.3, AGP 9.5.3 and Kotlin 2.5.0. Android builds
against compileSdk 37.1 (needed by Compose 1.13 and Coil 3.7), targets SDK 37
and runs on Android 8.0+ (minSdk 26). iOS builds with Xcode 27 (App Store
uploads require the iOS 27 SDK) and runs on iOS 18.2+.

## Cloud Functions

`functions/` holds the callable Cloud Functions (TypeScript, Node 22,
`firebase-functions` 7 using its v1 API, region `europe-west2`):

```bash
cd functions
npm ci
npm run build   # tsc → lib/
npm run lint    # eslint 10, flat config in eslint.config.js
```

They are deployed by hand, not by CI:
`firebase deploy --only functions` (`firebase.json` runs the build first).

## Continuous integration

`.github/workflows/build.yml` runs on pull requests and pushes to `develop`:

| Job | Runner | What it does |
|-----|--------|--------------|
| ktlint | Ubuntu | `:composeApp:ktlintCheck` |
| Android build & unit tests | Ubuntu | `assembleDebug`, `testDebugUnitTest` and the release R8 step (`minifyReleaseWithR8`), so shrinker errors show up in the PR instead of at release time |
| iOS simulator build | `xcode-27` | Links the KMP framework and builds the app for the simulator. Runs on pull requests and manual runs, not again on the push to `develop` |

Changes that only touch docs, store metadata, release notes, `functions/`,
the `Gemfile` or the deploy workflows don't trigger it (`paths-ignore`).

## Deployment (Fastlane + GitHub Actions)

Releases are tag-driven. Merge `develop` into `main` through a
`deploy/vX.Y.Z` pull request, then push a `vX.Y.Z` tag: it triggers both
`deploy-android.yml` and `deploy-ios.yml`. The version name comes from the
tag and the build number from the stores, so nothing needs bumping by hand.

| Platform | Lane (manual) | CI workflow | Behaviour |
|----------|---------------|-------------|-----------|
| Android  | `cd composeApp && bundle exec fastlane android internal` | n/a | Builds the AAB and uploads it to Internal testing as DRAFT |
| Android  | `cd composeApp && bundle exec fastlane android release_from_tag` | `deploy-android.yml` | Tag → versionName, highest versionCode on Play + 1 → versionCode, uploads to **Internal testing as DRAFT** |
| iOS      | `cd iosApp && bundle exec fastlane ios beta` | n/a | Builds the .ipa and uploads it to TestFlight |
| iOS      | `cd iosApp && bundle exec fastlane ios release_from_tag` | `deploy-ios.yml` (`xcode-27` runner) | Tag → CFBundleShortVersionString, latest TestFlight build + 1 → CFBundleVersion, uploads to **TestFlight** (internal testers) |
| iOS      | `cd iosApp && bundle exec fastlane ios upload_store_assets` | `upload-ios-metadata.yml` (manual) | Uploads the App Store texts in `iosApp/fastlane/metadata/` |

Both uploads stay as drafts or internal builds: promoting them to production
is a manual step in Play Console and App Store Connect. The Android lanes
upload the release notes in `distribution/whatsnew/` (`whatsnew-<language>`,
up to 500 characters each); the iOS ones live in
`iosApp/fastlane/metadata/<language>/release_notes.txt`.

To re-release a platform without moving the tag, run its deploy workflow
manually with the `tag` input (the version name). `deploy-android.yml` also
accepts a `ref` input to build a branch or commit, for example `develop` with
a fix, under that tag's version.

Local Fastlane setup:

1. `bundle install` (uses the root `Gemfile`; fastlane 2.240 or newer is
   required, older versions report successful iOS uploads as failures).
2. Copy each `composeApp/fastlane/.env.example` and
   `iosApp/fastlane/.env.example` to `.env` and fill in the values
   (Play Console service account JSON, App Store Connect API key, match
   repo URL + passphrase, etc.).
3. Use the lanes above. CI relies on GitHub Actions Secrets instead of
   `.env` files; the full secret list is documented in
   `.github/workflows/deploy-android.yml` and `deploy-ios.yml`.

iOS signing is delegated to `match` (read-only on CI). Run
`bundle exec fastlane ios match_certificates` once locally to bootstrap
the signing repo.

## Development workflow

> **Jira is the source of truth.**

1. Create an `FFA-XXX` ticket in Jira.
2. Branch off `develop`: `feature/FFA-XXX-short-description`.
3. Commit using lowercase conventional commits, referencing `FFA-XXX`.
4. Open a PR targeting `develop` titled `FFA-XXX Description`.
5. Squash & rebase merge once approved.

Branch prefixes: `feature/`, `fix/`, `refactor/`, `test/`, `hotfix/`,
`release/`.

## Testing resources:
Koin Unit tests: https://insert-koin.io/docs/reference/koin-test/testing
Koin Android tests: https://insert-koin.io/docs/reference/koin-android/instrumented-testing/

## Contributors

### Android:
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-hgarciaalberto-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/hgarciaalberto)
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-Coshiloco-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/Coshiloco)
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-rndevelo-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/rndevelo)

### Backend:
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-TuColegaDev-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/TuColegaDev)
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-Isabel9422-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/Isabel9422)
[<img alt="GitHub" height="35" src="https://img.shields.io/badge/-El3auti-181717?style=flat-square&amp;logo=github&amp;logoColor=white"/>](https://github.com/El3auti)

## You can find us at:

[<img alt="Discord" height="35" src="https://img.shields.io/badge/-Discord-7289DA?style=flat-square&amp;logo=discord&amp;logoColor=white"/>](https://discord.gg/wyPDmk6Fda)
<img alt="Twitch Status" height="35" src="https://img.shields.io/twitch/status/AndroidZen"/>
