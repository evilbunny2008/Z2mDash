package com.odiousapps.z2mdash.mqtt

import com.odiousapps.z2mdash.data.AppConfig
import com.odiousapps.z2mdash.data.BatteryType
import com.odiousapps.z2mdash.data.Panel
import com.odiousapps.z2mdash.data.clusterNameOf
import com.odiousapps.z2mdash.data.clusterOf

/** A sensor with alerts whose broker isn't keeping its readings; [key] is its "brokerId|topic". */
data class UnretainedSensor(val key: String, val name: String)

/**
 * Temperature tiles with limits set, and rechargeable alkaline devices, that aren't retained on
 * their broker (see MqttConnectionManager.watchRetain), so their alerts can't be checked while the
 * app is closed unless Background Work keeps a live connection. Empty while it does.
 */
fun unretainedAlertSensors(config: AppConfig, unretainedKeys: Set<String>): List<UnretainedSensor> {
    if (config.backgroundWorkEnabled) return emptyList()
    val temperature = if (!config.temperatureAlertsEnabled) emptyList() else config.groups
        .flatMap { it.panels }
        .filterIsInstance<Panel.Sensor>()
        .filter { TemperatureAlertManager.isTemperatureAlertPanel(it) && config.temperatureAlertLimits[it.id] != null }
        .map { "${it.brokerId}|${it.topic}" to it }
        .filter { [key, _] -> key in unretainedKeys }
    val alkaline = if (!config.alkalineBatteryAlertsEnabled) emptyList() else unretainedKeys.mapNotNull { key ->
        config.panelForTopicKey(key)
            ?.takeIf { config.clusterOf(it)?.batteryType == BatteryType.RECHARGEABLE_ALKALINE }
            ?.let { key to it }
    }
    return (temperature + alkaline)
        .map { [key, panel] -> UnretainedSensor(key, config.clusterNameOf(panel).ifBlank { panel.label }) }
        .distinctBy { it.key }
}

/** The topic [panel]'s own readings arrive on, if it has one. */
fun readingTopicOf(panel: Panel): String? = when (panel) {
    is Panel.Sensor -> panel.topic
    is Panel.Toggle -> panel.stateTopic
    is Panel.Button -> null
}?.takeIf { it.isNotBlank() }

/**
 * The dashboard panel that the device behind [compositeKey] ("brokerId|topic") belongs to - see
 * LowBatteryAlertManager.deviceNameFor's doc on the matching.
 */
fun AppConfig.panelForTopicKey(compositeKey: String): Panel? {
    val brokerId = compositeKey.substringBefore('|')
    val topic = compositeKey.substringAfter('|')
    val topicBase = topic.removeSuffix("/app")
    val panelsOnThisBroker = groups.asSequence()
        .flatMap { it.panels }
        .filter { it.brokerId == brokerId }
    return panelsOnThisBroker.firstOrNull { readingTopicOf(it) == topic }
        ?: panelsOnThisBroker.firstOrNull { readingTopicOf(it)?.removeSuffix("/app") == topicBase }
}
