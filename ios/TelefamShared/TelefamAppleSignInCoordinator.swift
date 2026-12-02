import AuthenticationServices
import CryptoKit
import Foundation
#if os(iOS)
import UIKit
#endif

public enum TelefamAppleCredentialResult: Sendable {
    case success(identityToken: String)
    case cancelled
    case unavailableOrFailed
}

@MainActor
public final class TelefamAppleSignInCoordinator: NSObject {
    private var continuation: CheckedContinuation<TelefamAppleCredentialResult, Never>?
    private var currentController: ASAuthorizationController?

    public func requestIdentityToken() async -> TelefamAppleCredentialResult {
        if continuation != nil {
            return .cancelled
        }
        return await withCheckedContinuation { cont in
            self.continuation = cont
            let provider = ASAuthorizationAppleIDProvider()
            let request = provider.createRequest()
            request.requestedScopes = [.fullName, .email]
            request.nonce = Self.sha256Hex(UUID().uuidString)

            let controller = ASAuthorizationController(authorizationRequests: [request])
            controller.delegate = self
            #if os(iOS)
            controller.presentationContextProvider = self
            #endif
            self.currentController = controller
            controller.performRequests()
        }
    }

    private func complete(with result: TelefamAppleCredentialResult) {
        let cont = continuation
        continuation = nil
        currentController = nil
        cont?.resume(returning: result)
    }

    private static func sha256Hex(_ input: String) -> String {
        let digest = SHA256.hash(data: Data(input.utf8))
        return digest.map { String(format: "%02x", $0) }.joined()
    }
}

extension TelefamAppleSignInCoordinator: ASAuthorizationControllerDelegate {
    nonisolated public func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithAuthorization authorization: ASAuthorization
    ) {
        Task { @MainActor in
            guard let credential = authorization.credential as? ASAuthorizationAppleIDCredential,
                  let tokenData = credential.identityToken,
                  let jwt = String(data: tokenData, encoding: .utf8),
                  !jwt.isEmpty else {
                complete(with: .unavailableOrFailed)
                return
            }
            complete(with: .success(identityToken: jwt))
        }
    }

    nonisolated public func authorizationController(
        controller: ASAuthorizationController,
        didCompleteWithError error: Error
    ) {
        Task { @MainActor in
            let authError = error as? ASAuthorizationError
            if authError?.code == .canceled {
                complete(with: .cancelled)
            } else {
                complete(with: .unavailableOrFailed)
            }
        }
    }
}

#if os(iOS)
extension TelefamAppleSignInCoordinator: ASAuthorizationControllerPresentationContextProviding {
    public func presentationAnchor(for controller: ASAuthorizationController) -> ASPresentationAnchor {
        let scenes = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
        if let activeWindow = scenes
            .flatMap(\.windows)
            .first(where: \.isKeyWindow) {
            return activeWindow
        }
        if let firstScene = scenes.first {
            return ASPresentationAnchor(windowScene: firstScene)
        }
        return ASPresentationAnchor()
    }
}
#endif
