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

        // 3. Home opens with shared TabBar showing enabled History tab only; edge-swipe back stays on Home.
        XCTAssertTrue(
            incompleteRestartApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected empty History state in Home after completing onboarding"
        )
        XCTAssertFalse(incompleteRestartApp.staticTexts["Scan"].exists, "Unmigrated Scan tab must stay hidden on iOS")
        XCTAssertFalse(incompleteRestartApp.staticTexts["Generate"].exists, "Unmigrated Generate tab must stay hidden on iOS")
        XCTAssertFalse(incompleteRestartApp.staticTexts["Settings"].exists, "Unmigrated Settings tab must stay hidden on iOS")

        swipeBackFromLeftEdge(in: incompleteRestartApp)
        XCTAssertTrue(incompleteRestartApp.staticTexts[historySubtitle].waitForExistence(timeout: 5))
        XCTAssertFalse(incompleteRestartApp.staticTexts["You're all set!"].exists)
        XCTAssertEqual(incompleteRestartApp.state, .runningForeground)
        incompleteRestartApp.terminate()

        // 4. Relaunch after onboarding completion: Splash routes directly to Home (skipping Onboarding).
        let returningUserApp = makeEnglishApp()
        returningUserApp.launch()
        tapGetStartedFromSplash(in: returningUserApp)
        XCTAssertTrue(returningUserApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10))
        XCTAssertFalse(returningUserApp.staticTexts["Scan anything"].exists)
        returningUserApp.terminate()

        // 5. Seed deterministic fixture once, verify source tabs, favorites, Details, customization, and navigation.
        let seededApp = makeEnglishApp(extraArguments: ["--qrezzy-seed-history-fixture"])
        seededApp.launch()
        tapGetStartedFromSplash(in: seededApp)

        let fixtureRow = seededApp.staticTexts[fixtureLabel]
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 10), "Expected seeded fixture row in History")

        // Source filter tabs: Scanned -> empty, Generated -> visible, All -> visible.
        seededApp.staticTexts["Scanned"].tap()
        XCTAssertTrue(
            seededApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 5),
            "Expected empty Scanned filter for generated fixture"
        )
        seededApp.staticTexts["Generated"].tap()
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5), "Expected fixture under Generated tab")
        seededApp.staticTexts["All"].tap()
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
        let tab = app.descendants(matching: .any)
            .matching(NSPredicate(format: "label == %@", label))
            .firstMatch
        XCTAssertTrue(tab.waitForExistence(timeout: 5), "Expected Home tab '\(label)' to exist")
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
        for _ in 0..<5 where !element.isHittable {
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
