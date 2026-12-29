package com.odiousapps.z2mdash.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/**
 * LowBatteryAlertManager's state, all keyed by "brokerId|topic" - which topics have reported a
 * battery before, and the reading each low or critical one last notified at. Kept on disk for the
 * same reason as TemperatureAlertState: periodic background checks usually run in a freshly
 * started process, which would otherwise repeat a critical alert on every check and never notice
 * a battery dropping low between them.
 */
@Serializable
data class BatteryAlertState(
    val seen: Set<String> = emptySet(),
    val low: Map<String, Double> = emptyMap(),
    val critical: Map<String, Double> = emptyMap()
)

class BatteryAlertStateRepository(context: Context) {
    private val file = File(context.filesDir, "battery_alert_state.json")
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): BatteryAlertState = try {
        if (file.exists()) json.decodeFromString(BatteryAlertState.serializer(), file.readText()) else BatteryAlertState()
    } catch (_: Exception) {
        BatteryAlertState()
    }

    // Temp file then rename, same as PayloadCacheRepository.save - a check can be killed mid-write.
    fun save(state: BatteryAlertState) {
        try {
            val tempFile = File(file.parentFile, "${file.name}.${System.nanoTime()}.tmp")
            tempFile.writeText(json.encodeToString(BatteryAlertState.serializer(), state))
            tempFile.renameTo(file)
        } catch (_: Exception) {
            // Losing a write only risks one repeated or missed notification.
        }
    }
}
