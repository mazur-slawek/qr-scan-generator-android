package software.mazur.qrezzy.composeapp.navigation

sealed class SharedRootRoute(val route: String) {
    data object Splash : SharedRootRoute("splash")

    data object Onboarding : SharedRootRoute("onboarding")

    data object Home : SharedRootRoute("home")
}
