import SwiftUI
import TelefamShared

@main
struct TelefamWatchApp: App {
    @StateObject private var viewModel = TelefamAuthViewModel()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            NavigationStack {
                if viewModel.isInitializing {
                    Color.clear
                } else {
                    TelefamWatchAuthView(viewModel: viewModel)
                }
            }
            .preferredColorScheme(preferredScheme)
            .onChange(of: scenePhase) { newPhase in
                if newPhase == .active {
                    viewModel.refreshSessionIfNeeded()
                    viewModel.syncPendingOnResume()
                }
            }
        }
    }

    private var preferredScheme: ColorScheme? {
        switch viewModel.themeMode {
        case .system: return nil
        case .light: return .light
        case .dark: return .dark
        }
    }
}
