import SwiftUI
import TelefamShared

@main
struct TelefamApp: App {
    @StateObject private var viewModel = TelefamAuthViewModel()
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.colorScheme) private var systemScheme

    var body: some Scene {
        WindowGroup {
            Group {
                if viewModel.isInitializing {
                    TelefamPalette.resolve(for: effectiveColorScheme).canvasBackground
                        .ignoresSafeArea()
                } else if viewModel.step == .authenticated {
                    TelefamHomeView(viewModel: viewModel)
                } else {
                    TelefamAuthView(viewModel: viewModel)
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

    private var effectiveColorScheme: ColorScheme {
        preferredScheme ?? systemScheme
    }
}
