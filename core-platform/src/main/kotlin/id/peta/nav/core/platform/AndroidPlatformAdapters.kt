package id.peta.nav.core.platform

import android.os.Build
import android.os.SystemClock
import android.util.Log
import id.peta.nav.shared.port.DispatcherProvider
import id.peta.nav.shared.port.LogCategory
import id.peta.nav.shared.port.MonotonicClock
import id.peta.nav.shared.port.SafeLogger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

class AndroidDispatcherProvider : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

class AndroidMonotonicClock : MonotonicClock {
    override fun nowMs(): Long = SystemClock.elapsedRealtime()
}

class AndroidSafeLogger(
    private val tag: String = "PetaNav",
) : SafeLogger {
    override fun event(category: LogCategory, code: String, metrics: Map<String, Long>) {
        val metricsText = if (metrics.isEmpty()) "" else " " + metrics.entries.joinToString(",") { "${it.key}=${it.value}" }
        Log.i(tag, "[${category.name}] $code$metricsText")
    }
}

enum class OemManufacturer {
    XIAOMI,
    SAMSUNG,
    OPPO_REALME,
    VIVO,
    HUAWEI,
    OTHER;

    companion object {
        fun detect(raw: String = Build.MANUFACTURER): OemManufacturer {
            val normalized = raw.lowercase()
            return when {
                "xiaomi" in normalized || "redmi" in normalized || "poco" in normalized -> XIAOMI
                "samsung" in normalized -> SAMSUNG
                "oppo" in normalized || "realme" in normalized || "oneplus" in normalized -> OPPO_REALME
                "vivo" in normalized || "iqoo" in normalized -> VIVO
                "huawei" in normalized || "honor" in normalized -> HUAWEI
                else -> OTHER
            }
        }
    }
}
