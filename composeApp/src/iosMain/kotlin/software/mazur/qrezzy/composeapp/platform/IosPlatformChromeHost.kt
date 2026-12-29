package software.mazur.qrezzy.composeapp.platform

import platform.UIKit.UIImage
import platform.UIKit.UIView

/**
 * Host callbacks registered by `iosApp` so `:composeApp` can render native iOS 26+ Liquid Glass
 * UIKit buttons (`UIButton.Configuration.glass()`) without relying on ObjC reflection.
 */
object IosPlatformChromeHost {
    var createGlassIconButton: ((label: String, icon: UIImage?, enabled: Boolean, onTap: () -> Unit) -> UIView)? = null
    var updateGlassIconButton: ((view: UIView, label: String, icon: UIImage?, enabled: Boolean, onTap: () -> Unit) -> Unit)? = null
}
