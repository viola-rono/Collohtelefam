import Foundation

public enum TelefamWsConnectionState: String, Sendable {
    case disconnected
    case connecting
    case connected
}

public actor TelefamWebSocketClient {
    private let authApi: TelefamAuthApi
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    private var webSocketTask: URLSessionWebSocketTask?
    private var urlSession: URLSession?
    private var receiveLoopTask: Task<Void, Never>?
    private var reconnectLoopTask: Task<Void, Never>?

    private var activeSessionToken: String?
    private var activeDeviceFpHash: String?
    private var shouldBeConnected: Bool = false
    private var stateHandler: (@Sendable (TelefamWsConnectionState) -> Void)?
    private var eventHandler: (@Sendable (TelefamWsServerEventDto) -> Void)?

    public init(authApi: TelefamAuthApi = TelefamEncryptedApiClient()) {
        self.authApi = authApi
    }

    public func setHandlers(
        onStateChange: @escaping @Sendable (TelefamWsConnectionState) -> Void,
        onEvent: @escaping @Sendable (TelefamWsServerEventDto) -> Void
    ) {
        self.stateHandler = onStateChange
        self.eventHandler = onEvent
    }

    public func connect(sessionToken: String, deviceFpHash: String) {
        let cleanToken = sessionToken.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanToken.isEmpty else { return }
        let tokenChanged = activeSessionToken != cleanToken || activeDeviceFpHash != deviceFpHash
        activeSessionToken = cleanToken
        activeDeviceFpHash = deviceFpHash
        shouldBeConnected = true

        if !tokenChanged && webSocketTask != nil {
            return
        }
        startReconnectLoopIfNeeded()
        Task {
            await openSocketNow()
        }
    }

    public func updateCredentials(sessionToken: String, deviceFpHash: String) {
        let cleanToken = sessionToken.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !cleanToken.isEmpty else { return }
        let changed = activeSessionToken != cleanToken || activeDeviceFpHash != deviceFpHash
        activeSessionToken = cleanToken
        activeDeviceFpHash = deviceFpHash
        if shouldBeConnected && changed {
            if let task = webSocketTask {
                sendAuthFrame(on: task, sessionToken: cleanToken, deviceFpHash: deviceFpHash)
            } else {
                Task { await openSocketNow() }
            }
        }
    }

    public func reconnectNowIfNeeded() {
        guard shouldBeConnected, webSocketTask == nil else { return }
        Task {
            await openSocketNow()
        }
    }

    public func disconnect() {
        shouldBeConnected = false
        reconnectLoopTask?.cancel()
        reconnectLoopTask = nil
        closeCurrentSocket()
        stateHandler?(.disconnected)
    }

    public func sendTyping(peerUserId: String, isTyping: Bool) {
        sendAction(TelefamWsClientActionDto(
            type: "TYPING",
            peerUserId: peerUserId,
            isTyping: isTyping
        ))
    }

    public func sendReceipt(peerUserId: String, messageIds: [String], receiptType: String = "READ") {
        guard !messageIds.isEmpty else { return }
        sendAction(TelefamWsClientActionDto(
            type: "RECEIPT",
            peerUserId: peerUserId,
            messageIds: messageIds,
            receiptType: receiptType
        ))
    }

    public func sendPing() {
        sendAction(TelefamWsClientActionDto(type: "PING"))
    }

    private func sendAction(_ action: TelefamWsClientActionDto) {
        guard let task = webSocketTask,
              let data = try? encoder.encode(action),
              let text = String(data: data, encoding: .utf8) else {
            return
        }
        task.send(.string(text)) { _ in }
    }

    private func startReconnectLoopIfNeeded() {
        guard reconnectLoopTask == nil else { return }
        reconnectLoopTask = Task { [weak self] in
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: 3_500_000_000)
                if Task.isCancelled { break }
                guard let self else { break }
                await self.periodicMaintenanceTick()
            }
        }
    }

    private func periodicMaintenanceTick() async {
        guard shouldBeConnected else { return }
        guard TelefamNetworkMonitor.shared.isConnected else {
            if webSocketTask != nil {
                closeCurrentSocket()
                stateHandler?(.disconnected)
            }
            return
        }
        if webSocketTask == nil {
            await openSocketNow()
        } else {
            sendPing()
        }
    }

    private func openSocketNow() async {
        guard shouldBeConnected,
              TelefamNetworkMonitor.shared.isConnected,
              let token = activeSessionToken, !token.isEmpty,
              let fpHash = activeDeviceFpHash, !fpHash.isEmpty,
              let url = authApi.buildWebSocketUrl() else {
            return
        }

        closeCurrentSocket()
        stateHandler?(.connecting)

        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 15
        let session = URLSession(configuration: config)
        let task = session.webSocketTask(with: url)
        self.urlSession = session
        self.webSocketTask = task
        task.resume()

        sendAuthFrame(on: task, sessionToken: token, deviceFpHash: fpHash)

        receiveLoopTask = Task { [weak self] in
            await self?.runReceiveLoop(for: task)
        }
    }

    private func sendAuthFrame(on task: URLSessionWebSocketTask, sessionToken: String, deviceFpHash: String) {
        let hello = TelefamWsAuthHelloDto(
            type: "AUTH",
            sessionToken: sessionToken,
            deviceFingerprintHash: deviceFpHash
        )
        guard let data = try? encoder.encode(hello),
              let text = String(data: data, encoding: .utf8) else {
            return
        }
        task.send(.string(text)) { [weak self] error in
            if error != nil {
                Task { await self?.handleSocketClosed(task) }
            }
        }
    }

    private func runReceiveLoop(for task: URLSessionWebSocketTask) async {
        while !Task.isCancelled {
            do {
                let message = try await task.receive()
                let rawData: Data?
                switch message {
                case .string(let text):
                    rawData = text.data(using: .utf8)
                case .data(let data):
                    rawData = data
                @unknown default:
                    rawData = nil
                }
                if let rawData,
                   let evt = try? decoder.decode(TelefamWsServerEventDto.self, from: rawData) {
                    if evt.eventType.uppercased() == "AUTH_OK" {
                        stateHandler?(.connected)
                    }
                    eventHandler?(evt)
                }
            } catch {
                await handleSocketClosed(task)
                break
            }
        }
    }

    private func handleSocketClosed(_ task: URLSessionWebSocketTask) async {
        guard webSocketTask === task else { return }
        closeCurrentSocket()
        stateHandler?(.disconnected)
    }

    private func closeCurrentSocket() {
        receiveLoopTask?.cancel()
        receiveLoopTask = nil
        webSocketTask?.cancel(with: .goingAway, reason: nil)
        webSocketTask = nil
        urlSession?.invalidateAndCancel()
        urlSession = nil
    }
}
