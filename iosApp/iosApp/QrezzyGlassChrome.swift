import ComposeApp
import UIKit

/// Registers native UIKit factories for iOS 26+ Liquid Glass top-bar controls so `:composeApp`
/// can embed genuine `UIButton.Configuration.glass()` buttons while keeping a frosted fallback on
/// iOS 16–18.
enum QrezzyGlassChrome {
    static func register() {
        IosPlatformChromeHost.shared.createGlassIconButton = { label, icon, enabled, onTap in
            let container = QrezzyGlassIconButtonContainer()
            container.apply(label: label, icon: icon, enabled: enabled.boolValue) {
                _ = onTap()
            }
            return container
        }
        IosPlatformChromeHost.shared.updateGlassIconButton = { view, label, icon, enabled, onTap in
            guard let container = view as? QrezzyGlassIconButtonContainer else { return }
            container.apply(label: label, icon: icon, enabled: enabled.boolValue) {
                _ = onTap()
            }
        }
    }
}

/// Transparent overflow container hosting a centered 46pt circular Liquid Glass `UIButton`.
///
/// Compose `UIKitView` clips its interop wrapper to its layout bounds; hosting the 46pt glass
/// button centered inside a larger transparent container preserves the unclipped Liquid Glass
/// rim, shadow, and interactive press-scale animation while restricting hit-testing to the button.
private final class QrezzyGlassIconButtonContainer: UIView {
    private static let buttonSize: CGFloat = 46

    private let button: UIButton
    private var onTapHandler: (() -> Void)?
    private var lastIcon: UIImage?
    private var lastEnabled: Bool?

    override init(frame: CGRect) {
        var initialConfig = Self.makeInitialButtonConfiguration()
        initialConfig.cornerStyle = .capsule
        initialConfig.contentInsets = .zero

        let button = UIButton(configuration: initialConfig)
        self.button = button
        super.init(frame: frame)

        isOpaque = false
        backgroundColor = .clear
        clipsToBounds = false
        layer.masksToBounds = false

        button.translatesAutoresizingMaskIntoConstraints = false
        button.clipsToBounds = false
        button.addTarget(self, action: #selector(handleTap), for: .touchUpInside)
        addSubview(button)

        NSLayoutConstraint.activate([
            button.centerXAnchor.constraint(equalTo: centerXAnchor),
            button.centerYAnchor.constraint(equalTo: centerYAnchor),
            button.widthAnchor.constraint(equalToConstant: Self.buttonSize),
            button.heightAnchor.constraint(equalToConstant: Self.buttonSize)
        ])
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func didMoveToSuperview() {
        super.didMoveToSuperview()
        disableSuperviewClipping()
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        disableSuperviewClipping()
    }

    private func disableSuperviewClipping() {
        superview?.clipsToBounds = false
        superview?.layer.masksToBounds = false
    }

    override func hitTest(_ point: CGPoint, with event: UIEvent?) -> UIView? {
        let buttonPoint = convert(point, to: button)
        guard button.bounds.contains(buttonPoint) else { return nil }
        return button.hitTest(buttonPoint, with: event)
    }

    func apply(label: String, icon: UIImage?, enabled: Bool, onTap: @escaping () -> Void) {
        onTapHandler = onTap
        if button.accessibilityLabel != label {
            button.accessibilityLabel = label
        }
        if lastEnabled != enabled {
            lastEnabled = enabled
            button.isEnabled = enabled
            button.alpha = enabled ? 1.0 : 0.45
        }
        if lastIcon !== icon {
            lastIcon = icon
            if var config = button.configuration {
                config.image = icon
                button.configuration = config
            }
        }
    }

    @objc private func handleTap() {
        onTapHandler?()
    }

    private static func makeInitialButtonConfiguration() -> UIButton.Configuration {
        #if compiler(>=6.2)
        if #available(iOS 26.0, *) {
            return UIButton.Configuration.glass()
        }
        #endif
        var config = UIButton.Configuration.tinted()
        config.baseBackgroundColor = UIColor.secondarySystemFill
        return config
    }
}
