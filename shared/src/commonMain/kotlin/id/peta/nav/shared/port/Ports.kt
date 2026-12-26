package id.peta.nav.shared.port

import id.peta.nav.shared.model.HapticCode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow

interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

interface MonotonicClock {
    fun nowMs(): Long
}

enum class LogCategory {
    PARSER,
    TRANSPORT,
    LIFECYCLE,
    BILLING,
    DIAGNOSTICS,
}

/**
 * Zero-PII logger contract: accepts only enum category, event code, and numeric metrics.
 * Raw street names, addresses, URLs, or GPS coordinates cannot be logged through this port.
 */
interface SafeLogger {
    fun event(category: LogCategory, code: String, metrics: Map<String, Long> = emptyMap())
}

enum class ConnectionState {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
}

interface WatchTransportAdapter {
    suspend fun connect()
    suspend fun sendNavFrame(bytes: ByteArray): Boolean
    suspend fun sendHaptic(code: HapticCode): Boolean
    suspend fun wakeApp(): Boolean
    suspend fun closeApp(): Boolean
    fun observeConnectionState(): Flow<ConnectionState>
}
