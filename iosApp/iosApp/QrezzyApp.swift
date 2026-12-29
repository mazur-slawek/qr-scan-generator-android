import SwiftUI

@main
struct QrezzyApp: App {
    init() {
        QrezzyGlassChrome.register()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .ignoresSafeArea()
        }
    }
}
