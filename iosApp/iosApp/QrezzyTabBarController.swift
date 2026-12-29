import ComposeApp
import UIKit

/// Native iOS `UITabBarController` that provides the system Liquid Glass tab bar on iOS 26+
/// (and the standard translucent `UITabBar` on iOS 16–18) while hosting a single shared
/// `ComposeUIViewController` across all Home tabs.
///
/// Tab titles, template icons, per-tab active tint colors, theme mode, and tab bar visibility
/// (hidden during Splash and Onboarding) are all driven from `:composeApp` via `IosTabBarHostBridge`.
final class QrezzyTabBarController: UITabBarController, UITabBarControllerDelegate {
    private let composeViewController: UIViewController
    private let tabBarBridge: IosTabBarHostBridge
    private let tabSlots: [QrezzyTabSlotViewController]
    private let initialTabIndex: Int
    private let onAppearanceModeChanged: (IosAppearanceMode) -> Void

    private var currentTabItems: [IosNativeTabItem] = []
    private var isTabBarVisible = false
    private var appearanceMode: IosAppearanceMode = .system

    init(
        composeViewController: UIViewController,
        tabBarBridge: IosTabBarHostBridge,
        initialTabIndex: Int,
        onAppearanceModeChanged: @escaping (IosAppearanceMode) -> Void
    ) {
        let count = max(Int(tabBarBridge.tabCount), 1)
        let slots = (0..<count).map { index in
            QrezzyTabSlotViewController(index: index)
        }
        self.composeViewController = composeViewController
        self.tabBarBridge = tabBarBridge
        self.tabSlots = slots
        self.initialTabIndex = min(max(initialTabIndex, 0), slots.count - 1)
        self.onAppearanceModeChanged = onAppearanceModeChanged
        super.init(nibName: nil, bundle: nil)
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask {
        .portrait
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        delegate = self
        viewControllers = tabSlots
        selectedIndex = initialTabIndex
        applyTabBarVisibility(false, animated: false)
        attachComposeViewController(to: tabSlots[initialTabIndex])
        tabBarBridge.onStateChanged = { [weak self] state in
            DispatchQueue.main.async {
                self?.applyState(state)
            }
        }
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        // Re-apply once the view is attached to a UIWindow so Liquid Glass adopts the active theme.
        syncAppearanceStyle()
        applySelectedTabTintColor(for: selectedIndex)
    }

    /// Re-applies the active Light/Dark/System UIKit style override (clearing overrides in System mode).
    func syncAppearanceStyle() {
        applyInterfaceStyle(appearanceMode: appearanceMode)
    }

    /// Handles taps on both inactive and already-active tabs. Reselecting the active tab notifies
    /// Compose (triggering `reselectTick` to pop nested History/Settings back stacks) without a
    /// redundant UIKit tab transition.
    func tabBarController(
        _ tabBarController: UITabBarController,
        shouldSelect viewController: UIViewController
    ) -> Bool {
        guard let targetIndex = tabSlots.firstIndex(where: { $0 === viewController }) else {
            return true
        }
        if viewController === selectedViewController {
            tabBarBridge.onNativeTabTapped(index: Int32(targetIndex))
            return false
        }
        attachComposeViewController(to: viewController)
        applySelectedTabTintColor(for: targetIndex)
        return true
    }

    /// Completes tab switches initiated by taps or interactive iOS 26+ Liquid Glass drag gestures.
    func tabBarController(
        _ tabBarController: UITabBarController,
        didSelect viewController: UIViewController
    ) {
        guard let targetIndex = tabSlots.firstIndex(where: { $0 === viewController }) else {
            return
        }
        attachComposeViewController(to: viewController)
        applySelectedTabTintColor(for: targetIndex)
        tabBarBridge.onNativeTabTapped(index: Int32(targetIndex))
    }

    /// Applies the latest immutable tab bar snapshot emitted by `:composeApp`.
    private func applyState(_ state: IosNativeTabBarState) {
        appearanceMode = state.appearanceMode
        onAppearanceModeChanged(state.appearanceMode)
        applyInterfaceStyle(appearanceMode: state.appearanceMode)

        if state.tabItems.count == tabSlots.count {
            currentTabItems = state.tabItems
            for (index, item) in state.tabItems.enumerated() {
                let slot = tabSlots[index]
                let currentItem = slot.tabBarItem
                let titleChanged = currentItem?.title != item.title
                let iconChanged = item.icon != nil && currentItem?.image !== item.icon
                if titleChanged || iconChanged {
                    slot.title = item.title
                    let updatedIcon = item.icon ?? currentItem?.image
                    let replacementItem = UITabBarItem(
                        title: item.title,
                        image: updatedIcon,
                        selectedImage: updatedIcon
                    )
                    replacementItem.tag = index
                    slot.tabBarItem = replacementItem
                }
            }
        }

        let targetIndex = Int(state.selectedTabIndex)
        if targetIndex >= 0, targetIndex < tabSlots.count, targetIndex != selectedIndex {
            attachComposeViewController(to: tabSlots[targetIndex])
            selectedIndex = targetIndex
        }
        applySelectedTabTintColor(for: selectedIndex)

        if state.isHomeVisible != isTabBarVisible {
            applyTabBarVisibility(state.isHomeVisible, animated: true)
        }
    }

    /// Updates `UITabBar.tintColor` to match the selected tab's QREZZY accent color.
    private func applySelectedTabTintColor(for index: Int) {
        guard index >= 0, index < currentTabItems.count else { return }
        let color = UIColor(argb: currentTabItems[index].selectedIconColorArgb)
        if tabBar.tintColor != color {
            tabBar.tintColor = color
        }
    }

    /// Propagates the active Light/Dark style to UIKit, or clears all overrides in System mode
    /// so iOS live system appearance changes flow unimpeded to UIKit and Compose.
    private func applyInterfaceStyle(appearanceMode: IosAppearanceMode) {
        let style: UIUserInterfaceStyle
        switch appearanceMode {
        case .light:
            style = .light
        case .dark:
            style = .dark
        default:
            style = .unspecified
        }
        overrideUserInterfaceStyle = style
        tabBar.overrideUserInterfaceStyle = style
        composeViewController.overrideUserInterfaceStyle = style
        parent?.overrideUserInterfaceStyle = style
        view.window?.rootViewController?.overrideUserInterfaceStyle = style
        view.window?.overrideUserInterfaceStyle = style
    }

    /// Hides the tab bar during Splash/Onboarding and shows it once Home is active.
    private func applyTabBarVisibility(_ visible: Bool, animated: Bool) {
        isTabBarVisible = visible
        if #available(iOS 18.0, *) {
            setTabBarHidden(!visible, animated: animated)
        } else {
            tabBar.isHidden = !visible
        }
    }

    /// Moves the single shared `ComposeUIViewController` into the currently active tab slot so
    /// Compose preserves all tab state and renders edge-to-edge behind the floating tab bar.
    private func attachComposeViewController(to host: UIViewController) {
        if composeViewController.parent === host {
            return
        }
        composeViewController.willMove(toParent: nil)
        composeViewController.view.removeFromSuperview()
        composeViewController.removeFromParent()

        host.addChild(composeViewController)
        composeViewController.view.translatesAutoresizingMaskIntoConstraints = false
        host.view.addSubview(composeViewController.view)
        NSLayoutConstraint.activate([
            composeViewController.view.topAnchor.constraint(equalTo: host.view.topAnchor),
            composeViewController.view.bottomAnchor.constraint(equalTo: host.view.bottomAnchor),
            composeViewController.view.leadingAnchor.constraint(equalTo: host.view.leadingAnchor),
            composeViewController.view.trailingAnchor.constraint(equalTo: host.view.trailingAnchor)
        ])
        composeViewController.didMove(toParent: host)
    }
}

/// Lightweight per-tab host view controller whose `UITabBarItem` metadata (title and icon) is
/// populated dynamically from `:composeApp`.
private final class QrezzyTabSlotViewController: UIViewController {
    init(index: Int) {
        super.init(nibName: nil, bundle: nil)
        tabBarItem = UITabBarItem(title: nil, image: nil, selectedImage: nil)
        tabBarItem.tag = index
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }
}

/// Converts a 32-bit ARGB color value exported from Compose into a UIKit `UIColor`.
private extension UIColor {
    convenience init(argb: Int64) {
        let value = UInt64(bitPattern: argb)
        let alpha = CGFloat((value >> 24) & 0xFF) / 255.0
        let red = CGFloat((value >> 16) & 0xFF) / 255.0
        let green = CGFloat((value >> 8) & 0xFF) / 255.0
        let blue = CGFloat(value & 0xFF) / 255.0
        self.init(red: red, green: green, blue: blue, alpha: alpha)
    }
}
