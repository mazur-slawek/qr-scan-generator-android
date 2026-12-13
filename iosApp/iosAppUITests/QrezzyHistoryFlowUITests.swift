import XCTest

final class QrezzyHistoryFlowUITests: XCTestCase {
    private let fixtureContent = "https://qrezzy.app/ios-history-fixture"
    private let historySubtitle = "Browse your saved and scanned QR codes."

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    func testStartupOnboardingAndHistoryDetailsBackGesturePersistenceAndMissingRecordRecovery() {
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

        // Complete all 5 onboarding pages.
        let expectedTitles = [
            "Create your QR",
            "Keep track",
            "Share easily",
            "You're all set!"
        ]
        for expectedTitle in expectedTitles {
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
        XCTAssertTrue(
            incompleteRestartApp.staticTexts[historySubtitle].exists,
            "Expected History root screen inside Home"
        )
        XCTAssertFalse(incompleteRestartApp.staticTexts["Scan"].exists, "Unmigrated Scan tab must stay hidden on iOS")
        XCTAssertFalse(incompleteRestartApp.staticTexts["Generate"].exists, "Unmigrated Generate tab must stay hidden on iOS")
        XCTAssertFalse(incompleteRestartApp.staticTexts["Settings"].exists, "Unmigrated Settings tab must stay hidden on iOS")

        swipeBackFromLeftEdge(in: incompleteRestartApp)
        XCTAssertTrue(
            incompleteRestartApp.staticTexts[historySubtitle].waitForExistence(timeout: 5),
            "Expected Home History to stay active after edge-swipe back"
        )
        XCTAssertFalse(
            incompleteRestartApp.staticTexts["You're all set!"].exists,
            "Onboarding must not remain on the back stack after completion"
        )
        XCTAssertEqual(incompleteRestartApp.state, .runningForeground)
        incompleteRestartApp.terminate()

        // 4. Relaunch after onboarding completion: Splash routes directly to Home (skipping Onboarding).
        let returningUserApp = makeEnglishApp()
        returningUserApp.launch()
        tapGetStartedFromSplash(in: returningUserApp)
        XCTAssertTrue(
            returningUserApp.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected returning user to route directly to Home History"
        )
        XCTAssertFalse(returningUserApp.staticTexts["Scan anything"].exists)
        returningUserApp.terminate()

        // 5. Seed deterministic fixture once, enter Home via Splash, tap row, verify Details.
        let seededApp = makeEnglishApp(extraArguments: ["--qrezzy-seed-history-fixture"])
        seededApp.launch()
        tapGetStartedFromSplash(in: seededApp)

        let fixtureRow = seededApp.staticTexts[fixtureContent]
        XCTAssertTrue(
            fixtureRow.waitForExistence(timeout: 10),
            "Expected seeded fixture row in History"
        )
        fixtureRow.tap()

        XCTAssertTrue(
            seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5),
            "Expected Details screen title after tapping History row"
        )
        XCTAssertTrue(seededApp.staticTexts["URL"].exists, "Expected URL type on Details screen")
        XCTAssertTrue(seededApp.staticTexts["#1"].exists, "Expected record ID #1 returned by save")
        XCTAssertTrue(seededApp.staticTexts[fixtureContent].exists, "Expected fixture content on Details screen")

        // 6a. Visible Back control returns to History without blank screen or dismissing app.
        tapButton(named: "Back", in: seededApp)
        XCTAssertTrue(
            seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5),
            "Expected History screen after tapping visible Back button"
        )
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)
        XCTAssertEqual(seededApp.state, .runningForeground)

        // 6b. Re-open Details and return via iOS left-edge swipe gesture.
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))

        swipeBackFromLeftEdge(in: seededApp)

        XCTAssertTrue(
            seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5),
            "Expected History screen after iOS left-edge swipe back gesture"
        )
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)
        XCTAssertEqual(seededApp.state, .runningForeground)

        // 6c. Re-open Details and re-tap the active History tab to pop back to History root.
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))
        tapHomeTab(named: "History", in: seededApp)
        XCTAssertTrue(
            seededApp.staticTexts[historySubtitle].waitForExistence(timeout: 5),
            "Expected re-tapping active History tab to return to History root"
        )
        XCTAssertFalse(seededApp.staticTexts["QR Preview"].exists)
        XCTAssertEqual(seededApp.state, .runningForeground)
        seededApp.terminate()

        // 7. Force-stop and relaunch twice with fixture trigger disabled; verify persistence and zero duplicates.
        let relaunchedApp = makeEnglishApp()
        relaunchedApp.launch()
        tapGetStartedFromSplash(in: relaunchedApp)
        let persistedRows = relaunchedApp.staticTexts.matching(identifier: fixtureContent)
        XCTAssertTrue(persistedRows.firstMatch.waitForExistence(timeout: 10))
        XCTAssertEqual(persistedRows.count, 1, "Expected exactly one persisted fixture row on first normal relaunch")
        persistedRows.firstMatch.tap()
        XCTAssertTrue(relaunchedApp.staticTexts["#1"].waitForExistence(timeout: 5), "Expected original record ID #1 after relaunch")
        XCTAssertTrue(relaunchedApp.staticTexts[fixtureContent].exists)
        relaunchedApp.terminate()

        let secondNormalApp = makeEnglishApp()
        secondNormalApp.launch()
        tapGetStartedFromSplash(in: secondNormalApp)
        let secondRunRows = secondNormalApp.staticTexts.matching(identifier: fixtureContent)
        XCTAssertTrue(secondRunRows.firstMatch.waitForExistence(timeout: 10))
        XCTAssertEqual(secondRunRows.count, 1, "Expected no duplicate fixture after second normal launch")
        secondNormalApp.terminate()

        // 8. Missing/invalid record ID shows recoverable state and working Back action.
        let missingRecordApp = makeEnglishApp(extraArguments: ["--qrezzy-open-history-id=999999"])
        missingRecordApp.launch()
        tapGetStartedFromSplash(in: missingRecordApp)
        XCTAssertTrue(
            missingRecordApp.staticTexts["QR code not found"].waitForExistence(timeout: 10),
            "Expected recoverable missing-record state"
        )
        tapButton(named: "Back to History", in: missingRecordApp)
        XCTAssertTrue(
            missingRecordApp.staticTexts[historySubtitle].waitForExistence(timeout: 5),
            "Expected return to History from missing-record state"
        )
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

    private func swipeBackFromLeftEdge(in app: XCUIApplication) {
        let leftEdge = app.coordinate(withNormalizedOffset: CGVector(dx: 0.01, dy: 0.5))
        let rightTarget = app.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5))
        leftEdge.press(forDuration: 0.05, thenDragTo: rightTarget)
    }
}
