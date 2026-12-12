import XCTest

final class QrezzyHistoryFlowUITests: XCTestCase {
    private let fixtureContent = "https://qrezzy.app/ios-history-fixture"

    override func setUpWithError() throws {
        continueAfterFailure = false
    }

    func testHistoryDetailsBackGesturePersistenceAndMissingRecordRecovery() {
        let app = makeEnglishApp()

        // 1. Fresh launch with no fixture shows empty History state.
        app.launch()
        XCTAssertTrue(
            app.staticTexts["No QR codes saved yet"].waitForExistence(timeout: 10),
            "Expected empty History state on fresh launch"
        )
        app.terminate()

        // 2. Seed deterministic fixture once, tap its row, and verify Details matches content, type, and ID.
        let seededApp = makeEnglishApp(extraArguments: ["--qrezzy-seed-history-fixture"])
        seededApp.launch()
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

        // 3a. Visible Back control returns to History without blank screen or dismissing app.
        let backButton = seededApp.buttons["Back"]
        XCTAssertTrue(backButton.waitForExistence(timeout: 5), "Expected visible Back button")
        backButton.tap()
        XCTAssertTrue(
            seededApp.staticTexts["History"].waitForExistence(timeout: 5),
            "Expected History screen after tapping visible Back button"
        )
        XCTAssertEqual(seededApp.state, .runningForeground)

        // 3b. Re-open Details and return via iOS left-edge swipe gesture.
        XCTAssertTrue(fixtureRow.waitForExistence(timeout: 5))
        fixtureRow.tap()
        XCTAssertTrue(seededApp.staticTexts["QR Preview"].waitForExistence(timeout: 5))

        let leftEdge = seededApp.coordinate(withNormalizedOffset: CGVector(dx: 0.01, dy: 0.5))
        let rightTarget = seededApp.coordinate(withNormalizedOffset: CGVector(dx: 0.85, dy: 0.5))
        leftEdge.press(forDuration: 0.05, thenDragTo: rightTarget)

        XCTAssertTrue(
            seededApp.staticTexts["History"].waitForExistence(timeout: 5),
            "Expected History screen after iOS left-edge swipe back gesture"
        )
        XCTAssertEqual(seededApp.state, .runningForeground)
        seededApp.terminate()

        // 4. Force-stop and relaunch twice with fixture trigger disabled; verify persistence and zero duplicates.
        let relaunchedApp = makeEnglishApp()
        relaunchedApp.launch()
        let persistedRows = relaunchedApp.staticTexts.matching(identifier: fixtureContent)
        XCTAssertTrue(persistedRows.firstMatch.waitForExistence(timeout: 10))
        XCTAssertEqual(persistedRows.count, 1, "Expected exactly one persisted fixture row on first normal relaunch")
        persistedRows.firstMatch.tap()
        XCTAssertTrue(relaunchedApp.staticTexts["#1"].waitForExistence(timeout: 5), "Expected original record ID #1 after relaunch")
        XCTAssertTrue(relaunchedApp.staticTexts[fixtureContent].exists)
        relaunchedApp.terminate()

        let secondNormalApp = makeEnglishApp()
        secondNormalApp.launch()
        let secondRunRows = secondNormalApp.staticTexts.matching(identifier: fixtureContent)
        XCTAssertTrue(secondRunRows.firstMatch.waitForExistence(timeout: 10))
        XCTAssertEqual(secondRunRows.count, 1, "Expected no duplicate fixture after second normal launch")
        secondNormalApp.terminate()

        // 5. Missing/invalid record ID shows recoverable state and working Back action.
        let missingRecordApp = makeEnglishApp(extraArguments: ["--qrezzy-open-history-id=999999"])
        missingRecordApp.launch()
        XCTAssertTrue(
            missingRecordApp.staticTexts["QR code not found"].waitForExistence(timeout: 10),
            "Expected recoverable missing-record state"
        )
        let backToHistoryButton = missingRecordApp.buttons["Back to History"]
        XCTAssertTrue(backToHistoryButton.waitForExistence(timeout: 5))
        backToHistoryButton.tap()
        XCTAssertTrue(
            missingRecordApp.staticTexts["History"].waitForExistence(timeout: 5),
            "Expected return to History from missing-record state"
        )
        XCTAssertEqual(missingRecordApp.state, .runningForeground)
    }

    private func makeEnglishApp(extraArguments: [String] = []) -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(en)", "-AppleLocale", "en_US"] + extraArguments
        return app
    }
}
