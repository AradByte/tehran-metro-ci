# Tehran Metro for iOS

The iOS app is a thin SwiftUI shell around the shared Compose Multiplatform UI in
`:shared`. No screen is reimplemented in Swift.

```
iosApp/
├── Configuration/Config.xcconfig   # team, bundle id, version
├── iosApp/
│   ├── iOSApp.swift                # starts Koin, hosts ContentView
│   ├── ContentView.swift           # wraps MainViewController()
│   ├── Info.plist                  # location permission, launch screen, orientations
│   ├── PrivacyInfo.xcprivacy       # required-reason APIs
│   ├── Assets.xcassets             # 1024 px icon, accent and launch colors
│   ├── en.lproj/InfoPlist.strings
│   └── fa.lproj/InfoPlist.strings
└── iosApp.xcodeproj
```

## How the platform pieces map

| Android | iOS |
| --- | --- |
| `MainActivity` + `TehroApp()` | `ComposeUIViewController { TehroApp() }` in `MainViewController.kt`, pinned to `LayoutDirection.Ltr` to match `android:supportsRtl="false"` |
| `AndroidApp` starts Koin | `iOSApp.init` calls `doInitKoinIos()` before Compose is created |
| DataStore settings | `NSUserDefaultsSettings` exposed as `FlowSettings` |
| `AndroidSqliteDriver` | `NativeSqliteDriver` (`tehro.db`, foreign keys on) |
| OSMDroid map | `WKWebView` + bundled Leaflet/OSM page (`shared/src/commonMain/composeResources/files/map`) |
| Google Play location | `CLLocationManager` (`IOSLocationClient`) |
| Android permission dialogs | `CLLocationManager` + `UIAlertController` + app Settings deep link |
| `Intent.ACTION_SEND` | `UIActivityViewController` (iPad popover anchored) |
| Ktor Android engine | Ktor Darwin engine |
| Coil | Coil Ktor 3 fetcher on top of the Darwin engine |

The map page is bundled and loads `leaflet.js`, `leaflet.css`, and OSM raster tiles
from the network. The OSM user agent includes the app version and bundle id, and the
attribution is drawn by Compose in the bottom-start corner.

## Requirements

- macOS with **Xcode 26.4.1**. Kotlin 2.4.20 is tested against Xcode 26.4; newer
  Xcodes (26.5/26.6) are not supported by Kotlin/Native yet and can fail at link time.
- JDK 17 (`JAVA_HOME` set).
- Android SDK with platform 37. The iOS Gradle build configures the whole project,
  so the Android SDK is required even though no Android app is built.
- The Gradle wrapper (`gradle-9.7.1`) and all dependencies can be downloaded from the
  network on first build.

## Configuration

Edit `iosApp/Configuration/Config.xcconfig`:

```xcconfig
TEAM_ID=            # Apple Developer team id for device builds
BUNDLE_ID=com.ma.tehro
APP_NAME=Tehran Metro
MARKETING_VERSION=1.6.0
CURRENT_PROJECT_VERSION=14
```

`MARKETING_VERSION` / `CURRENT_PROJECT_VERSION` feed `CFBundleShortVersionString` /
`CFBundleVersion` in `Info.plist` and match the Android version catalog
(`appVersionName` / `appVersionCode`). Keep them in sync when releasing.

The feedback bot is compiled into `BuildKonfig`; set `BALE_BOT_TOKEN` and
`BALE_CHAT_ID` in the environment of the Gradle/Xcode build to enable it:

```bash
export BALE_BOT_TOKEN=...
export BALE_CHAT_ID=...
```

Without the variables the feedback screen reports that the bot is not configured,
exactly like an Android build without the secrets.

## Build and run

### Xcode

1. Open `iosApp/iosApp.xcodeproj`.
2. Select the `iosApp` scheme and an iPhone simulator (or a device with `TEAM_ID` set).
3. Build and run (`Cmd+R`).

The `Compile Kotlin Framework` build phase runs:

```bash
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```

Do not disable this phase. `ENABLE_USER_SCRIPT_SANDBOXING` is already `NO`, which
the Gradle invocation needs.

### Command line

```bash
# Unit tests from commonTest on the iOS simulator
./gradlew :shared:iosSimulatorArm64Test

# Simulator app without code signing
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Debug \
  -destination 'generic/platform=iOS Simulator' \
  ARCHS=arm64 \
  CODE_SIGNING_ALLOWED=NO \
  build

# Compile all iOS framework slices
./gradlew \
  :shared:linkDebugFrameworkIosArm64 \
  :shared:linkDebugFrameworkIosSimulatorArm64 \
  :shared:linkDebugFrameworkIosX64
```

### Device build

1. Put your Apple team id in `TEAM_ID` in `Config.xcconfig`.
2. In Xcode, select your team for the `iosApp` target if Xcode asks.
3. Run on a device. The bundle id is fixed at `com.ma.tehro`, so the App ID must
   exist in your developer account.

## CI

`.github/workflows/ios-build.yaml` runs on `macos-26` for pushes to `main`, pull
requests, and manual dispatches. It:

1. Selects Xcode 26.4.1 and caches the Kotlin/Native toolchain.
2. Runs `:shared:iosSimulatorArm64Test`.
3. Builds the app for the simulator in Debug with code signing off.
4. Boots an iPhone simulator, installs the Debug app, launches it, fails if the
   process is gone after 25 s, then relaunches it to exercise opening an existing
   database. Screenshots go to the `ios-smoke-screenshots` artifact.
5. Builds the app for the simulator in Release.
6. Uploads the Release simulator `.app` as an artifact (14 days).

The smoke test proves Koin starts, the SQLDelight schema builds, Compose renders,
and the bundled `compose-resources` resolve — the parts a link-only build cannot
check. It cannot reach the map, share sheet, or settings screens; those still need
the manual pass below.

No TestFlight/App Store upload is configured yet. For a release build, switch
Release code signing to a distribution profile and archive in Xcode (`Product >
Archive`). The static `shared.framework` and Compose resources are copied into
the app bundle by `embedAndSignAppleFrameworkForXcode`.

## App Store checklist

- [ ] Replace `Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` with a natively
      exported 1024×1024 icon. The current file is an upscale of the 512 px Android
      marketing icon. It has no alpha channel, as required.
- [ ] Set `TEAM_ID` and a distribution profile.
- [ ] Confirm `CFBundleShortVersionString` / `CFBundleVersion` match the release.
- [ ] `PrivacyInfo.xcprivacy` declares UserDefaults, file timestamp, disk space, and
      boot time APIs, plus the optional feedback message as unlinked "Other User
      Content". Re-check it if new native dependencies are added.
- [ ] `NSLocationWhenInUseUsageDescription` is present in both English and Persian
      (`InfoPlist.strings`). The app never asks for background location.
- [ ] `ITSAppUsesNonExemptEncryption` is `false`; the app only uses system HTTPS.
- [ ] The OSM attribution is visible on the map.
- [ ] Verify on a real device that the map tiles load and the status bar is light.

## Manual verification

CI proves startup, relaunch, Compose rendering, and resource loading (see above).
The rest still needs a macOS/simulator (or device) pass:

- Navigation across the drawer, line details, station list, routing, podcast, and
  more screens does not crash, and back always returns to the previous screen.
- Search history and favourites survive a relaunch; CI only proves the database opens.
- Settings changes (theme, language, line visibility) persist across relaunches.
- "Find my location" asks for When-In-Use permission, then centers the map at zoom
  15 with the red center pin.
- Denying location shows the Farsi settings alert; the Settings button opens the app
  settings page.
- Station pins use the first-line color, split for two lines, gradient for 3+ lines.
  Popups show the Farsi station name and line numbers in Farsi digits.
- Map panning updates the selected point for "nearby stations".
- Share opens `UIActivityViewController` and the shared text contains the store links.
- Podcast images load over HTTPS; RSS parsing and episode lists work.
- RTL screens, Vazirmatn fonts, dark theme, and safe areas look correct in portrait
  and landscape (iPhone and iPad).
- Background/foreground does not restart Koin or duplicate the Compose controller.
- A Release archive contains `compose-resources/` with `map/`, the JSON files, fonts,
  and drawables, and reads them after installation.

## Troubleshooting

**`shared.framework` not found / module not found**
Run `./gradlew :shared:embedAndSignAppleFrameworkForXcode` once from the repo root
(or let the Xcode build phase do it). Check that Xcode is 26.4.1 with
`xcode-select -p` and that `FRAMEWORK_SEARCH_PATHS` points at
`shared/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`.

**Kotlin/Native link failure after an Xcode update**
Switch back to Xcode 26.4.1:

```bash
sudo xcode-select -s /Applications/Xcode_26.4.1.app
```

**Map is blank**
Check network access to `tile.openstreetmap.org` and the WebKit console in Safari
(`Develop > Simulator > ...`). The Leaflet files themselves are bundled, so a blank
page usually means a missing `compose-resources` folder in the app bundle.

**App crashes at launch with "KoinApplication has already been started"**
`doInitKoinIos()` is idempotent, but do not call the shared `initKoin()` from Swift as
well. The Swift entry point must call `IosKoinKt.doInitKoinIos()` only.

**Location never arrives in the simulator**
Set a location in Xcode (`Features > Location > Custom Location`, e.g.
`35.6892, 51.3890`). The client times out after 10 seconds and falls back to the last
known location when one exists.

## Updating the bundled map

The map lives in `shared/src/commonMain/composeResources/files/map/`:

- `map.html` – the Leaflet page, bridge, pins, and popups.
- `leaflet.js` / `leaflet.css` – Leaflet 1.9.4, vendored so the page works without a
  CDN (tiles still need network).

If you upgrade Leaflet, replace both files and update the version in this README.
The JS bridge contract is `window.tehroMap.setStations(json)`,
`setCenterPin(visible)`, `moveTo(lat, lon, zoom)`, plus `ready` / `center` messages
through `window.webkit.messageHandlers.map`.
