import XCTest

final class QrezzyHistoryFlowUITests: XCTestCase {
    private let fixtureContent = "https://qrezzy.app/ios-history-fixture"
    private let fixtureLabel = "qrezzy.app"
    private let historySubtitle = "Browse your saved and scanned QR codes."

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    func testStartupOnboardingAndFullHistoryDetailsFlowPersistenceAndRecovery() {
        // 1. Fresh install: Splash -> Onboarding -> restart before completion still routes to Onboarding.
        let firstLaunchApp = makeEnglishApp()
        firstLaunchApp.launch()
        tapGetStartedFromSplash(in: firstLaunchApp)

        XCTAssertTrue(
            firstLaunchApp.staticTexts["Scan anything"].waitForExistence(timeout: 10),
            "Expected Onboarding page 1 on fresh install"
        )
        tapNextOnboardingPage(in: firstLaunchApp)
        XCTAssertTrue(
            firstLaunchApp.staticTexts["Create your QR"].waitForExistence(timeout: 5),
            "Expected Onboarding page 2 after tapping Next"
        )
        firstLaunchApp.terminate()

        // 2. Relaunch before onboarding completion: Splash must still route to Onboarding.
        let incompleteRestartApp = makeEnglishApp()
        incompleteRestartApp.launch()
        tapGetStartedFromSplash(in: incompleteRestartApp)
        XCTAssertTrue(
            incompleteRestartApp.staticTexts["Scan anything"].waitForExistence(timeout: 10),
            "Expected Onboarding again after restarting before completion"
        )

        for expectedTitle in ["Create your QR", "Keep track", "Share easily", "You're all set!"] {
            tapNextOnboardingPage(in: incompleteRestartApp)
            XCTAssertTrue(
                incompleteRestartApp.staticTexts[expectedTitle].waitForExistence(timeout: 5),
                "Expected Onboarding page '\(expectedTitle)'"
            )
        }
        tapButton(named: "Get started", in: incompleteRestartApp)

        // 3. Home opens on default Scan tab with native iOS tab bar showing all four tabs; edge-swipe back stays on Home.
        XCTAssertTrue(
            incompleteRestartApp.staticTexts["Scan QR Code"].waitForExistence(timeout: 10),
            "Expected Scan screen as default Home tab after completing onboarding"
        )
        let nativeTabBar = incompleteRestartApp.tabBars.firstMatch
        XCTAssertTrue(nativeTabBar.waitForExistence(timeout: 5), "Expected native iOS UITabBar on Home")
        XCTAssertTrue(nativeTabBar.buttons["Scan"].exists, "Native Scan tab must be visible on iOS")
        XCTAssertTrue(nativeTabBar.buttons["Generate"].exists, "Native Generate tab must be visible on iOS")
        XCTAssertTrue(nativeTabBar.buttons["History"].exists, "Native History tab must be visible on iOS")
        XCTAssertTrue(nativeTabBar.buttons["Settings"].exists, "Native Settings tab must be visible on iOS")

        // Verify simulator Scan tab handles unavailable camera cleanly and empty History links back to Scan.
        tapButton(named: "Start Scanning", in: incompleteRestartApp)
        XCTAssertTrue(
            incompleteRestartApp.staticTexts["Camera is not available on this device. You can still scan a QR code from an image."]
                .waitForExistence(timeout: 5),
            "Expected camera unavailable feedback on iOS simulator"
        )

        tapHomeTab(named: "History", in: incompleteRestartApp)
        XCTAssertTrue(
            incompleteRestartApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected empty History state in Home after completing onboarding"
        )

        swipeBackFromLeftEdge(in: incompleteRestartApp)
        XCTAssertTrue(incompleteRestartApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertFalse(incompleteRestartApp.staticTexts["You're all set!"].exists)
        XCTAssertEqual(incompleteRestartApp.state, .runningForeground)
        incompleteRestartApp.terminate()

        // 4. Relaunch after onboarding completion: Splash routes directly to Home (skipping Onboarding).
        let returningUserApp = makeEnglishApp()
        returningUserApp.launch()
        tapGetStartedFromSplash(in: returningUserApp)
        XCTAssertTrue(returningUserApp.staticTexts["Scan QR Code"].waitForExistence(timeout: 10))
        XCTAssertFalse(returningUserApp.staticTexts["Scan anything"].exists)
        returningUserApp.terminate()

        // 5. Seed deterministic fixture once, verify source tabs, favorites, Details, customization, and navigation.
        let seededApp = makeEnglishApp(extraArguments: ["--qrezzy-seed-history-fixture"])
        seededApp.launch()
        tapGetStartedFromSplash(in: seededApp)
        tapHomeTab(named: "History", in: seededApp)

        let fixtureRow = seededApp.staticTexts[fixtureLabel]
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 10), "Expected seeded fixture row in History")

        // Source filter tabs (native iOS UISegmentedControl): Scanned -> empty, Generated -> visible, All -> visible.
        tapHistoryFilterTab(named: "Scanned", in: seededApp)
        XCTAssertTrue(
            seededApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 5),
            "Expected empty Scanned filter for generated fixture"
        )
        tapHistoryFilterTab(named: "Generated", in: seededApp)
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5), "Expected fixture under Generated tab")
        tapHistoryFilterTab(named: "All", in: seededApp)
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))

        // Toggle favorite from History list and verify FAVORITES section appears.
        tapButton(named: "Add to favorites", in: seededApp)
        XCTAssertTrue(
            seededApp.staticTexts["FAVORITES"].waitForExistence(timeout: 5),
            "Expected FAVORITES section after starring record"
        )

        // Open Details and verify QR Preview, URL type, and full URL content.
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        XCTAssertTrue(seededApp.staticTexts["URL"].exists, "Expected URL type on Details screen")
        XCTAssertTrue(seededApp.staticTexts[fixtureContent].exists, "Expected full fixture URL on Details screen")

        // Customize QR dialog: open, select Dots pattern, save.
        tapButton(named: "Customize QR", in: seededApp)
        XCTAssertTrue(seededApp.staticTexts["Pattern style"].waitForExistence(timeout: 5))
        seededApp.staticTexts["Dots"].tap()
        tapButton(named: "Save", in: seededApp)
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))

        // Visible Back control returns to History without blank screen or dismissing app.
        tapButton(named: "Back", in: seededApp)
        XCTAssertTrue(seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)
        XCTAssertEqual(seededApp.state, .runningForeground)

        // Re-open Details and return via iOS left-edge swipe gesture.
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        swipeBackFromLeftEdge(in: seededApp)
        XCTAssertTrue(seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)

        // Re-open Details and re-tap active History tab to pop back to History root.
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        tapHomeTab(named: "History", in: seededApp)
        XCTAssertTrue(seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)
        seededApp.terminate()

        // 6. Relaunch with fixture disabled: verify favorite + record persisted with zero duplicates.
        let relaunchedApp = makeEnglishApp()
        relaunchedApp.launch()
        tapGetStartedFromSplash(in: relaunchedApp)
        tapHomeTab(named: "History", in: relaunchedApp)
        XCTAssertTrue(
            relaunchedApp.staticTexts["FAVORITES"].waitForExistence(timeout: 10),
            "Expected favorite state to persist across relaunch"
        )
        let persistedRows = relaunchedApp.staticTexts.matching(identifier: fixtureLabel)
        XCTAssertEqual(persistedRows.count, 1, "Expected exactly one persisted fixture row")

        // 7. Cancel deletion preserves record; confirm deletion removes record and persists across relaunch.
        persistedRows.firstMatch.tap()
        XCTAssertTrue(relaunchedApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        XCTAssertTrue(relaunchedApp.staticTexts[fixtureContent].exists)

        let deleteActionButton = relaunchedApp.buttons["Delete QR Code"]
        scrollToElement(deleteActionButton, in: relaunchedApp)
        deleteActionButton.tap()
        tapButton(named: "Cancel", in: relaunchedApp)
        XCTAssertTrue(relaunchedApp.staticTexts["QR Preview"].exists, "Canceled delete must keep Details open")

        deleteActionButton.tap()
        tapButton(named: "Delete", in: relaunchedApp)

        XCTAssertTrue(
            relaunchedApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected empty History after confirmed deletion"
        )
        relaunchedApp.terminate()

        let afterDeleteApp = makeEnglishApp()
        afterDeleteApp.launch()
        tapGetStartedFromSplash(in: afterDeleteApp)
        tapHomeTab(named: "History", in: afterDeleteApp)
        XCTAssertTrue(
            afterDeleteApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected deletion to persist across relaunch"
        )
        afterDeleteApp.terminate()

        // 8. Missing/invalid record ID shows recoverable state and working Back action.
        let missingRecordApp = makeEnglishApp(extraArguments: ["--qrezzy-open-history-id=999999"])
        missingRecordApp.launch()
        tapGetStartedFromSplash(in: missingRecordApp)
        XCTAssertTrue(
            missingRecordApp.staticTexts["QR code not found"].waitForExistence(timeout: 10),
            "Expected recoverable missing-record state"
        )
        tapButton(named: "Back to History", in: missingRecordApp)
        XCTAssertTrue(missingRecordApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertEqual(missingRecordApp.state, .runningForeground)
        missingRecordApp.terminate()

        // 9a. Live language switch (real launch without -AppleLanguages argument shadowing NSUserDefaults):
        // Change Language -> Polish and verify native iOS tab titles update live without relaunch, then restore English.
        let liveLanguageApp = XCUIApplication()
        liveLanguageApp.launch()
        tapGetStartedFromSplash(in: liveLanguageApp)
        tapHomeTab(named: "Settings", in: liveLanguageApp)
        XCTAssertTrue(liveLanguageApp.staticTexts["Customize your QREZZY experience."].waitForExistence(timeout: 5))
        let languageRow = liveLanguageApp.staticTexts["Language"]
        XCTAssertTrue(languageRow.waitForExistence(timeout: 5))
        languageRow.tap()
        let polishOption = liveLanguageApp.staticTexts["Polish"]
        XCTAssertTrue(polishOption.waitForExistence(timeout: 5))
        polishOption.tap()
        let liveTabBar = liveLanguageApp.tabBars.firstMatch
        XCTAssertTrue(
            liveTabBar.buttons["Skanuj"].waitForExistence(timeout: 5),
            "Native Scan tab title must update live to Polish without restarting the app"
        )
        XCTAssertTrue(liveTabBar.buttons["Generuj"].exists)
        XCTAssertTrue(liveTabBar.buttons["Historia"].exists)
        XCTAssertTrue(liveTabBar.buttons["Ustawienia"].exists)
        let englishOptionInPolish = liveLanguageApp.staticTexts["Angielski"]
        let englishOption = englishOptionInPolish.waitForExistence(timeout: 5)
            ? englishOptionInPolish
            : liveLanguageApp.staticTexts["English"]
        XCTAssertTrue(englishOption.waitForExistence(timeout: 5))
        englishOption.tap()
        XCTAssertTrue(
            liveTabBar.buttons["Scan"].waitForExistence(timeout: 5),
            "Native Scan tab title must update live back to English without restarting the app"
        )
        XCTAssertTrue(liveTabBar.buttons["Settings"].exists)
        liveLanguageApp.terminate()

        // 9b. Settings tab: theme, history limit, clear history cancel/confirm, and explicit unavailable runtime handling.
        let settingsApp = makeEnglishApp(extraArguments: ["--qrezzy-seed-history-fixture"])
        settingsApp.launch()
        tapGetStartedFromSplash(in: settingsApp)
        tapHomeTab(named: "History", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts[fixtureLabel].waitForExistence(timeout: 10))

        tapHomeTab(named: "Settings", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts["Customize your QREZZY experience."].waitForExistence(timeout: 5))

        // Change Theme -> Dark and return via Back.
        let themeRow = settingsApp.staticTexts["Theme"]
        XCTAssertTrue(themeRow.waitForExistence(timeout: 5))
        themeRow.tap()
        XCTAssertTrue(settingsApp.staticTexts["Personalize how QREZZY looks"].waitForExistence(timeout: 5))
        let darkOption = settingsApp.staticTexts["Dark"]
        XCTAssertTrue(darkOption.waitForExistence(timeout: 5))
        darkOption.tap()
        tapButton(named: "Back", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts["Dark"].waitForExistence(timeout: 5))

        // Change History Limit -> 50 items and return via active tab reselection.
        let historyLimitRow = settingsApp.staticTexts["History Limit"]
        scrollToElement(historyLimitRow, in: settingsApp)
        historyLimitRow.tap()
        XCTAssertTrue(settingsApp.staticTexts["Maximum history items"].waitForExistence(timeout: 5))
        let fiftyOption = settingsApp.staticTexts["50 items"]
        XCTAssertTrue(fiftyOption.waitForExistence(timeout: 5))
        fiftyOption.tap()
        tapHomeTab(named: "Settings", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts["Customize your QREZZY experience."].waitForExistence(timeout: 5))

        // Verify explicit runtime unavailable handling for Rate QREZZY and Contact email on simulator.
        let rateAppRow = settingsApp.staticTexts["Rate app"]
        scrollToElement(rateAppRow, in: settingsApp)
        rateAppRow.tap()
        XCTAssertTrue(settingsApp.staticTexts["Enjoying the app? Leave a rating"].waitForExistence(timeout: 5))
        let rateActionRow = settingsApp.staticTexts["Leave a quick review.\nIt means a lot!"]
        XCTAssertTrue(rateActionRow.waitForExistence(timeout: 5))
        rateActionRow.tap()
        XCTAssertTrue(
            settingsApp.staticTexts["App rating is not available in this build yet."].waitForExistence(timeout: 5),
            "Expected explicit unavailable feedback for store rating on iOS"
        )
        tapButton(named: "Back", in: settingsApp)

        let contactRow = settingsApp.staticTexts["Contact"]
        scrollToElement(contactRow, in: settingsApp)
        contactRow.tap()
        let emailContactRow = settingsApp.staticTexts["Email contact"]
        XCTAssertTrue(emailContactRow.waitForExistence(timeout: 5))
        emailContactRow.tap()
        XCTAssertTrue(
            settingsApp.staticTexts["No email app available. Contact slawek.mazur.software@gmail.com."].waitForExistence(timeout: 5),
            "Expected explicit unavailable feedback when no email client is installed"
        )
        tapButton(named: "Back", in: settingsApp)

        // Clear all history: cancel preserves records; confirm removes records and persists across relaunch.
        let clearHistoryRow = settingsApp.staticTexts["Clear all history"]
        if !clearHistoryRow.isHittable {
            settingsApp.swipeDown()
        }
        XCTAssertTrue(clearHistoryRow.waitForExistence(timeout: 5))
        clearHistoryRow.tap()
        XCTAssertTrue(settingsApp.staticTexts["1"].waitForExistence(timeout: 5))
        tapButton(named: "Clear all history", in: settingsApp)
        tapButton(named: "Cancel", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts["1"].waitForExistence(timeout: 5), "Cancel must preserve history count")

        tapButton(named: "Clear all history", in: settingsApp)
        tapButton(named: "Delete", in: settingsApp)
        XCTAssertTrue(settingsApp.staticTexts["0"].waitForExistence(timeout: 5), "Confirm must clear history count")
        settingsApp.terminate()

        // Relaunch and confirm Theme=Dark, History Limit=50, and cleared History survived restart.
        let settingsRelaunchedApp = makeEnglishApp()
        settingsRelaunchedApp.launch()
        tapGetStartedFromSplash(in: settingsRelaunchedApp)
        tapHomeTab(named: "History", in: settingsRelaunchedApp)
        XCTAssertTrue(
            settingsRelaunchedApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected cleared history to persist across relaunch"
        )
        tapHomeTab(named: "Settings", in: settingsRelaunchedApp)
        XCTAssertTrue(settingsRelaunchedApp.staticTexts["Dark"].waitForExistence(timeout: 5))
        let persistedLimit = settingsRelaunchedApp.staticTexts["50"]
        scrollToElement(persistedLimit, in: settingsRelaunchedApp)
        XCTAssertTrue(persistedLimit.exists)

        // 10. Generate tab: enter non-ASCII text, customize style, save QR, open in History Details, share, and verify persistence.
        let generatedContent = "QREZZY Gen Zażółć"
        tapHomeTab(named: "Generate", in: settingsRelaunchedApp)
        XCTAssertTrue(
            settingsRelaunchedApp.staticTexts["Create QR Code"].waitForExistence(timeout: 5),
            "Expected Create QR Code screen on Generate tab"
        )
        let saveQrButton = settingsRelaunchedApp.buttons["Save QR Code"]
        XCTAssertTrue(saveQrButton.waitForExistence(timeout: 5))
        XCTAssertFalse(saveQrButton.isEnabled, "Save QR Code must be disabled for blank input")

        let textInput = settingsRelaunchedApp.textViews.firstMatch.exists
            ? settingsRelaunchedApp.textViews.firstMatch
            : settingsRelaunchedApp.textFields.firstMatch
        XCTAssertTrue(textInput.waitForExistence(timeout: 5), "Expected QR text input field")
        textInput.tap()
        textInput.typeText(generatedContent)
        // Dismiss software keyboard by tapping the top header above the preview.
        settingsRelaunchedApp.staticTexts["Create QR Code"].tap()

        // Verify the typed Generator draft survives switching to History and back to Generate.
        tapHomeTab(named: "History", in: settingsRelaunchedApp)
        XCTAssertTrue(settingsRelaunchedApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 5))
        tapHomeTab(named: "Generate", in: settingsRelaunchedApp)
        XCTAssertTrue(settingsRelaunchedApp.staticTexts["Create QR Code"].waitForExistence(timeout: 5))
        let restoredInput = settingsRelaunchedApp.textViews.firstMatch.exists
            ? settingsRelaunchedApp.textViews.firstMatch
            : settingsRelaunchedApp.textFields.firstMatch
        XCTAssertTrue(restoredInput.waitForExistence(timeout: 5))
        XCTAssertEqual(restoredInput.value as? String, generatedContent, "Generator draft must persist across tab switches")

        // Wait for debounced QR preview to enable Customize QR and Save QR Code.
        tapButton(named: "Customize QR", in: settingsRelaunchedApp)
        let patternStyleLabel = settingsRelaunchedApp.staticTexts["Pattern style"]
        XCTAssertTrue(patternStyleLabel.waitForExistence(timeout: 5))
        settingsRelaunchedApp.staticTexts["Rounded"].tap()
        let qrColorLabel = settingsRelaunchedApp.staticTexts["QR color"]
        if qrColorLabel.exists {
            patternStyleLabel.press(forDuration: 0.05, thenDragTo: qrColorLabel)
        }
        let lowErrorCorrection = settingsRelaunchedApp.staticTexts["Low (7%)"]
        XCTAssertTrue(lowErrorCorrection.waitForExistence(timeout: 5))
        lowErrorCorrection.tap()
        tapButton(named: "Apply", in: settingsRelaunchedApp)

        let createQrHeader = settingsRelaunchedApp.staticTexts["Create QR Code"]
        if createQrHeader.waitForExistence(timeout: 5) {
            createQrHeader.tap()
        }
        scrollToElement(saveQrButton, in: settingsRelaunchedApp)
        tapButton(named: "Save QR Code", in: settingsRelaunchedApp)
        XCTAssertTrue(
            settingsRelaunchedApp.staticTexts["QR code saved"].waitForExistence(timeout: 5),
            "Expected QR code saved feedback after saving generated QR"
        )

        // Verify newly generated QR appears in History, opens Details with exact content, and launches Share sheet.
        tapHomeTab(named: "History", in: settingsRelaunchedApp)
        let generatedRow = settingsRelaunchedApp.staticTexts[generatedContent]
        XCTAssertTrue(generatedRow.waitForExistence(timeout: 10), "Expected generated QR row in History")
        generatedRow.tap()
        XCTAssertTrue(settingsRelaunchedApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        XCTAssertTrue(settingsRelaunchedApp.staticTexts[generatedContent].exists)

        let shareButton = settingsRelaunchedApp.buttons["Share QR Code"]
        scrollToElement(shareButton, in: settingsRelaunchedApp)
        shareButton.tap()
        let closeShareButton = settingsRelaunchedApp.buttons["Close"]
        if closeShareButton.waitForExistence(timeout: 5) {
            closeShareButton.tap()
        }
        settingsRelaunchedApp.terminate()

        let generatedRelaunchApp = makeEnglishApp()
        generatedRelaunchApp.launch()
        tapGetStartedFromSplash(in: generatedRelaunchApp)
        tapHomeTab(named: "History", in: generatedRelaunchApp)
        XCTAssertTrue(
            generatedRelaunchApp.staticTexts[generatedContent].waitForExistence(timeout: 10),
            "Expected generated QR record to persist across relaunch"
        )
    }

    private func makeEnglishApp(extraArguments: [String] = []) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US"] + extraArguments
        return app
    }

    private func tapGetStartedFromSplash(in app: XCUIApplication) {
        tapButton(named: "Get started", in: app)
    }

    private func tapNextOnboardingPage(in app: XCUIApplication) {
        tapButton(named: "Next", in: app)
    }

    private func tapHomeTab(named label: String, in app: XCUIApplication) {
        let nativeTabBar = app.tabBars.firstMatch
        let tab = nativeTabBar.waitForExistence(timeout: 5)
            ? nativeTabBar.buttons[label]
            : app.descendants(matching: .any)
                .matching(NSPredicate(format: "label == %@", label))
                .firstMatch
        XCTAssertTrue(tab.waitForExistence(timeout: 5), "Expected Home tab '\(label)' to exist")
        tab.tap()
    }

    private func tapHistoryFilterTab(named label: String, in app: XCUIApplication) {
        let segmentedControl = app.segmentedControls.firstMatch
        let tab = segmentedControl.waitForExistence(timeout: 5)
            ? segmentedControl.buttons[label]
            : app.staticTexts[label]
        XCTAssertTrue(tab.waitForExistence(timeout: 5), "Expected History filter tab '\(label)' to exist")
        tab.tap()
    }

    private func tapButton(named label: String, in app: XCUIApplication) {
        let button = app.buttons[label]
        XCTAssertTrue(button.waitForExistence(timeout: 10), "Expected button '\(label)' to exist")
        let enabledAndHittable = NSPredicate(format: "enabled == true && hittable == true")
        let expectation = XCTNSPredicateExpectation(predicate: enabledAndHittable, object: button)
        let result = XCTWaiter().wait(for: [expectation], timeout: 10)
        XCTAssertEqual(result, .completed, "Expected button '\(label)' to become enabled and hittable")
        button.tap()
    }

    private func scrollToElement(_ element: XCUIElement, in app: XCUIApplication) {
        let safeBottomY = app.frame.height - 130
        for _ in 0..<5 where !element.isHittable || element.frame.maxY > safeBottomY {
            app.swipeUp()
        }
        XCTAssertTrue(element.waitForExistence(timeout: 5))
    }

    private func swipeBackFromLeftEdge(in app: XCUIApplication) {
        let leftEdge = app.coordinate(withNormalizedOffset: CGVector(dx: 0.01, dy: 0.5))
        let rightTarget = app.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5))
        leftEdge.press(forDuration: 0.05, thenDragTo: rightTarget)
    }
}
