import SwiftUI
import shared

@main
struct TehranMetroApp: App {
    init() {
        // Compose resolves ViewModels as soon as the root composable runs, so
        // Koin has to be started before the Compose UI controller is created.
        IosKoinKt.doInitKoinIos()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
