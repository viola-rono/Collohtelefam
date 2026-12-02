// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "TelefamCore",
    defaultLocalization: "en",
    platforms: [
        .iOS(.v16),
        .watchOS(.v9)
    ],
    products: [
        .library(
            name: "TelefamShared",
            targets: ["TelefamShared"]
        )
    ],
    targets: [
        .target(
            name: "TelefamCoreCpp",
            path: "TelefamCoreCpp",
            sources: ["src"],
            publicHeadersPath: "include",
            cxxSettings: [
                .headerSearchPath("include"),
                .unsafeFlags(["-std=c++20"])
            ]
        ),
        .target(
            name: "TelefamShared",
            dependencies: ["TelefamCoreCpp"],
            path: "TelefamShared",
            resources: [
                .process("Resources")
            ],
            swiftSettings: [
                .define("SWIFT_PACKAGE")
            ]
        )
    ],
    cxxLanguageStandard: .cxx20
)
