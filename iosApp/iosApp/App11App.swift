import SwiftUI

@main
struct App11App: App {
    @StateObject private var store = App11Store()

    var body: some Scene {
        WindowGroup {
            RootView(store: store)
        }
    }
}
