import ComposeApp
import SwiftUI
import UIKit

/// Root SwiftUI entry point hosting the shared Compose UI inside a native iOS tab bar container.
struct ContentView: View {
    @StateObject private var appearanceState = QrezzyAppearanceState()

    var body: some View {
        QrezzyNativeRootView(appearanceState: appearanceState)
            .ignoresSafeArea()
            .preferredColorScheme(appearanceState.colorScheme)
    }
}

/// Bridges QREZZY's persisted theme (Light / Dark / System) from Compose to SwiftUI so the host
/// window and system Liquid Glass surfaces match the active app theme.
private final class QrezzyAppearanceState: ObservableObject {
    @Published var colorScheme: ColorScheme?
}

/// Wraps `QrezzyTabBarController` and wires it to the shared `ComposeUIViewController` through
/// `IosTabBarHostBridge`.
private struct QrezzyNativeRootView: UIViewControllerRepresentable {
    let appearanceState: QrezzyAppearanceState

    func makeUIViewController(context: Context) -> UIViewController {
        let tabBarBridge = IosTabBarHostBridge()
        #if DEBUG
        let launchConfig = DebugLaunchConfiguration.parse(ProcessInfo.processInfo.arguments)
        let composeViewController = MainViewControllerKt.DebugMainViewControllerWithNativeTabBar(
            seedFixture: launchConfig.seedFixture,
            hasInitialHistoryId: launchConfig.initialHistoryId != nil,
            initialHistoryId: launchConfig.initialHistoryId ?? -1,
            tabBarBridge: tabBarBridge
        )
        let initialTabIndex = launchConfig.initialHistoryId != nil ? 2 : 0
        #else
        let composeViewController = MainViewControllerKt.MainViewControllerWithNativeTabBar(
            tabBarBridge: tabBarBridge
        )
        let initialTabIndex = 0
        #endif
        return QrezzyTabBarController(
            composeViewController: composeViewController,
            tabBarBridge: tabBarBridge,
            initialTabIndex: initialTabIndex,
            onAppearanceModeChanged: { mode in
                let nextScheme: ColorScheme?
                switch mode {
                case .light:
                    nextScheme = .light
                case .dark:
                    nextScheme = .dark
                default:
                    nextScheme = nil
                }
                if appearanceState.colorScheme != nextScheme {
                    appearanceState.colorScheme = nextScheme
                }
            }
        )
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {
        (uiViewController as? QrezzyTabBarController)?.syncAppearanceStyle()
    }
}
