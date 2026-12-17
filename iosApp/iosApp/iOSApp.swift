import SwiftUI
import FirebaseCore
import Shared

@main
struct iOSApp: App {
    init() {
        // GoogleService-Info.plist is gitignored. Without it the app starts with Firebase disabled.
        // RNF-19: a Debug build carries the development project's file, and Release the hotel's.
        let hasFirebaseConfig = Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil
        if hasFirebaseConfig {
            FirebaseApp.configure()
        }
        KoinIosKt.doInitKoinIos(firebaseEnabled: hasFirebaseConfig, development: isDevelopmentBuild)
    }

    private var isDevelopmentBuild: Bool {
        #if DEBUG
        return true
        #else
        return false
        #endif
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
