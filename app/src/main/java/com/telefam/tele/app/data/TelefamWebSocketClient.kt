package com.telefam.tele.app.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

class TelefamWebSocketClient(
    private val okHttpClient: OkHttpClient,
    private val urlProvider: () -> String?
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val helloAdapter = moshi.adapter(TelefamWsAuthHelloDto::class.java)
    private val actionAdapter = moshi.adapter(TelefamWsClientActionDto::class.java)
    private val eventAdapter = moshi.adapter(TelefamWsServerEventDto::class.java)

    private val _events = MutableSharedFlow<TelefamWsServerEventDto>(extraBufferCapacity = 64)
    val events: SharedFlow<TelefamWsServerEventDto> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var activeSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var activeSessionToken: String? = null
    private var activeFpHash: String? = null
    private var stopped = true

    fun connect(sessionToken: String, deviceFpHash: String) {
        activeSessionToken = sessionToken
        activeFpHash = deviceFpHash
        stopped = false
        reconnectJob?.cancel()
        openSocket()
    }

    fun updateCredentials(sessionToken: String, deviceFpHash: String) {
        val changed = activeSessionToken != sessionToken || activeFpHash != deviceFpHash
        activeSessionToken = sessionToken
        activeFpHash = deviceFpHash
        if (!stopped && changed) {
            reconnectJob?.cancel()
            openSocket()
        }
    }

    fun disconnect() {
        stopped = true
        reconnectJob?.cancel()
        activeSocket?.close(1000, "closed")
        activeSocket = null
        _isConnected.value = false
    }

    fun sendTyping(peerUserId: String, isTyping: Boolean) {
        sendAction(
            TelefamWsClientActionDto(
                type = "TYPING",
                peerUserId = peerUserId,
                isTyping = isTyping
            )
        )
    }

    fun sendReceipt(peerUserId: String, messageIds: List<String>, receiptType: String = "READ") {
        if (messageIds.isEmpty()) return
        sendAction(
            TelefamWsClientActionDto(
                type = "RECEIPT",
                peerUserId = peerUserId,
                messageIds = messageIds,
                receiptType = receiptType
            )
        )
    }

    fun sendPing() {
        sendAction(TelefamWsClientActionDto(type = "PING"))
    }

    private fun sendAction(action: TelefamWsClientActionDto) {
        val sock = activeSocket ?: return
        runCatching {
            sock.send(actionAdapter.toJson(action))
        }
    }

    private fun openSocket() {
        val url = urlProvider() ?: return
        val token = activeSessionToken ?: return
        val fp = activeFpHash ?: return

        activeSocket?.cancel()
        val request = Request.Builder().url(url).build()
        activeSocket = okHttpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    val hello = TelefamWsAuthHelloDto(
                        type = "AUTH",
                        sessionToken = token,
                        deviceFingerprintHash = fp
                    )
                    webSocket.send(helloAdapter.toJson(hello))
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val evt = runCatching { eventAdapter.fromJson(text) }.getOrNull() ?: return
                    if (evt.eventType == "AUTH_OK") {
                        _isConnected.value = true
                    }
                    _events.tryEmit(evt)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    _isConnected.value = false
                    scheduleReconnect()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    _isConnected.value = false
                    scheduleReconnect()
                }
            }
        )
    }

    private fun scheduleReconnect() {
        if (stopped) return
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3_500L)
            if (!stopped) {
                openSocket()
            }
        }
    }
}
