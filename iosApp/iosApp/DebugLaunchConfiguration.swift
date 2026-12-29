import Foundation

#if DEBUG
/// Parses opt-in debug launch arguments used by simulator verification and XCUITests
/// (never compiled into Release builds).
struct DebugLaunchConfiguration {
    let seedFixture: Bool
    let initialHistoryId: Int64?

    static func parse(_ arguments: [String]) -> DebugLaunchConfiguration {
        let seedFixture = arguments.contains("--qrezzy-seed-history-fixture")
        let prefix = "--qrezzy-open-history-id="
        let initialHistoryId = arguments
            .first(where: { $0.hasPrefix(prefix) })
            .flatMap { Int64($0.dropFirst(prefix.count)) }
        return DebugLaunchConfiguration(
            seedFixture: seedFixture,
            initialHistoryId: initialHistoryId
        )
    }
}
#endif
