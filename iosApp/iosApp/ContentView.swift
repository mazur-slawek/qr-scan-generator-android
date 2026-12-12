import ComposeApp
import SwiftUI
import UIKit

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

private struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        #if DEBUG
        let launchConfig = DebugLaunchConfiguration.parse(ProcessInfo.processInfo.arguments)
        return MainViewControllerKt.DebugMainViewController(
            seedFixture: launchConfig.seedFixture,
            hasInitialHistoryId: launchConfig.initialHistoryId != nil,
            initialHistoryId: launchConfig.initialHistoryId ?? -1
        )
        #else
        return MainViewControllerKt.MainViewController()
        #endif
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

#if DEBUG
private struct DebugLaunchConfiguration {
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
