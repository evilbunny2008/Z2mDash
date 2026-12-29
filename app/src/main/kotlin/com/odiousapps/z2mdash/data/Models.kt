package com.odiousapps.z2mdash.data

import kotlinx.serialization.Serializable

@Serializable
enum class MqttProtocol { TCP, SSL, WS, WSS }

@Serializable
data class Broker(
    val id: String,
    val name: String,
    val host: String,
    val protocol: MqttProtocol = MqttProtocol.TCP,
    val port: Int = 1883,
    val authEnabled: Boolean = false,
    val username: String = "",
    val password: String = "",
    val selfSignedCert: Boolean = false,
    // Raw certificate bytes (PEM or DER), Base64-encoded to round-trip through plain JSON.
    val selfSignedCertBase64: String? = null,
    val webSocketPath: String = "/mqtt",
    val clientId: String = "android_dashboard_${(10000..99999).random()}",
    val cleanSession: Boolean = false,
    val keepAliveSeconds: Int = 60,
    val connectionTimeoutSeconds: Int = 30,
    val autoConnect: Boolean = true,
    val showReconnectionStatus: Boolean = true,
    // Scopes the app's automatic "#" discovery/watch subscription to "<baseTopic>/#" instead of
    // the entire broker, since most people only want their Zigbee2MQTT namespace.
    val baseTopic: String = "zigbee2mqtt",
    // When on, a newly-seen "<topic>/app" on this broker is auto-configured immediately
    // (DeviceAutoConfigManager) instead of prompting via the Home screen banner. Off by default
    // so an unfamiliar broker's traffic doesn't populate the dashboard unasked. Settable via a
    // credential import's "AutoAccept" field - see CredentialImportDialog.
    val autoAcceptDiscoveredDevices: Boolean = false,
    // Friendly name last used for the "Permit Join" toggle's optional "device" field (see
    // HomeScreen's Permit Join dialog), keyed by (normalised) base topic - blank permits joining
    // via every router and the coordinator at once for that topic. Remembered per broker+topic
    // purely for convenience, since a broker watching more than one Zigbee2MQTT namespace has an
    // entirely separate set of routers per namespace.
    val permitJoinDevices: Map<String, String> = emptyMap()
)

// New entries only ever get appended - stored panels reference these by name (see PanelStore/
// Backup), so reordering or renaming an existing entry would silently break saved configs.
@Serializable
enum class TileIcon {
    HUMIDITY, MOISTURE, TEMPERATURE, SIGNAL, POWER, GAUGE, BATTERY, LIGHT, PRESENCE,
    CONTACT, LOCK, WATER_LEAK, SMOKE, GAS, VIBRATION, AIR_QUALITY, SIREN, WARNING,
    BUTTON, OUTLET, ENERGY, COLOR, COVER, CLIMATE, FAN, ROUTER, VALVE, DOORBELL, TAP, COUNTDOWN, SEEDLING, TANK,
    // Draws as a barometer dial rather than a plain glyph - see SensorTile's BarometerDial.
    BAROMETER,
    // Draws as a compass with an arrow at the reported bearing - see SensorTile's WindVaneDial.
    WIND_VANE,
    RAIN
}

@Serializable
sealed class Panel {
    abstract val id: String
    abstract val label: String
    abstract val brokerId: String
    // Optional. Panels sharing the same non-blank clusterId within a group render together in
    // one bordered card named underneath (the PanelCluster's own name, looked up via the owning
    // PanelGroup.clusters) - e.g. all tiles for one physical sensor device. Blank = standalone.
    // An id rather than the display name itself, so two clusters can share a name without
    // silently merging, and a rename is a single edit rather than a rewrite of every member panel.
    abstract val clusterId: String
    // Left-to-right/top-to-bottom position within a group (lower sorts first). Unordered
    // panels/clusters default to Int.MAX_VALUE, falling in after anything explicitly ordered.
    abstract val displayOrder: Int

    @Serializable
    @Suppress("unused", "RedundantSuppression")
    data class Sensor(
        override val id: String,
        override val label: String,
        override val brokerId: String,
        val topic: String,
        // Dot path into a JSON payload, e.g. "temperature" or "state.battery". Blank displays
        // the raw payload as-is.
        val jsonPath: String = "",
        val unit: String = "",
        val icon: TileIcon = TileIcon.GAUGE,
        val decimals: Int = 0,
        // Optional companion topic publishing the ideal range (retained) - tile flashes red
        // below min / green within / blue above max. Defaults to {"min":x,"max":y};
        // idealMinPath/idealMaxPath let it point at differently-named sibling fields instead.
        val idealRangeTopic: String = "",
        val idealMinPath: String = "min",
        val idealMaxPath: String = "max",
        // When true, this tile's value isn't a live hardware reading but a fixed preference an
        // automation script published (e.g. a soil moisture min/max threshold) - tapping it opens
        // a number entry that republishes the new value, retained, to this same topic/jsonPath.
        // Off by default: flipping it on for a genuine sensor reading would just get overwritten
        // by the next real update, so it's an opt-in per panel via AddPanelScreen.
        val editable: Boolean = false,
        // When set, this tile is a water tank's estimated volume rather than its raw reading: the
        // value at topic/jsonPath is taken as a fill percentage and shown as that share of this
        // full capacity (in the tile's own unit, normally litres). Typically a companion to a
        // plain percentage tile reading the same field - see HomeScreen's tank capacity dialog.
        // Shared via the "/app" payload's "panel_tank_capacities".
        val tankCapacity: Double? = null,
        override val clusterId: String = "",
        override val displayOrder: Int = Int.MAX_VALUE
    ) : Panel()

    @Serializable
    @Suppress("unused", "RedundantSuppression")
    data class Toggle(
        override val id: String,
        override val label: String,
        override val brokerId: String,
        val commandTopic: String,
        val onPayload: String = "ON",
        val offPayload: String = "OFF",
        // Optional feedback topic/path so the switch reflects the device's real state
        // rather than only the last command sent.
        val stateTopic: String = "",
        val stateJsonPath: String = "",
        val icon: TileIcon = TileIcon.POWER,
        override val clusterId: String = "",
        override val displayOrder: Int = Int.MAX_VALUE
    ) : Panel()

    // A momentary action with no on/off state, e.g. "Stop" on a blind motor - unlike Toggle,
    // tapping it just sends payload to commandTopic every time.
    @Serializable
    @Suppress("unused", "RedundantSuppression")
    data class Button(
        override val id: String,
        override val label: String,
        override val brokerId: String,
        val commandTopic: String,
        val payload: String = "",
        val icon: TileIcon = TileIcon.POWER,
        override val clusterId: String = "",
        override val displayOrder: Int = Int.MAX_VALUE
    ) : Panel()
}

/**
 * A named card of panels within a group. Panels join one by its [id] (Panel.clusterId), never by
 * [name] - see Panel.clusterId's own doc. Shared with other phones via the device's "/app"
 * payload ("cluster_id"/"panel_cluster_ids"/controls[].cluster_id), so the same physical cluster
 * keeps one id everywhere.
 */
@Serializable
data class PanelCluster(
    val id: String,
    val name: String,
    // Shared via the "/app" payload's device-level "battery_type" for auto-configured clusters
    // (see SensorDiscovery.DeviceAppConfig.batteryType); local only for manually-added ones.
    val batteryType: BatteryType = BatteryType.STANDARD
)

/**
 * What a cluster's device runs on, deciding where LowBatteryAlertManager.isLowBattery draws the
 * line. Zigbee firmware maps battery voltage to a percentage assuming alkaline cells; NiMH sits
 * flat around 1.2V for most of its life, which that mapping reads as ~20% even when nearly full,
 * then falls off sharply right at the end - so it only gets flagged much lower down. Rechargeable
 * alkaline cells do match that mapping, but can be ruined for good by running flat, so they get a
 * second, critical warning on top of the standard low one.
 */
@Serializable
enum class BatteryType { STANDARD, NIMH, RECHARGEABLE_ALKALINE }

/**
 * A temperature sensor's own alert limits (see TemperatureAlertManager), in the sensor's own
 * units: [high] notifies on rising to it, [low] on dropping to it. Independent crossings rather
 * than a range, so [low] may sit above [high] (e.g. rising to 23, dropping to 26). Null switches
 * that side off, so e.g. the overnight drop alert can be dropped for winter without losing the
 * rising one.
 */
@Serializable
data class TemperatureAlertLimits(
    val low: Double? = null,
    val high: Double? = null
)

@Serializable
data class PanelGroup(
    val id: String,
    val name: String,
    val panels: List<Panel> = emptyList(),
    // Every cluster any of [panels] belongs to, kept sorted in display order (lowest member
    // displayOrder first) by ConfigRepository's own normalisation after every update - so a
    // backup's clusters list reads in the same order the dashboard shows them.
    val clusters: List<PanelCluster> = emptyList(),
    val collapsed: Boolean = false
)

/** Display name of [clusterId] within this group, or "" for a standalone panel / unknown id. */
fun PanelGroup.clusterName(clusterId: String): String =
    if (clusterId.isBlank()) "" else clusters.find { it.id == clusterId }?.name.orEmpty()

/** Display name of the cluster [panel] belongs to, searched across every group - "" if standalone. */
fun AppConfig.clusterNameOf(panel: Panel): String = clusterOf(panel)?.name.orEmpty()

/** The cluster [panel] belongs to, searched across every group - null if standalone. */
fun AppConfig.clusterOf(panel: Panel): PanelCluster? {
    if (panel.clusterId.isBlank()) return null
    return groups.firstNotNullOfOrNull { g -> g.clusters.find { it.id == panel.clusterId } }
}

/** Battery type of [clusterId] within this group - STANDARD for a standalone panel / unknown id. */
fun PanelGroup.batteryTypeOf(clusterId: String): BatteryType =
    if (clusterId.isBlank()) BatteryType.STANDARD
    else clusters.find { it.id == clusterId }?.batteryType ?: BatteryType.STANDARD

/**
 * The key a group's dashboard layout buckets this panel under: its clusterId, or a per-panel
 * "__single__<id>" so each standalone panel gets its own one-tile bucket.
 */
val Panel.clusterKey: String get() = clusterId.ifBlank { "__single__$id" }

/**
 * What a panel actually shows, independent of its id: broker plus field/command topic. Two
 * panels with the same source key display exactly the same data - see
 * ConfigRepository.applyDeviceAutoConfig's duplicate replacement.
 */
val Panel.sourceKey: String
    get() = when (this) {
        // A tank volume tile reads the same field as its percentage tile, yet shows different data.
        is Panel.Sensor -> "$brokerId|sensor|$topic|$jsonPath" + if (tankCapacity != null) "|volume" else ""
        is Panel.Toggle -> "$brokerId|toggle|$commandTopic|$stateJsonPath"
        is Panel.Button -> "$brokerId|button|$commandTopic"
    }

fun Panel.withClusterId(clusterId: String): Panel = when (this) {
    is Panel.Sensor -> copy(clusterId = clusterId)
    is Panel.Toggle -> copy(clusterId = clusterId)
    is Panel.Button -> copy(clusterId = clusterId)
}

fun Panel.withDisplayOrder(displayOrder: Int): Panel = when (this) {
    is Panel.Sensor -> copy(displayOrder = displayOrder)
    is Panel.Toggle -> copy(displayOrder = displayOrder)
    is Panel.Button -> copy(displayOrder = displayOrder)
}

fun Panel.withId(id: String): Panel = when (this) {
    is Panel.Sensor -> copy(id = id)
    is Panel.Toggle -> copy(id = id)
    is Panel.Button -> copy(id = id)
}

/**
 * Group/cluster/panel ids. Brand-new ones are random UUIDs. Ids for things that predate ids
 * (an old config.json/backup being migrated, or a hand-written "/app" payload that doesn't carry
 * one yet) are instead derived deterministically from the names that used to identify them - so
 * every phone sharing a broker independently arrives at the SAME id for the same legacy
 * group/cluster/panel, with no coordination needed, and two phones racing to stamp ids into the
 * same legacy payload write identical values rather than fighting over them.
 */
object StableIds {
    fun newId(): String = java.util.UUID.randomUUID().toString()

    private fun derived(seed: String): String =
        java.util.UUID.nameUUIDFromBytes(seed.toByteArray(Charsets.UTF_8)).toString()

    // Group names have always matched case-insensitively (see the old resolveOrCreateGroup), so
    // the derivation is too.
    fun legacyGroupId(groupName: String): String = derived("z2mdash-group:${groupName.trim().lowercase()}")

    // Cluster names have always matched exactly, and only within one group.
    fun legacyClusterId(groupName: String, clusterName: String): String =
        derived("z2mdash-cluster:${groupName.trim().lowercase()}/$clusterName")

    // [identityKey] is DeviceAutoConfigManager's own per-device panel identity (field/command
    // topic plus occurrence), scoped by the device's "/app" topic.
    fun legacyPanelId(appConfigTopic: String, identityKey: String): String =
        derived("z2mdash-panel:$appConfigTopic|$identityKey")
}

/**
 * Tracks a device configured via its own "<topic>/app" payload, so the app can keep watching
 * that topic and regenerate panels if the device republishes a changed config.
 */
@Serializable
data class AutoConfiguredDevice(
    val brokerId: String,
    val sensorTopic: String,
    val appConfigTopic: String,
    // Raw payload last applied - compared against the live value to detect changes.
    val lastAppliedPayload: String,
    // IDs of the panels this device currently owns, so a reconfigure can cleanly remove the
    // old set before adding the new one.
    val createdPanelIds: List<String> = emptyList(),
    // Highest "order_version" (publish-time epoch-millis) adopted for this device's
    // group_order/panel_order - lets phones sharing a broker do last-writer-wins on
    // drag-reorder: an incoming payload's order is only adopted when its order_version is
    // strictly newer, so a stale retained redelivery can't undo a more recent reorder.
    // Defaults to 0 so any versioned payload is adopted the first time a phone sees it.
    val lastKnownOrderVersion: Long = 0L,
    // Last-adopted "dashboard_order" (see SensorDiscovery.DeviceAppConfig.dashboardOrder) for
    // this device's own top-level dashboard group - gated by lastKnownOrderVersion the same way,
    // so it only changes on a genuinely newer payload, never a stale retained redelivery. Kept
    // here (rather than re-parsed from lastAppliedPayload on demand) so
    // ConfigRepository.resyncDashboardGroupOrder can resort every dashboard group from these
    // already-vetted per-device values, converging to the same result regardless of the order
    // devices/payloads happen to arrive in - notably right after wiping app data, when a flood of
    // retained "/app" messages can arrive in any order. Null until a payload with one is adopted.
    val lastKnownDashboardOrder: Int? = null
)

/**
 * A "<topic>/app" seen for the first time (parses successfully, not already autoconfigured or
 * dismissed) - waiting on the user to accept or ignore it via a Home screen banner/notification.
 */
@Serializable
data class PendingAutoConfigDevice(
    val brokerId: String,
    val sensorTopic: String,
    val appConfigTopic: String,
    val deviceName: String
)

@Serializable
data class AppConfig(
    val brokers: List<Broker> = emptyList(),
    val groups: List<PanelGroup> = emptyList(),
    // Off by default: since payloads are retained, the broker delivers current state on connect
    // regardless of background running, so a persistent foreground connection is opt-in, not
    // required for correct data.
    val backgroundWorkEnabled: Boolean = false,
    // While backgroundWorkEnabled is off, checks temperature limits and batteries roughly every
    // 15 minutes against each sensor's retained reading (see TemperatureCheckWorker). On by
    // default, since it's only ever scheduled while a tile actually has limits set or a cluster is
    // set to rechargeable alkaline.
    val periodicChecksEnabled: Boolean = true,
    val autoConfiguredDevices: List<AutoConfiguredDevice> = emptyList(),
    val pendingAutoConfigDevices: List<PendingAutoConfigDevice> = emptyList(),
    // "brokerId|appConfigTopic" keys the user has dismissed, so a declined device isn't
    // re-prompted on every scan.
    val ignoredAppConfigTopics: List<String> = emptyList(),
    // "brokerId|topic" keys whose "retain is off" warning (see MqttConnectionManager.watchRetain)
    // the user chose not to see again.
    val dismissedRetainWarnings: List<String> = emptyList(),
    // Watches every incoming payload, any topic, for a JSON "smoke": true field - not scoped to
    // a configured panel, so nothing is missed just because a detector wasn't added. On by default.
    val smokeAlertsEnabled: Boolean = true,
    val smokeAlertSoundEnabled: Boolean = true,
    // Vibrates and plays a short chime when a moisture sensor's value rises up through the
    // middle of its configured ideal range (see Panel.Sensor.idealRangeTopic) - lets you tell
    // when a plant's had enough water without having to watch the screen the whole time. Only
    // fires while the reading is actually increasing, not just sitting above the midpoint,
    // and only once per rise (see WateringAlertManager). On by default.
    val wateringAlertsEnabled: Boolean = true,
    // Notifies when any incoming payload's "battery" field drops into the low range (see
    // LowBatteryAlertManager) - same "watches every payload, unscoped to a configured panel"
    // approach as smokeAlertsEnabled. On by default.
    val lowBatteryAlertsEnabled: Boolean = true,
    // Every battery alert for clusters set to rechargeable alkaline (see BatteryType) - the usual
    // low warning, then the critical notification and in-app popup. Takes the place of
    // lowBatteryAlertsEnabled for those clusters, which covers all the others. On by default; does
    // nothing until a cluster is set to that type.
    val alkalineBatteryAlertsEnabled: Boolean = true,
    // Notifies when a temperature sensor rises to its own high limit or drops to its own low
    // limit (see TemperatureAlertManager) - e.g. a sensor sitting in a window, so it can be shut
    // before the room heats up, or overnight once it gets too cold. On by default; does nothing
    // until a tile actually has limits set in temperatureAlertLimits.
    val temperatureAlertsEnabled: Boolean = true,
    // Keyed by Panel.id rather than stored on Panel.Sensor itself - an auto-configured device's
    // panels are rebuilt from its "/app" payload on every reconcile (see
    // ConfigRepository.applyDeviceAutoConfig), which would silently drop any field the payload
    // doesn't carry, whereas the ids themselves stay stable across reconciles. Local to this
    // phone, not shared via "/app", so each phone sharing a broker chooses for itself whether
    // (and when) to be woken by a window.
    val temperatureAlertLimits: Map<String, TemperatureAlertLimits> = emptyMap(),
    // Whether the one-time decimals migration (see ConfigRepository.load) has already run -
    // without this flag it would re-apply every launch and overwrite a deliberate later choice.
    val decimalsMigrationApplied: Boolean = false,
    // Remembered so the export password dialog is pre-filled next time. Stored in plaintext,
    // same as broker passwords elsewhere in this config file.
    val rememberedExportPassword: String? = null,
    // On by default since every export includes broker passwords; remembered if turned off.
    val exportEncryptionEnabled: Boolean = true,
    // Red/blue flash on a sensor tile outside its ideal range. Does NOT control the cluster
    // card's stale-data indicator (that blink wasn't noticeable enough to be worth it, and is
    // now always static). Off by default - an out-of-range tile still shows its warning colour,
    // just static rather than pulsing, unless turned on.
    val staleDataBlinkEnabled: Boolean = false,
    // Caps each tile's width on the Home screen; the smaller of this or the even-fill-at-3-per-row
    // width is used. 110 was this app's original hardcoded constant, kept as the default.
    val tileWidthDp: Int = 110,
    // How long the "Tile moved" / "Cluster moved" / "Group moved" undo snackbar stays on screen
    // after a drag-reorder, in seconds - long enough to catch an accidental drag without lingering
    // forever. 0 disables the undo snackbar entirely.
    val undoToastSeconds: Int = 30,
    // Locks the Home screen layout: when on, long-press-dragging a tile, cluster, or group does
    // nothing, so an accidental drag can't rearrange the dashboard. On by default - unlock in
    // Settings to rearrange.
    val layoutLocked: Boolean = true
)
