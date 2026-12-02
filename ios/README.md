# Telefam Apple Clients (iPhone, iPad, watchOS)

## Requirements
- Xcode 15+ (Swift 5.9, C++20)
- [XcodeGen](https://github.com/yonaskolb/XcodeGen) (`brew install xcodegen`)

## Setup
1. Copy `Config.xcconfig.example` to `Config.xcconfig` and set `TELEFAM_API_BASE_URL` and your 64-hex `TELEFAM_TRANSPORT_PSK_HEX`.
2. Generate the Xcode project:
   ```bash
   cd ios && xcodegen generate
   ```
3. Open `Telefam.xcodeproj`, select your Apple Developer Team for Signing & Capabilities (`Sign In with Apple` is already enabled), and build for iPhone, iPad, or Apple Watch (`TelefamWatch`).

## Architecture
- `TelefamCoreCpp`: Same C++20 cryptographic core (`telefam_crypto.cpp`) used by Android JNI, exposed via `telefam_c_bridge.h`.
- `TelefamShared`: Cross-platform Swift layer (`TelefamAuthViewModel`, `TelefamEncryptedApiClient`, `TelefamCountryDetector`, `TelefamFingerprintProvider`, `TelefamCooldownStore`, `TelefamAppleSignInCoordinator`).
- `TelefamApp`: SwiftUI client for iPhone & iPad matching the Android UI with **Continue with Apple**.
- `TelefamWatchApp`: SwiftUI companion client for Apple Watch.
