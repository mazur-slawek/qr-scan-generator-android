# QREZZY iOS Host (`iosApp`)

Thin SwiftUI host for the shared Compose Multiplatform `:composeApp` module.

## Entry Point and Build Integration

- **Xcode project**: `iosApp/iosApp.xcodeproj`
- **Shared scheme**: `QREZZY`
- **Bundle identifier**: `software.mazur.qrezzy`
- **Swift host**: `iosApp/iosApp/QrezzyApp.swift` → `ContentView.swift` → `MainViewControllerKt.MainViewController()` (Release) / `MainViewControllerKt.DebugMainViewController(...)` (`#if DEBUG`)
- **Framework integration**: Direct Xcode integration via the `Compile ComposeApp Framework` Run Script phase, which invokes `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` from the repository root using the SDK and architecture passed by Xcode.

## Unsigned Simulator Build

```bash
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme QREZZY \
  -configuration Debug \
  -destination 'generic/platform=iOS Simulator' \
  -derivedDataPath build/ios-derived-data \
  CODE_SIGNING_ALLOWED=NO \
  build
```

## Simulator Verification Steps

Pick an available Apple Silicon iOS simulator (`xcrun simctl list devices available`), boot it, and install the built `QREZZY.app`:

```bash
SIM_UDID="<simulator-udid>"
xcrun simctl boot "$SIM_UDID"
xcrun simctl install "$SIM_UDID" build/ios-derived-data/Build/Products/Debug-iphonesimulator/QREZZY.app
```

Debug-only opt-in launch arguments (`#if DEBUG`, compiled out of `Release` and inactive on normal launches):

- `--qrezzy-seed-history-fixture`: inserts one synthetic URL QR record once through `SaveQrUseCase` / `IosAppGraph.qrRepository` without clearing existing history and logs `QREZZY_DEBUG_FIXTURE_ID=<id>`.
- `--qrezzy-open-history-id=<id>`: navigates from History to Details for `<id>` so missing/invalid record recovery can be verified directly on the back stack.

### Reproducible 5-Scenario Checklist

1. **Empty History on fresh install**:
   ```bash
   xcrun simctl launch "$SIM_UDID" software.mazur.qrezzy
   ```
   Confirm the empty History notice (`No QR codes saved yet`) is shown.
2. **Fixture insert and History → Details**:
   ```bash
   xcrun simctl terminate "$SIM_UDID" software.mazur.qrezzy
   xcrun simctl launch --console-pty "$SIM_UDID" software.mazur.qrezzy --qrezzy-seed-history-fixture
   ```
   Note the logged `QREZZY_DEBUG_FIXTURE_ID=<id>`, tap the `https://qrezzy.app/ios-history-fixture` row, and verify Details displays matching content, type (`URL`), and `#<id>`.
3. **Back button and iOS edge-swipe gesture**:
   Tap the visible top-bar Back button to return to History. Re-open the row, then swipe right from the left screen edge to return to History without dismissing the app or leaving a blank screen.
4. **Persistence across process restart with fixture disabled**:
   ```bash
   xcrun simctl terminate "$SIM_UDID" software.mazur.qrezzy
   xcrun simctl launch "$SIM_UDID" software.mazur.qrezzy
   ```
   Verify the original fixture row is still present and opens with the same `#<id>`. Repeat terminate + normal launch and verify no duplicate row is created.
5. **Recoverable missing/invalid record state**:
   ```bash
   xcrun simctl terminate "$SIM_UDID" software.mazur.qrezzy
   xcrun simctl launch "$SIM_UDID" software.mazur.qrezzy --qrezzy-open-history-id=999999
   ```
   Verify the `QR code not found` state is displayed and both the top-bar Back button / `Back to History` button and left-edge swipe return cleanly to History.

## Focused XCUITest Suite (`QREZZYUITests`)

All five scenarios above (including row tap, visible Back button, iOS left-edge swipe back gesture, process terminate/relaunch persistence without duplicates, and missing-record recovery) can also be run end-to-end via Apple's built-in `XCTest`:

```bash
xcrun simctl uninstall "$SIM_UDID" software.mazur.qrezzy 2>/dev/null || true
xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme QREZZY \
  -configuration Debug \
  -destination "id=$SIM_UDID" \
  -derivedDataPath build/ios-derived-data \
  CODE_SIGNING_ALLOWED=NO \
  test
```
