package com.odiousapps.z2mdash.mqtt

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.odiousapps.z2mdash.R
import com.odiousapps.z2mdash.data.BatteryAlertState
import com.odiousapps.z2mdash.data.BatteryAlertStateRepository
import com.odiousapps.z2mdash.data.BatteryType
import com.odiousapps.z2mdash.data.ConfigRepository
import com.odiousapps.z2mdash.data.JsonPath
import com.odiousapps.z2mdash.data.clusterNameOf
import com.odiousapps.z2mdash.data.clusterOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** A rechargeable alkaline device at the critical level, for the in-app popup. */
data class CriticalBattery(val key: String, val deviceName: String, val battery: Double)

/**
 * Watches every incoming MQTT payload, across every broker/topic, for a JSON "battery" field -
 * deliberately unscoped to any configured panel, the same as SmokeAlertManager, so a device's
 * battery is monitored the moment it starts reporting one, with nothing to add on the dashboard
 * for it. Posts a notification once a reading drops into the low range (above 0, at or below
 * [LOW_BATTERY_THRESHOLD], or strictly below [NIMH_LOW_BATTERY_THRESHOLD] for a cluster set to
 * NiMH) - 0 itself is excluded, except for a cluster set to rechargeable alkaline: some Zigbee
 * devices are mains/USB powered but still report a hardcoded battery of 0 in their firmware, which
 * would otherwise permanently misread as "critically low". Re-notifies
 * (updating, not stacking, the same notification) as the reading keeps moving while still in the
 * low range, but only once it's moved by at least [LOW_BATTERY_STEP] since the value that
 * triggered the last notification - not on every repeated message reporting essentially the same
 * level - naming whichever dashboard cluster that topic belongs to (falling back to the topic's
 * own last segment if it isn't on the dashboard at all), and clears the notification once the
 * reading recovers back above the threshold.
 *
 * A topic's very first observed reading - low or not - only seeds [lastNotifiedValue] silently
 * rather than being compared against it, the same treatment WateringAlertManager gives a panel's
 * first observation. That state survives restarts (see BatteryAlertStateRepository), so a device
 * that's been sitting at the same low battery for weeks doesn't re-notify on every app launch, yet
 * one that dropped while the app was closed still does on the next reading.
 *
 * Clusters set to rechargeable alkaline also get a critical notification, on its own high-importance
 * channel and with its own setting, plus an in-app popup (see [criticalPopups]) at
 * [CRITICAL_BATTERY_THRESHOLD]. Going flat can ruin those cells, so unlike the low one this does
 * fire on a topic's first reading.
 */
class LowBatteryAlertManager(
    private val context: Context,
    private val configRepository: ConfigRepository,
    private val connectionManager: MqttConnectionManager
) {
    private val stateRepository = BatteryAlertStateRepository(context)
    private var savedState = BatteryAlertState()

    // Battery % value that triggered the last notification for each topic ("brokerId|topic") -
    // present only while that topic is currently considered low. Re-notifying requires the
    // reading to have moved (either direction - a partial recharge is as worth a fresh mention as
    // a further drop) by at least LOW_BATTERY_STEP from this value, not just any change at all.
    private val lastNotifiedValue = mutableMapOf<String, Double>()

    // Topics whose first reading has already been used to seed lastNotifiedValue - see the class doc.
    private val seen = mutableSetOf<String>()

    // Same as lastNotifiedValue, for topics currently at the critical level.
    private val lastCriticalValue = mutableMapOf<String, Double>()

    private class Dismissal(val battery: Double, val atMillis: Long)

    // Guards dismissals and _criticalPopups, which the UI thread changes too.
    private val popupLock = Any()
    private val dismissals = mutableMapOf<String, Dismissal>()
    private val _criticalPopups = MutableStateFlow<List<CriticalBattery>>(emptyList())

    /** Devices the app should currently be showing a critical battery popup for. */
    val criticalPopups: StateFlow<List<CriticalBattery>> = _criticalPopups

    /**
     * Hides [popup] until its reading falls by another [LOW_BATTERY_STEP], [POPUP_REPEAT_MILLIS]
     * passes, or the app restarts - whichever comes first.
     */
    fun dismissCriticalPopup(popup: CriticalBattery) = synchronized(popupLock) {
        dismissals[popup.key] = Dismissal(popup.battery, System.currentTimeMillis())
        _criticalPopups.value = _criticalPopups.value.filter { it.key != popup.key }
    }

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.Default) {
            restoreState()
            // Config too, not just payloads, so changing a cluster's battery type re-judges its
            // current reading straight away rather than on that device's next message.
            // Nothing until it's loaded, as every cluster would read as STANDARD before then.
            combine(
                connectionManager.latestPayloads, configRepository.config, configRepository.isLoaded
            ) { payloads, _, loaded -> payloads.takeIf { loaded } }
                .collect { payloads -> if (payloads != null) checkBatteryLevels(payloads) }
        }
    }

    /** Same rationale as SmokeAlertManager.triggerTestAlert - verifies the notification for real. */
    fun triggerTestAlert() {
        notifyLowBattery(TEST_ALERT_KEY, context.getString(R.string.battery_test_device), isTest = true)
    }

    /** Same as [triggerTestAlert], for the critical alert rechargeable alkaline batteries get. */
    fun triggerCriticalTestAlert() {
        createChannelsIfNeeded()
        postCritical(
            TEST_ALERT_KEY, context.getString(R.string.notif_test_title), context.getString(R.string.battery_critical_text)
        )
    }

    private fun restoreState() {
        savedState = stateRepository.load()
        seen += savedState.seen
        lastNotifiedValue += savedState.low
        lastCriticalValue += savedState.critical
    }

    private fun persistStateIfChanged() {
        val state = BatteryAlertState(seen.toSet(), lastNotifiedValue.toMap(), lastCriticalValue.toMap())
        if (state == savedState) return
        savedState = state
        stateRepository.save(state)
    }

    private fun checkBatteryLevels(payloads: Map<String, String>) {
        val config = configRepository.config.value
        val alkalineKeys = mutableSetOf<String>()
        payloads.forEach { [compositeKey, payload] ->
            val battery = JsonPath.extract(payload, "battery")?.toDoubleOrNull()
            // Explicit null check kept so battery smart-casts to non-null below.
            val batteryType = batteryTypeFor(compositeKey)
            val isLow = battery != null && isLowBattery(battery, batteryType)

            // Rechargeable alkaline has its own switch, covering its low and critical alerts alike.
            val isAlkaline = batteryType == BatteryType.RECHARGEABLE_ALKALINE
            val alertsEnabled = if (isAlkaline) config.alkalineBatteryAlertsEnabled else config.lowBatteryAlertsEnabled
            val alertsAsAlkaline = isAlkaline && alertsEnabled
            if (battery != null && alertsAsAlkaline) alkalineKeys += compositeKey
            if (battery != null && alertsAsAlkaline && isStillCritical(compositeKey, battery)) {
                // Tracked as low too, so recovering to merely low carries on from here.
                seen.add(compositeKey)
                lastNotifiedValue[compositeKey] = battery
                val lastCritical = lastCriticalValue[compositeKey]
                if (lastCritical == null || kotlin.math.abs(battery - lastCritical) >= LOW_BATTERY_STEP) {
                    lastCriticalValue[compositeKey] = battery
                    // The critical notification replaces the low one rather than joining it.
                    cancelLowBatteryNotification(compositeKey)
                    notifyCriticalBattery(compositeKey, deviceNameFor(compositeKey), battery)
                }
                return@forEach
            }
            if (lastCriticalValue.remove(compositeKey) != null) {
                cancelLowBatteryNotification(criticalKey(compositeKey))
            }

            // First battery reading ever from this topic - resync silently (see class doc).
            if (battery != null && seen.add(compositeKey)) {
                if (isLow) lastNotifiedValue[compositeKey] = battery
                return@forEach
            }

            val wasLow = compositeKey in lastNotifiedValue
            if (isLow) {
                // battery is guaranteed non-null here (isLow's own condition required it) - the
                // compiler doesn't carry that smart-cast through from the separate isLow boolean
                // above, hence the explicit re-assertion rather than a risk of ever actually
                // hitting a null here.
                val currentValue = battery
                val movedEnoughToRenotify = wasLow &&
                    kotlin.math.abs(currentValue - lastNotifiedValue.getValue(compositeKey)) >= LOW_BATTERY_STEP
                Log.d("Z2mDash", "LowBattery: $compositeKey battery=$currentValue wasLow=$wasLow " +
                    "lastNotified=${lastNotifiedValue[compositeKey]} movedEnough=$movedEnoughToRenotify")
                if (!wasLow || movedEnoughToRenotify) {
                    lastNotifiedValue[compositeKey] = currentValue
                    // Checked here, not at the top of checkBatteryLevels, so lastNotifiedValue
                    // stays accurate even while alerts are disabled - re-enabling shouldn't
                    // re-fire for a low reading that was already active/already notified.
                    if (alertsEnabled) {
                        notifyLowBattery(compositeKey, deviceNameFor(compositeKey), currentValue)
                    }
                }
            } else if (wasLow) {
                Log.d("Z2mDash", "LowBattery: $compositeKey cleared (battery=$battery)")
                lastNotifiedValue.remove(compositeKey)
                cancelLowBatteryNotification(compositeKey)
            }
        }
        connectionManager.watchRetain("alkaline", alkalineKeys)
        updateCriticalPopups(payloads)
        persistStateIfChanged()
    }

    /**
     * Whether a rechargeable alkaline [battery] is critical, or was and hasn't yet recovered by [LOW_BATTERY_STEP] - so a
     * reading wobbling around the threshold doesn't alert over and over.
     */
    private fun isStillCritical(compositeKey: String, battery: Double): Boolean =
        battery <= CRITICAL_BATTERY_THRESHOLD ||
            (compositeKey in lastCriticalValue && battery < CRITICAL_BATTERY_THRESHOLD + LOW_BATTERY_STEP)

    private fun updateCriticalPopups(payloads: Map<String, String>) = synchronized(popupLock) {
        dismissals.keys.retainAll(lastCriticalValue.keys)
        val now = System.currentTimeMillis()
        _criticalPopups.value = lastCriticalValue.keys.mapNotNull { key ->
            val battery = payloads[key]?.let { JsonPath.extract(it, "battery") }?.toDoubleOrNull()
                ?: return@mapNotNull null
            val dismissal = dismissals[key]
            val dismissed = dismissal != null && dismissal.battery - battery < LOW_BATTERY_STEP &&
                now - dismissal.atMillis < POPUP_REPEAT_MILLIS
            if (dismissed) null else CriticalBattery(key, deviceNameFor(key), battery)
        }
    }

    /**
     * Prefers the cluster name of a dashboard panel sharing this topic (falling back to the
     * panel's own label if it has no cluster), or the topic's own last path segment (effectively
     * the Zigbee friendly name) if no dashboard panel is configured for it at all.
     *
     * Matches with the "/app" suffix stripped from both sides before comparing, not an exact
     * string match - "battery" is reported on a device's own raw sensor topic, but that topic
     * might only appear on the dashboard as a panel's "<topic>/app" companion (e.g. an editable
     * moisture min/max threshold, whose own topic *is* the "/app" address - see
     * SensorDiscovery.buildAppConfigPayload's own doc), or vice versa after the cluster's topic
     * was changed (see ConfigRepository.retopicCluster). An exact match still wins first, so this
     * only ever widens which panel gets matched, never narrows it.
     */
    private fun deviceNameFor(compositeKey: String): String {
        val topic = compositeKey.substringAfter('|')
        val config = configRepository.config.value
        val matchingPanel = config.panelForTopicKey(compositeKey)
        val clusterName = matchingPanel?.let { config.clusterNameOf(it) }
        val resolved = clusterName?.takeIf { it.isNotBlank() }
            ?: matchingPanel?.label?.takeIf { it.isNotBlank() }
            ?: topic.substringAfterLast("/")
        Log.d("Z2mDash", "LowBattery.deviceNameFor: topic=$topic matchedPanelTopic=${matchingPanel?.let { readingTopicOf(it) }} " +
            "clusterName=$clusterName label=${matchingPanel?.label} resolved=$resolved")
        return resolved
    }

    /** Battery type of the cluster deviceNameFor would name - STANDARD if it's not on the dashboard. */
    private fun batteryTypeFor(compositeKey: String): BatteryType =
        configRepository.config.value.run { panelForTopicKey(compositeKey)?.let { clusterOf(it) }?.batteryType }
            ?: BatteryType.STANDARD

    private fun notifyLowBattery(
        compositeKey: String,
        deviceName: String,
        batteryValue: Double? = null,
        isTest: Boolean = false
    ) {
        createChannelsIfNeeded()

        val percent = batteryValue?.toInt()
        val title = when {
            isTest -> context.getString(R.string.notif_test_title)
            percent != null -> context.getString(R.string.battery_notif_title_percent, deviceName, percent)
            else -> context.getString(R.string.battery_notif_title, deviceName)
        }
        val text = if (isTest) {
            context.getString(R.string.battery_notif_test_text)
        } else if (percent != null) {
            context.getString(R.string.battery_notif_text_percent, percent, context.getString(R.string.app_name))
        } else {
            context.getString(R.string.battery_notif_text, context.getString(R.string.app_name))
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
        post(compositeKey, builder)
    }

    private fun notifyCriticalBattery(compositeKey: String, deviceName: String, battery: Double) {
        createChannelsIfNeeded()
        postCritical(
            compositeKey,
            context.getString(R.string.battery_critical_title, deviceName, battery.toInt()),
            context.getString(R.string.battery_critical_text)
        )
    }

    private fun postCritical(compositeKey: String, title: String, text: String) {
        val builder = NotificationCompat.Builder(context, CRITICAL_CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(android.R.drawable.stat_sys_warning)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
        post(criticalKey(compositeKey), builder)
    }

    private fun criticalKey(compositeKey: String) = "$compositeKey|battery_critical"

    /** Posts [builder] as the notification for [key], opening the app when tapped. */
    private fun post(key: String, builder: NotificationCompat.Builder) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val pendingIntent = PendingIntent.getActivity(
            context, key.hashCode(), launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = builder.setContentIntent(pendingIntent).setAutoCancel(true).build()

        val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        try {
            NotificationManagerCompat.from(context).notify(key.hashCode(), notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check above and this call - safe to ignore.
        }
    }

    private fun cancelLowBatteryNotification(key: String) {
        NotificationManagerCompat.from(context).cancel(key.hashCode())
    }

    private fun createChannelsIfNeeded() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID, context.getString(R.string.battery_channel), NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.battery_channel_desc)
        }
        val criticalChannel = NotificationChannel(
            CRITICAL_CHANNEL_ID, context.getString(R.string.battery_critical_channel), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.battery_critical_text)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
        manager.createNotificationChannel(criticalChannel)
    }

    companion object {
        private const val CHANNEL_ID = "low_battery_alert"
        private const val CRITICAL_CHANNEL_ID = "critical_battery_alert"
        private const val TEST_ALERT_KEY = "test|Z2mDash low battery test"
        private const val LOW_BATTERY_THRESHOLD = 20.0
        private const val NIMH_LOW_BATTERY_THRESHOLD = 5.0
        private const val CRITICAL_BATTERY_THRESHOLD = 10.0
        private const val LOW_BATTERY_STEP = 5.0
        // How long a dismissed critical popup stays away while the battery is still critical.
        private const val POPUP_REPEAT_MILLIS = 12 * 60 * 60 * 1000L

        /**
         * The one definition of "low battery" - shared with the Home screen's low-battery filter
         * FAB and cluster outline, so what's flagged on screen always matches what notifies.
         * 0 is never low (see this class's own doc: mains-powered devices report a fixed 0), except
         * for rechargeable alkaline, where the user has said there's a real battery to go flat.
         */
        fun isLowBattery(battery: Double?, batteryType: BatteryType = BatteryType.STANDARD): Boolean {
            if (battery == null) return false
            return when (batteryType) {
                BatteryType.STANDARD -> battery > 0.0 && battery <= LOW_BATTERY_THRESHOLD
                BatteryType.NIMH -> battery > 0.0 && battery < NIMH_LOW_BATTERY_THRESHOLD
                BatteryType.RECHARGEABLE_ALKALINE -> battery <= LOW_BATTERY_THRESHOLD
            }
        }
    }
}
