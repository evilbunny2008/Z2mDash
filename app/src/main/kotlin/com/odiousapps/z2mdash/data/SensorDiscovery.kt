package com.odiousapps.z2mdash.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Turns a raw bag of "topic -> last payload" (from subscribing a broker to "#") into candidate
 * sensors: topics whose payload is a JSON object with at least one numeric field. Commands,
 * availability pings, and bridge chatter are excluded automatically since they won't parse into
 * numeric fields - no allow/deny list needed.
 */
object SensorDiscovery {

    // [sampleValue] is null for a field only known from the device's "bridge/devices" exposes -
    // it hasn't published a reading since this phone started listening.
    data class DiscoveredField(val key: String, val sampleValue: Double?)

    data class DiscoveredSensor(
        val topic: String,
        val fields: List<DiscoveredField>,
        // Present when "<topic>/ideal" also exists among the observed topics.
        val idealRangeTopic: String?,
        // Present when "<topic>/app" also exists among the observed topics -
        // a device-published dashboard config (name, field list, thresholds).
        val appConfigTopic: String?
    )

    /**
     * A device-published dashboard config, e.g.
     * {"name":"Alpinia - 01","moisture_min":60,"moisture_max":75,
     *  "panels":["linkquality","humidity","temperature","soil_moisture"]}
     *
     * [rangePairs] maps a base concept (e.g. "moisture") to its (minKey, maxKey) pair, found
     * generically from any two "<base>_min"/"<base>_max" fields - not hardcoded to "moisture".
     */
    data class DeviceAppConfig(
        val name: String,
        // Optional. When set, panels go into a dashboard group with this name (created if
        // needed), bypassing the UI-picked group - the device fully self-configures.
        val group: String?,
        // Optional "group_id" - the id of [group]. When present it's what decides the target
        // group (see ConfigRepository.resolveOrCreateGroup); [group] is then display-only.
        val groupId: String? = null,
        // Optional "cluster_id" - the id of the device's own default cluster (named [name]), used
        // by every field/control without a cluster override of its own.
        val clusterId: String? = null,
        // Optional. This device's cluster/panel position within [group] (lower sorts first).
        val groupOrder: Int?,
        // Optional. [group]'s own position among every top-level dashboard group (lower sorts
        // first) - distinct from groupOrder, which only ranks clusters within one group. Lets
        // phones sharing a broker stay in sync on the order groups themselves appear in, the same
        // way groupOrder/panel_order sync cluster/panel order - see
        // AutoConfigPush.pushDashboardGroupOrderUpdates and DeviceAutoConfigManager's use of it.
        val dashboardOrder: Int?,
        val panelFields: List<String>,
        // Optional, parallel to panelFields - custom label per field, else suggestedLabel().
        val labels: List<String>,
        val rangePairs: Map<String, Pair<String, String>>,
        // Optional, parallel to panelFields - overrides which cluster the field renders in
        // instead of [name]. Blank/missing falls back to [name].
        val panelClusters: List<String> = emptyList(),
        // Optional, parallel to panelFields - the id of a field's own overriding cluster. Blank/
        // missing falls back to the cluster named by panelClusters (or [clusterId]).
        val panelClusterIds: List<String> = emptyList(),
        // Optional, parallel to panelFields - each field's own panel id, so every phone sharing
        // the broker gives the same tile the same id.
        val panelIds: List<String> = emptyList(),
        // Optional, parallel to panelFields - position within its cluster (lower sorts first),
        // else falls back to [groupOrder] then declaration order.
        val panelOrders: List<Int?> = emptyList(),
        // Optional, parallel to panelFields - decimal places for the displayed value, else
        // Panel.Sensor's default (1).
        val panelDecimals: List<Int?> = emptyList(),
        // Optional, parallel to panelFields - a tank volume tile's full capacity (see
        // Panel.Sensor.tankCapacity), null/missing for an ordinary reading.
        val panelTankCapacities: List<Double?> = emptyList(),
        // Optional, parallel to panelFields - unit override, else suggestedUnit(field).
        val panelUnits: List<String> = emptyList(),
        // Optional, parallel to panelFields - icon override (TileIcon name, case-insensitive),
        // else suggestedIcon(field).
        val panelIcons: List<String> = emptyList(),
        // Optional, parallel to panelFields - a field's own reading topic, overriding the default
        // derivation (this device's own sensorTopic, or its appConfigTopic when the field is found
        // there instead - see buildPanels). Blank/missing falls back to that default, so an older
        // payload with no "panel_topics" key at all (any device/automation predating this field)
        // behaves exactly as it always did. Exists so a Sensor panel's "Topic" field can be edited
        // on the Edit Panel screen and have that edit actually propagate to other phones sharing
        // the broker, the same as every other per-field override already does - without it, the
        // field simply had no representation in this payload to push an edit into at all.
        val panelTopics: List<String> = emptyList(),
        // Optional, parallel to panelFields - ideal-range topic/min-path/max-path overrides, each
        // taking priority over the auto-derived default (this device's own appConfigTopic, when a
        // matching "<x>_min"/"<x>_max" pair is found in rangePairs) independently of one another.
        val panelIdealTopics: List<String> = emptyList(),
        val panelIdealMinPaths: List<String> = emptyList(),
        val panelIdealMaxPaths: List<String> = emptyList(),
        // Optional. Toggle/command panels (blinds, plugs, etc.) declared alongside the sensors.
        val controls: List<ControlConfig> = emptyList(),
        // Optional epoch-millis stamp of when ordering was last set (written by the app on a
        // drag-reorder). Lets DeviceAutoConfigManager tell a genuinely newer order apart from a
        // stale retained redelivery when reconciling. Missing means "no order authority" -
        // the locally-applied order is left alone.
        val orderVersion: Long? = null,
        // Optional "battery_type" - "nimh" for a device running on rechargeable NiMH cells,
        // "rechargeable_alkaline" for rechargeable alkaline ones, else (missing, or anything
        // else) STANDARD. Device-level since the battery belongs to the
        // physical device; applied to every cluster this payload's panels land in, so phones
        // sharing the broker agree on where that cluster's low-battery line sits.
        val batteryType: BatteryType = BatteryType.STANDARD
    )

    /** One toggle-style control declared in a device's "/app" payload's "controls" array. */
    data class ControlConfig(
        val label: String,
        val commandTopic: String,
        val onPayload: String,
        val offPayload: String,
        val stateTopic: String?,
        val stateField: String?,
        // Optional. Overrides which cluster this control renders in (instead of the device's
        // name) - lets one physical device (e.g. a combo light/fan switch) span multiple clusters.
        val cluster: String? = null,
        // Optional. Position within its cluster, else falls back to group_order then declaration
        // order. The only way to interleave with sensor panels, which are otherwise always built first.
        val order: Int? = null,
        // True when the config omits "off_payload" entirely (a single-press button with no
        // on/off state, e.g. a blind motor's STOP) - built as Panel.Button instead of Panel.Toggle.
        val momentary: Boolean = false,
        // Optional. Overrides Panel.Toggle/Button's icon (TileIcon name, case-insensitive), else
        // the hardcoded TileIcon.POWER default - unlike a Sensor's icon, a control's icon has no
        // field name to derive a suggestion from.
        val icon: String? = null,
        // Optional "id" - this control's own panel id (see DeviceAppConfig.panelIds).
        val id: String? = null,
        // Optional "cluster_id" - the id of [cluster] (or of the device's default cluster).
        val clusterId: String? = null
    )

    // Structural topics, not sensor data - skipped even if they contain a stray number
    // (the numeric-field check below already excludes most of these anyway).
    private val ignoredSuffixes = listOf("/set", "/get", "/availability", "/ideal", "/app", "/config")
    private val ignoredSubstrings = listOf("/bridge/")

    /**
     * Every sensor-like topic on a broker, alphabetically. Built from two sources: state payloads
     * actually received, and each Zigbee2MQTT network's retained "bridge/devices" list. The latter
     * matters because Zigbee2MQTT doesn't retain device state by default, so a device that reports
     * rarely (e.g. a tank level sensor) would otherwise never show up until it next happened to
     * publish while this screen was open; its numeric exposes stand in for fields until then. The
     * device list also identifies leftover IEEE-address topics (cached from before a device was
     * renamed, or after it was removed) so they're hidden rather than listed alongside the real one.
     */
    fun discoverSensors(payloadsForBroker: Map<String, String>): List<DiscoveredSensor> {
        val allTopics = payloadsForBroker.keys
        val exposedFieldsByTopic = zigbeeDeviceFieldsOf(payloadsForBroker)
        val friendlyTopics = exposedFieldsByTopic.keys
        val listedBaseTopics = payloadsForBroker.keys
            .filter { it.endsWith(BRIDGE_DEVICES_SUFFIX) }
            .map { it.removeSuffix(BRIDGE_DEVICES_SUFFIX) }

        fun isStaleDeviceTopic(topic: String): Boolean = topic !in friendlyTopics && listedBaseTopics.any { base ->
            topic.startsWith("$base/") && IEEE_ADDRESS.matches(topic.removePrefix("$base/"))
        }

        fun sensorFor(topic: String, fields: List<DiscoveredField>) = DiscoveredSensor(
            topic, fields, "$topic/ideal".takeIf { it in allTopics }, "$topic/app".takeIf { it in allTopics }
        )

        val fromPayloads = payloadsForBroker.mapNotNull { [topic, payload] ->
            if (isIgnorable(topic) || isStaleDeviceTopic(topic)) return@mapNotNull null
            val fields = numericFieldsOf(payload)
            // Exposed fields the latest payload happened to leave out are still offered.
            val unseen = exposedFieldsByTopic[topic].orEmpty()
                .filter { key -> fields.none { it.key == key } }
                .map { DiscoveredField(it, null) }
            if (fields.isEmpty() && unseen.isEmpty()) return@mapNotNull null
            sensorFor(topic, fields + unseen)
        }
        val seenTopics = fromPayloads.map { it.topic }.toSet()
        val fromDeviceLists = exposedFieldsByTopic.mapNotNull { [topic, keys] ->
            if (topic in seenTopics || keys.isEmpty()) null else sensorFor(topic, keys.map { DiscoveredField(it, null) })
        }
        return (fromPayloads + fromDeviceLists).sortedWith(compareBy(NaturalOrder) { it.topic })
    }

    /**
     * Case-insensitive, with runs of digits compared by value - "Tank_2" before "Tank_10", which
     * plain string order puts the other way round.
     */
    private object NaturalOrder : Comparator<String> {
        private val chunk = Regex("\\d+|\\D+")

        override fun compare(a: String, b: String): Int {
            val aParts = chunk.findAll(a).map { it.value }.toList()
            val bParts = chunk.findAll(b).map { it.value }.toList()
            for (i in 0 until minOf(aParts.size, bParts.size)) {
                val x = aParts[i]
                val y = bParts[i]
                val result = if (x[0].isDigit() && y[0].isDigit()) {
                    // Compared as digit strings, not parsed numbers, so a long run can't overflow:
                    // strip leading zeros, then the longer run is the bigger number.
                    val xs = x.trimStart('0')
                    val ys = y.trimStart('0')
                    if (xs.length != ys.length) xs.length - ys.length else xs.compareTo(ys)
                } else {
                    x.compareTo(y, ignoreCase = true)
                }
                if (result != 0) return result
            }
            return aParts.size - bParts.size
        }
    }

    private const val BRIDGE_DEVICES_SUFFIX = "/bridge/devices"
    // Zigbee2MQTT's default friendly name for a device that's never been renamed.
    private val IEEE_ADDRESS = Regex("0x[0-9a-fA-F]{16}")

    /**
     * "<base>/<friendly name>" -> numeric state fields, for every non-coordinator, enabled device in
     * each "<base>/bridge/devices" list among [payloads]. A field counts when it's a numeric expose
     * Zigbee2MQTT publishes in state (access bit 1), found either at the top level or one level
     * down inside a specific type (light, climate, ...) - never inside a "composite", whose
     * property is a nested object rather than a top-level payload field.
     */
    private fun zigbeeDeviceFieldsOf(payloads: Map<String, String>): Map<String, List<String>> {
        val result = mutableMapOf<String, List<String>>()
        payloads.filterKeys { it.endsWith(BRIDGE_DEVICES_SUFFIX) }.forEach { [devicesTopic, payload] ->
            val base = devicesTopic.removeSuffix(BRIDGE_DEVICES_SUFFIX)
            val devices = try {
                Json.parseToJsonElement(payload) as? JsonArray
            } catch (_: Exception) {
                null
            } ?: return@forEach
            devices.forEach { element ->
                val device = element as? JsonObject ?: return@forEach
                if ((device["type"] as? JsonPrimitive)?.contentOrNull == "Coordinator") return@forEach
                if ((device["disabled"] as? JsonPrimitive)?.booleanOrNull == true) return@forEach
                val name = (device["friendly_name"] as? JsonPrimitive)?.contentOrNull ?: return@forEach
                val exposes = ((device["definition"] as? JsonObject)?.get("exposes") as? JsonArray).orEmpty()
                result["$base/$name"] = numericExposedProperties(exposes, depth = 0).distinct()
            }
        }
        return result
    }

    @Suppress("KotlinConstantConditions")
    private fun numericExposedProperties(exposes: List<JsonElement>, depth: Int): List<String> =
        exposes.flatMap { element ->
            val expose = element as? JsonObject ?: return@flatMap emptyList()
            val type = (expose["type"] as? JsonPrimitive)?.contentOrNull
            val property = (expose["property"] as? JsonPrimitive)?.contentOrNull
            val access = (expose["access"] as? JsonPrimitive)?.intOrNull ?: 0
            when {
                type == "numeric" && property != null && access and 1 != 0 -> listOf(property)
                type != "composite" && depth == 0 ->
                    numericExposedProperties((expose["features"] as? JsonArray).orEmpty(), depth + 1)
                else -> emptyList()
            }
        }

    /**
     * Rewrites a device's "/app" payload with updated ordering - panel_order for sensor fields,
     * order for each control - keyed by [panelOrderByIndex]/[controlOrderByIndex], each the
     * field/control's own position in "panels"/"controls" (as resolved by
     * sensorFieldIndex/controlIndex), NOT its field name or control label. An earlier version
     * keyed a single map by field name/label directly; two fields sharing the same jsonPath (or
     * two controls sharing the same label) - a real, previously-hit data-corruption shape in this
     * app - collapsed to one Map entry, so every payload entry with that name silently received
     * the same order value instead of each keeping its own. Separate maps (rather than one shared
     * Map<Int,Int>) because "panels" and "controls" are independent arrays with their own index
     * spaces - a shared map would let a sensor at panels[2] and a control at controls[2] clobber
     * each other's order. Everything else in the payload passes through unchanged. Also stamps
     * "order_version" with [orderVersion] (epoch-millis) so phones sharing a broker can tell a
     * genuinely newer order apart from a stale retained redelivery when reconciling - see
     * AutoConfiguredDevice.lastKnownOrderVersion. Returns null if the payload isn't a JSON object.
     */
    fun updateOrderingInAppPayload(
        currentPayload: String,
        panelOrderByIndex: Map<Int, Int>,
        controlOrderByIndex: Map<Int, Int>,
        orderVersion: Long
    ): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        if (obj == null) {
            null
        } else {
            val mutableFields = obj.toMutableMap()

            val panelsArray = obj["panels"] as? JsonArray
            if (panelsArray != null) {
                val panelOrderArray = List(panelsArray.size) { index ->
                    val order = panelOrderByIndex[index]
                    if (order != null) JsonPrimitive(order) else JsonNull
                }
                mutableFields["panel_order"] = JsonArray(panelOrderArray)
            }

            val controlsArray = obj["controls"] as? JsonArray
            if (controlsArray != null) {
                val updatedControls = controlsArray.mapIndexed { index, controlElement ->
                    val controlObj = controlElement as? JsonObject
                    val order = controlOrderByIndex[index]
                    if (controlObj != null && order != null) {
                        JsonObject(controlObj.toMutableMap().apply { put("order", JsonPrimitive(order)) })
                    } else {
                        controlElement
                    }
                }
                mutableFields["controls"] = JsonArray(updatedControls)
            }

            mutableFields["order_version"] = JsonPrimitive(orderVersion)
            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Rewrites a device's "/app" payload with "group_order" updated and "order_version" stamped
     * (see updateOrderingInAppPayload's doc) - everything else passes through unchanged. Used
     * when a cluster reorder shifts a device's position among siblings in the same group.
     * Returns null if the payload isn't a JSON object.
     */
    fun updateGroupOrderInAppPayload(currentPayload: String, newGroupOrder: Int, orderVersion: Long): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        if (obj == null) {
            null
        } else {
            val mutableFields = obj.toMutableMap()
            mutableFields["group_order"] = JsonPrimitive(newGroupOrder)
            mutableFields["order_version"] = JsonPrimitive(orderVersion)
            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Rewrites a device's "/app" payload with "dashboard_order" updated and "order_version"
     * stamped (see updateOrderingInAppPayload's doc) - everything else passes through unchanged.
     * Used when a top-level dashboard group reorder shifts group's position among sibling
     * groups. Distinct from updateGroupOrderInAppPayload, which ranks clusters *within* a group.
     * Returns null if the payload isn't a JSON object.
     */
    fun updateDashboardGroupOrderInAppPayload(currentPayload: String, newDashboardOrder: Int, orderVersion: Long): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        if (obj == null) {
            null
        } else {
            val mutableFields = obj.toMutableMap()
            mutableFields["dashboard_order"] = JsonPrimitive(newDashboardOrder)
            mutableFields["order_version"] = JsonPrimitive(orderVersion)
            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    // Every parallel array that describes one entry per "panels" field - kept in one place so
    // removeSensorFieldFromAppPayload strips the same index from all of them, including any added
    // later, without a matching addition being forgotten there.
    private val sensorFieldParallelArrayKeys = listOf(
        "labels", "panel_clusters", "panel_cluster_ids", "panel_ids", "panel_order", "panel_decimals", "panel_topics",
        "panel_units", "panel_icons", "panel_ideal_topics", "panel_ideal_min_paths", "panel_ideal_max_paths",
        "panel_tank_capacities"
    )

    /**
     * Rewrites a device's "/app" payload with the sensor field at [fieldIndex] (into "panels")
     * removed, along with the same index from every parallel array that describes it (see
     * sensorFieldParallelArrayKeys) so they stay aligned, plus "order_version" stamped. Used when
     * the user deletes a single panel that came from this device's own declared field list:
     * without this, the retained payload keeps declaring a field this phone (and any other phone
     * sharing the broker) no longer shows a tile for, so the next time anything reconciles this
     * device - even just the echo of a sibling panel's own next edit - buildPanels silently
     * recreates the deleted field as a brand-new panel, undoing the delete. Returns null if the
     * payload isn't a JSON object, has no "panels" array, or [fieldIndex] is out of range.
     */
    fun removeSensorFieldFromAppPayload(currentPayload: String, fieldIndex: Int, orderVersion: Long): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        val panelsArray = obj?.get("panels") as? JsonArray
        if (obj == null || panelsArray == null || fieldIndex !in panelsArray.indices) {
            null
        } else {
            fun JsonArray.withoutIndex() = JsonArray(filterIndexed { i, _ -> i != fieldIndex })
            val mutableFields = obj.toMutableMap()
            mutableFields["panels"] = panelsArray.withoutIndex()
            sensorFieldParallelArrayKeys.forEach { key ->
                (obj[key] as? JsonArray)?.let { mutableFields[key] = it.withoutIndex() }
            }
            mutableFields["order_version"] = JsonPrimitive(orderVersion)
            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Rewrites a device's "/app" payload with the top-level [keys] removed - used to drop a
     * "<base>_min"/"<base>_max" threshold once nothing shows it any more, since every tile whose
     * ideal range points at it keeps colouring itself off a value the user can no longer see or
     * edit. Returns null if the payload isn't a JSON object or holds none of [keys].
     */
    fun removeKeysFromAppPayload(currentPayload: String, keys: Set<String>): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        if (obj == null || keys.none { it in obj }) {
            null
        } else {
            Json.encodeToString(JsonElement.serializer(), JsonObject(obj.filterKeys { it !in keys }))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Rewrites a device's "/app" payload with the control at [controlIndex] (into "controls")
     * removed, and "order_version" stamped - the controls counterpart to
     * removeSensorFieldFromAppPayload, for the same reason (a deleted Toggle/Button panel must
     * stop being declared, or a later reconcile would recreate it). Returns null if the payload
     * isn't a JSON object, has no "controls" array, or [controlIndex] is out of range.
     */
    fun removeControlFromAppPayload(currentPayload: String, controlIndex: Int, orderVersion: Long): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        val controlsArray = obj?.get("controls") as? JsonArray
        if (obj == null || controlsArray == null || controlIndex !in controlsArray.indices) {
            null
        } else {
            val mutableFields = obj.toMutableMap()
            mutableFields["controls"] = JsonArray(controlsArray.filterIndexed { i, _ -> i != controlIndex })
            mutableFields["order_version"] = JsonPrimitive(orderVersion)
            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Rewrites a device's "/app" payload to reflect local edits made in the app - a field's or
     * control's label/cluster/appearance override, the device's own "name" (which every field/
     * control without its own cluster override falls back to as its cluster), and/or the shared
     * "group" every cluster this payload describes belongs to. Fields/controls are matched by
     * their index into "panels"/"controls" (not by field name/command_topic - either can
     * legitimately repeat, e.g. one shared "linkquality" reading per outlet, or two outlets whose
     * commands both go to the same "<state_topic>/set" - see sensorFieldIndex/controlIndex for
     * resolving the right index for a given local panel), so passing a partial update leaves
     * everything else - including keys this app doesn't recognise - untouched. Doesn't touch
     * "order_version"; that's unrelated to these fields. Returns null if the payload isn't a JSON
     * object.
     */
    fun updateDescriptionInAppPayload(
        currentPayload: String,
        // The field's own name in "panels" - the one array sensorFieldIndex's whole occurrence-
        // matching scheme is built around, yet this had no way to actually push a rename into it
        // until now: editing a Sensor's jsonPath (AddPanelScreen exposes it as a plain editable
        // field with no restriction on existing panels) updated every other pushed field at the
        // right index but silently left the payload's own field name unchanged, diverging local
        // config from the retained payload - which the next reconcile of this device (identityKeys
        // matches a Sensor by topic+jsonPath) would read as the edited panel no longer existing,
        // dropping it and recreating a fresh one under the payload's still-old field name.
        fieldJsonPathUpdates: Map<Int, String> = emptyMap(),
        fieldLabelUpdates: Map<Int, String> = emptyMap(),
        fieldClusterUpdates: Map<Int, String> = emptyMap(),
        fieldUnitUpdates: Map<Int, String> = emptyMap(),
        fieldIconUpdates: Map<Int, String> = emptyMap(),
        fieldDecimalUpdates: Map<Int, Int> = emptyMap(),
        // A null value clears that field's capacity (back to an ordinary reading).
        fieldTankCapacityUpdates: Map<Int, Double?> = emptyMap(),
        fieldTopicUpdates: Map<Int, String> = emptyMap(),
        fieldIdealTopicUpdates: Map<Int, String> = emptyMap(),
        fieldIdealMinPathUpdates: Map<Int, String> = emptyMap(),
        fieldIdealMaxPathUpdates: Map<Int, String> = emptyMap(),
        controlLabelUpdates: Map<Int, String> = emptyMap(),
        controlClusterUpdates: Map<Int, String> = emptyMap(),
        controlCommandTopicUpdates: Map<Int, String> = emptyMap(),
        controlOnPayloadUpdates: Map<Int, String> = emptyMap(),
        controlOffPayloadUpdates: Map<Int, String> = emptyMap(),
        controlStateTopicUpdates: Map<Int, String> = emptyMap(),
        controlStateFieldUpdates: Map<Int, String> = emptyMap(),
        controlIconUpdates: Map<Int, String> = emptyMap(),
        // Cluster id overrides, pushed alongside fieldClusterUpdates/controlClusterUpdates (the
        // names) whenever a field/control moves into a different cluster.
        fieldClusterIdUpdates: Map<Int, String> = emptyMap(),
        controlClusterIdUpdates: Map<Int, String> = emptyMap(),
        newDeviceName: String? = null,
        newGroup: String? = null,
        newGroupId: String? = null,
        // STANDARD removes "battery_type" rather than writing it - missing already means STANDARD.
        newBatteryType: BatteryType? = null
    ): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        if (obj == null) {
            null
        } else {
            val mutableFields = obj.toMutableMap()
            val fieldCount = (obj["panels"] as? JsonArray)?.size ?: 0

            // Splices [updates] into the existing string array at [key] (padded/truncated to
            // fieldCount, same "parallel to panels" convention every per-field override already
            // uses) - shared by every field-level override below, in place of a hand-written
            // read-merge-write block per key.
            fun applyFieldArray(key: String, updates: Map<Int, String>) {
                if (updates.isEmpty()) return
                val existing = (obj[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                val merged = (0 until fieldCount).map { i -> updates[i] ?: existing?.getOrNull(i) ?: "" }
                mutableFields[key] = JsonArray(merged.map { JsonPrimitive(it) })
            }
            applyFieldArray("panels", fieldJsonPathUpdates)
            applyFieldArray("labels", fieldLabelUpdates)
            applyFieldArray("panel_clusters", fieldClusterUpdates)
            applyFieldArray("panel_cluster_ids", fieldClusterIdUpdates)
            applyFieldArray("panel_units", fieldUnitUpdates)
            applyFieldArray("panel_icons", fieldIconUpdates)
            applyFieldArray("panel_topics", fieldTopicUpdates)
            applyFieldArray("panel_ideal_topics", fieldIdealTopicUpdates)
            applyFieldArray("panel_ideal_min_paths", fieldIdealMinPathUpdates)
            applyFieldArray("panel_ideal_max_paths", fieldIdealMaxPathUpdates)

            if (fieldDecimalUpdates.isNotEmpty()) {
                val existing = (obj["panel_decimals"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
                val merged = (0 until fieldCount).map { i -> fieldDecimalUpdates[i] ?: existing?.getOrNull(i) }
                mutableFields["panel_decimals"] = JsonArray(merged.map { if (it != null) JsonPrimitive(it) else JsonNull })
            }

            if (fieldTankCapacityUpdates.isNotEmpty()) {
                val existing = (obj["panel_tank_capacities"] as? JsonArray)?.map { (it as? JsonPrimitive)?.doubleOrNull }
                val merged = (0 until fieldCount).map { i ->
                    if (i in fieldTankCapacityUpdates) fieldTankCapacityUpdates[i] else existing?.getOrNull(i)
                }
                if (merged.all { it == null }) {
                    mutableFields.remove("panel_tank_capacities")
                } else {
                    mutableFields["panel_tank_capacities"] = JsonArray(merged.map { if (it != null) JsonPrimitive(it) else JsonNull })
                }
            }

            // Every control-object key update funnels through one map-of-maps (controlIndex ->
            // {jsonKey -> value}), so a control needing several updates at once (e.g. commandTopic
            // + icon) only gets its JsonObject rebuilt once.
            val controlUpdatesByIndex = mutableMapOf<Int, MutableMap<String, String>>()
            fun queueControlUpdates(updates: Map<Int, String>, key: String) {
                updates.forEach { [i, value] -> controlUpdatesByIndex.getOrPut(i) { mutableMapOf() }[key] = value }
            }
            queueControlUpdates(controlLabelUpdates, "label")
            queueControlUpdates(controlClusterUpdates, "cluster")
            queueControlUpdates(controlClusterIdUpdates, "cluster_id")
            queueControlUpdates(controlCommandTopicUpdates, "command_topic")
            queueControlUpdates(controlOnPayloadUpdates, "on_payload")
            queueControlUpdates(controlOffPayloadUpdates, "off_payload")
            queueControlUpdates(controlStateTopicUpdates, "state_topic")
            queueControlUpdates(controlStateFieldUpdates, "state_field")
            queueControlUpdates(controlIconUpdates, "icon")
            if (controlUpdatesByIndex.isNotEmpty()) {
                val controlsArray = obj["controls"] as? JsonArray
                if (controlsArray != null) {
                    val updatedControls = controlsArray.mapIndexed { i, element ->
                        val controlObj = element as? JsonObject ?: return@mapIndexed element
                        val updates = controlUpdatesByIndex[i] ?: return@mapIndexed element
                        val updatedControl = controlObj.toMutableMap()
                        updates.forEach { (key, value) -> updatedControl[key] = JsonPrimitive(value) }
                        JsonObject(updatedControl)
                    }
                    mutableFields["controls"] = JsonArray(updatedControls)
                }
            }

            newDeviceName?.let { mutableFields["name"] = JsonPrimitive(it) }
            newGroup?.let { mutableFields["group"] = JsonPrimitive(it) }
            newGroupId?.let { mutableFields["group_id"] = JsonPrimitive(it) }
            when (newBatteryType) {
                null -> Unit
                BatteryType.STANDARD -> mutableFields.remove("battery_type")
                BatteryType.NIMH, BatteryType.RECHARGEABLE_ALKALINE ->
                    mutableFields["battery_type"] = JsonPrimitive(newBatteryType.name.lowercase())
            }

            Json.encodeToString(JsonElement.serializer(), JsonObject(mutableFields))
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Finds the panel identified by [targetId]'s index into [deviceConfig].panelFields, for use
     * with updateDescriptionInAppPayload. [matchJsonPath] is deliberately a separate parameter
     * from [targetId] rather than being read off the target panel itself: a caller pushing an
     * *edit* to a panel's own jsonPath (see AutoConfigPush.pushPanelDetailsIfAutoConfigured) must
     * pass the panel's OLD jsonPath here, because [deviceConfig] was parsed from the still-old
     * retained payload - passing the already-changed new jsonPath would search that old payload
     * for a field it doesn't contain yet, always missing and silently dropping the whole update
     * (not just the field rename) - the same bug class controlIndex's own doc describes for a
     * Toggle/Button's commandTopic.
     *
     * A field name can appear more than once (e.g. one shared "linkquality" reading shown once
     * per outlet) - resolved by matching [targetId]'s occurrence among same-field siblings within
     * [orderedDevicePanels] (that device's own panels, in original declaration order -
     * AutoConfiguredDevice.createdPanelIds already preserves this) to the same occurrence within
     * panelFields. [orderedDevicePanels]'s occurrence counting only looks at panels *before*
     * [targetId] in the list, rather than requiring each one's own jsonPath to match before it's
     * even considered - so a sibling's occurrence position is unaffected by whether the target
     * panel's own current (possibly just-edited) jsonPath happens to match [matchJsonPath].
     * Returns null if not found.
     */
    fun sensorFieldIndex(
        deviceConfig: DeviceAppConfig,
        orderedDevicePanels: List<Panel>,
        targetId: String,
        matchJsonPath: String
    ): Int? {
        // A payload carrying panel ids identifies the field outright - no occurrence matching.
        deviceConfig.panelIds.indexOf(targetId).takeIf { it >= 0 }?.let { return it }
        var occurrence = 0
        for (p in orderedDevicePanels) {
            if (p.id == targetId) break
            if (p is Panel.Sensor && p.jsonPath == matchJsonPath) occurrence++
        }
        var seen = 0
        deviceConfig.panelFields.forEachIndexed { index, field ->
            if (field == matchJsonPath) {
                if (seen == occurrence) return index
                seen++
            }
        }
        return null
    }

    /**
     * Same idea as sensorFieldIndex, but finds a Toggle/Button's index into [deviceConfig].controls,
     * matched by command topic. [matchCommandTopic] is deliberately a separate parameter from
     * [targetId] rather than being read off the target panel itself: a caller pushing an *edit* to
     * a control's own commandTopic (see AutoConfigPush.pushPanelDetailsIfAutoConfigured) must pass
     * the panel's OLD commandTopic here, because [deviceConfig] was parsed from the still-old
     * retained payload - passing the already-changed new commandTopic would search that old payload
     * for a topic it doesn't contain yet, always missing and silently dropping the whole update
     * (not just the topic field). [orderedDevicePanels]'s occurrence counting only looks at panels
     * *before* [targetId] in the list, rather than requiring each one's own commandTopic to match
     * before it's even considered - so a sibling's occurrence position is unaffected by whether the
     * target panel's own current (possibly just-edited) commandTopic happens to match [matchCommandTopic].
     */
    fun controlIndex(
        deviceConfig: DeviceAppConfig,
        orderedDevicePanels: List<Panel>,
        targetId: String,
        matchCommandTopic: String
    ): Int? {
        deviceConfig.controls.indexOfFirst { it.id == targetId }.takeIf { it >= 0 }?.let { return it }
        var occurrence = 0
        for (p in orderedDevicePanels) {
            if (p.id == targetId) break
            val commandTopic = (p as? Panel.Toggle)?.commandTopic ?: (p as? Panel.Button)?.commandTopic
            if (commandTopic == matchCommandTopic) occurrence++
        }
        var seen = 0
        deviceConfig.controls.forEachIndexed { index, control ->
            if (control.commandTopic == matchCommandTopic) {
                if (seen == occurrence) return index
                seen++
            }
        }
        return null
    }

    /** Parses a "<topic>/app" payload into a DeviceAppConfig, or null if it doesn't look like one. */
    fun parseDeviceAppConfig(payload: String): DeviceAppConfig? = try {
        val obj = Json.parseToJsonElement(payload) as? JsonObject
        val panelsArray = obj?.get("panels") as? JsonArray
        val panelFields = panelsArray?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
        val controlsArray = obj?.get("controls") as? JsonArray
        val controls = controlsArray?.mapNotNull { parseControlConfig(it as? JsonObject) } ?: emptyList()

        if (obj == null || (panelFields.isEmpty() && controls.isEmpty())) {
            null
        } else {
            val name = (obj["name"] as? JsonPrimitive)?.contentOrNull ?: ""
            val group = (obj["group"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            val groupId = (obj["group_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            val clusterId = (obj["cluster_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            val groupOrder = (obj["group_order"] as? JsonPrimitive)?.intOrNull
            val dashboardOrder = (obj["dashboard_order"] as? JsonPrimitive)?.intOrNull
            val labelsArray = obj["labels"] as? JsonArray
            val labels = labelsArray?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
            val panelClustersArray = obj["panel_clusters"] as? JsonArray
            val panelClusters = panelClustersArray?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
            val panelOrdersArray = obj["panel_order"] as? JsonArray
            val panelOrders = panelOrdersArray?.map { (it as? JsonPrimitive)?.intOrNull } ?: emptyList()
            val panelDecimalsArray = obj["panel_decimals"] as? JsonArray
            val panelDecimals = panelDecimalsArray?.map { (it as? JsonPrimitive)?.intOrNull } ?: emptyList()
            val panelTankCapacities = (obj["panel_tank_capacities"] as? JsonArray)
                ?.map { (it as? JsonPrimitive)?.doubleOrNull?.takeIf { capacity -> capacity > 0 } } ?: emptyList()
            fun stringArray(key: String) =
                (obj[key] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull } ?: emptyList()
            val panelUnits = stringArray("panel_units")
            val panelIcons = stringArray("panel_icons")
            val panelTopics = stringArray("panel_topics")
            val panelIdealTopics = stringArray("panel_ideal_topics")
            val panelIdealMinPaths = stringArray("panel_ideal_min_paths")
            val panelIdealMaxPaths = stringArray("panel_ideal_max_paths")
            val panelClusterIds = stringArray("panel_cluster_ids")
            val panelIds = stringArray("panel_ids")
            val orderVersion = (obj["order_version"] as? JsonPrimitive)?.longOrNull
            val batteryType = (obj["battery_type"] as? JsonPrimitive)?.contentOrNull
                ?.let { value -> BatteryType.entries.find { it.name.equals(value, ignoreCase = true) } }
                ?: BatteryType.STANDARD
            val numericKeys = obj.entries
                .filter { [_, v] -> (v as? JsonPrimitive)?.doubleOrNull != null }
                .map { it.key }
            val rangePairs = mutableMapOf<String, Pair<String, String>>()
            numericKeys.filter { it.endsWith("_min") }.forEach { minKey ->
                val base = minKey.removeSuffix("_min")
                val maxKey = "${base}_max"
                if (maxKey in numericKeys) rangePairs[base] = minKey to maxKey
            }
            DeviceAppConfig(
                name = name,
                group = group,
                groupId = groupId,
                clusterId = clusterId,
                groupOrder = groupOrder,
                dashboardOrder = dashboardOrder,
                panelFields = panelFields,
                labels = labels,
                rangePairs = rangePairs,
                panelClusters = panelClusters,
                panelClusterIds = panelClusterIds,
                panelIds = panelIds,
                panelOrders = panelOrders,
                panelDecimals = panelDecimals,
                panelTankCapacities = panelTankCapacities,
                panelUnits = panelUnits,
                panelIcons = panelIcons,
                panelTopics = panelTopics,
                panelIdealTopics = panelIdealTopics,
                panelIdealMinPaths = panelIdealMinPaths,
                panelIdealMaxPaths = panelIdealMaxPaths,
                controls = controls,
                orderVersion = orderVersion,
                batteryType = batteryType
            )
        }
    } catch (_: Exception) {
        null
    }

    private fun parseControlConfig(obj: JsonObject?): ControlConfig? {
        if (obj == null) return null
        val label = (obj["label"] as? JsonPrimitive)?.contentOrNull ?: "Toggle"
        // Accepts either a plain string ("ON") or a real JSON object
        // ({"state":"OPEN"}) - objects get serialized to their compact string
        // form, since that's what actually gets published as the MQTT payload.
        val onPayload = jsonValueToPayloadString(obj["on_payload"]) ?: "ON"
        val momentary = obj["off_payload"] == null
        val offPayload = jsonValueToPayloadString(obj["off_payload"]) ?: "OFF"
        val stateTopic = (obj["state_topic"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val stateField = (obj["state_field"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val cluster = (obj["cluster"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val order = (obj["order"] as? JsonPrimitive)?.intOrNull
        val icon = (obj["icon"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val id = (obj["id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        val clusterId = (obj["cluster_id"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
        // Zigbee2MQTT convention: commands go to "<state topic>/set" unless the
        // device explicitly overrides it with its own command_topic.
        val commandTopic = (obj["command_topic"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: stateTopic?.let { "$it/set" }
            ?: return null
        return ControlConfig(label, commandTopic, onPayload, offPayload, stateTopic, stateField, cluster, order, momentary, icon, id, clusterId)
    }

    /** A JSON string primitive is used as-is; any other element (object/array/etc.) is re-serialized to its compact form. */
    private fun jsonValueToPayloadString(element: JsonElement?): String? = when (element) {
        null -> null
        is JsonPrimitive -> element.contentOrNull ?: element.toString()
        else -> element.toString()
    }

    private fun isIgnorable(topic: String): Boolean {
        if (ignoredSubstrings.any { topic.contains(it) }) return true
        if (ignoredSuffixes.any { topic.endsWith(it) }) return true
        return false
    }

    private fun numericFieldsOf(payload: String): List<DiscoveredField> = try {
        val element = Json.parseToJsonElement(payload)
        val obj = element as? JsonObject
        obj?.entries?.mapNotNull { (key, value) ->
            val num = (value as? JsonPrimitive)?.doubleOrNull ?: return@mapNotNull null
            DiscoveredField(key, num)
        }
            ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }

    /** A readable default label for a raw JSON key, e.g. "soil_moisture" -> "Soil Moisture". */
    fun suggestedLabel(key: String): String = when (key.lowercase()) {
        "linkquality" -> "Link Quality"
        else -> key.split("_").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
    }

    /** Numeric field keys present in a raw topic payload - used to decide which
     * topic (main sensor vs the app-config topic itself) a device-declared
     * panel field should be read from. */
    fun fieldKeysOf(payload: String): Set<String> = numericFieldsOf(payload).map { it.key }.toSet()

    /**
     * Builds the panels described by deviceConfig: Sensor panels from panelFields, plus
     * Toggle/Button panels from declared controls. A sensor field is pointed at the app-config
     * topic if found there (e.g. "moisture_min"), else the main sensor topic, trusting
     * panelFields' declaration regardless of whether a live message has been seen yet.
     * sensorFieldKeys is currently unused (kept to avoid churning call sites) - an earlier
     * version required a field to be confirmed live first, which meant a valid device could never
     * be added if its topic simply hadn't published recently. Fields in a detected
     * "<base>_min"/"<base>_max" pair get an ideal range wired to the app-config topic, except the
     * min/max fields themselves. Pure function: callers decide where panels get stored.
     */
    /**
     * Combines [groupOrder] (a cluster's rank among others in the group) with [within] (a field/
     * control's position inside that cluster) into an absolute Panel.displayOrder, scaling
     * groupOrder up to dominate (same 1000-spacing as ConfigRepository.reorderClustersInGroup).
     * With neither set, the panel falls in after everything ordered. [fallbackWithin] (normally
     * declaration index) keeps same-cluster panels distinct when [within] is absent.
     */
    private fun composedDisplayOrder(groupOrder: Int?, within: Int?, fallbackWithin: Int): Int {
        if (groupOrder == null && within == null) return Int.MAX_VALUE
        return (groupOrder ?: 0) * 1000 + (within ?: fallbackWithin)
    }

    /**
     * What [buildPanels] produced: the panels themselves (sensor fields first, in "panels" order,
     * then controls in "controls" order - the same index spaces as the payload), and an entry for
     * every cluster they reference, named as this payload names it.
     */
    data class BuiltDevice(
        val panels: List<Panel>,
        val clusters: List<PanelCluster>,
        // Ids taken straight from the payload's own "panel_ids"/controls[].id, rather than minted
        // here - a reconcile keeps these as-is instead of carrying over the matched local id.
        val payloadPanelIds: Set<String>
    )

    @Suppress("unused", "RedundantSuppression")
    fun buildPanels(
        brokerId: String,
        sensorTopic: String,
        sensorFieldKeys: Set<String>,
        appConfigTopic: String,
        appConfigPayload: String?,
        deviceConfig: DeviceAppConfig,
        // The group these panels are going into - a payload cluster with no "cluster_id" of its
        // own (a legacy, hand-written one) is matched by name among [groupClusters], else keyed
        // by StableIds.legacyClusterId([groupName], name), the same id ConfigMigration gave it.
        groupName: String,
        groupClusters: List<PanelCluster>,
        // Panel ids already used by anything other than this device - a payload id clashing with
        // one (e.g. a payload hand-copied from another device's topic) is ignored and a fresh id
        // minted instead, rather than two devices fighting over the same panel.
        reservedPanelIds: Set<String> = emptySet()
    ): BuiltDevice {
        val rangeKeys = deviceConfig.rangePairs.values.flatMap { [min, max] -> listOf(min, max) }.toSet()
        val deviceClusterName = deviceConfig.name.ifBlank { sensorTopic.substringAfterLast("/") }

        val clusterNamesById = LinkedHashMap<String, String>()
        val legacyIdsByName = mutableMapOf<String, String>()
        fun clusterIdFor(name: String, explicitId: String?): String {
            val id = explicitId
                ?: groupClusters.find { it.name == name }?.id
                ?: legacyIdsByName.getOrPut(name) { StableIds.legacyClusterId(groupName, name) }
            clusterNamesById.putIfAbsent(id, name)
            return id
        }
        val usedPanelIds = mutableSetOf<String>()
        val payloadPanelIds = mutableSetOf<String>()
        fun panelIdFor(payloadId: String?): String {
            if (payloadId != null && payloadId !in reservedPanelIds && usedPanelIds.add(payloadId)) {
                payloadPanelIds.add(payloadId)
                return payloadId
            }
            return StableIds.newId().also { usedPanelIds.add(it) }
        }

        val sensorPanels: List<Panel> = deviceConfig.panelFields.mapIndexed { index, field ->
            // An explicit panel_topics override (see DeviceAppConfig.panelTopics' own doc) always
            // wins first. Otherwise prefer the app-config topic when the field is actually found
            // there (some devices publish live values alongside their config); default to the
            // sensor topic even if it hasn't published yet - the panel shows "--" until a message
            // arrives, rather than refusing to create the panel just because the topic was quiet.
            val topic = deviceConfig.panelTopics.getOrNull(index)?.takeIf { it.isNotBlank() }
                ?: if (appConfigPayload != null && JsonPath.extract(appConfigPayload, field) != null) {
                    appConfigTopic
                } else {
                    sensorTopic
                }

            val rangeBase = if (field !in rangeKeys) {
                deviceConfig.rangePairs.keys.find { base -> field.contains(base, ignoreCase = true) }
            } else null

            val label = deviceConfig.labels.getOrNull(index)?.takeIf { it.isNotBlank() }
                ?: suggestedLabel(field)
            val clusterOverride = deviceConfig.panelClusters.getOrNull(index)?.takeIf { it.isNotBlank() }
            val clusterIdOverride = deviceConfig.panelClusterIds.getOrNull(index)?.takeIf { it.isNotBlank() }
            val clusterId = clusterIdFor(
                clusterOverride ?: deviceClusterName,
                clusterIdOverride ?: deviceConfig.clusterId.takeIf { clusterOverride == null }
            )
            val unit = deviceConfig.panelUnits.getOrNull(index)?.takeIf { it.isNotBlank() }
                ?: suggestedUnit(field)
            val icon = deviceConfig.panelIcons.getOrNull(index)?.takeIf { it.isNotBlank() }
                ?.let { name -> TileIcon.entries.find { it.name.equals(name, ignoreCase = true) } }
                ?: suggestedIcon(field)
            val idealTopicOverride = deviceConfig.panelIdealTopics.getOrNull(index)?.takeIf { it.isNotBlank() }

            Panel.Sensor(
                id = panelIdFor(deviceConfig.panelIds.getOrNull(index)?.takeIf { it.isNotBlank() }),
                label = label,
                brokerId = brokerId,
                topic = topic,
                jsonPath = field,
                unit = unit,
                icon = icon,
                idealRangeTopic = idealTopicOverride ?: (if (rangeBase != null) appConfigTopic else ""),
                idealMinPath = deviceConfig.panelIdealMinPaths.getOrNull(index)?.takeIf { it.isNotBlank() }
                    ?: rangeBase?.let { deviceConfig.rangePairs[it]!!.first } ?: "min",
                idealMaxPath = deviceConfig.panelIdealMaxPaths.getOrNull(index)?.takeIf { it.isNotBlank() }
                    ?: rangeBase?.let { deviceConfig.rangePairs[it]!!.second } ?: "max",
                clusterId = clusterId,
                displayOrder = composedDisplayOrder(deviceConfig.groupOrder, deviceConfig.panelOrders.getOrNull(index), index),
                decimals = deviceConfig.panelDecimals.getOrNull(index) ?: suggestedDecimals(field),
                tankCapacity = deviceConfig.panelTankCapacities.getOrNull(index),
                // A "<base>_min"/"<base>_max" field IS the threshold itself (e.g. moisture_min),
                // not a live hardware reading - editing it is its entire purpose, so it defaults
                // to editable rather than requiring the user to flip that on manually every time.
                editable = field in rangeKeys
            )
        }

        val controlPanels: List<Panel> = deviceConfig.controls.mapIndexed { controlIndex, control ->
            // Sensor panels are always built before controls (see ControlConfig.order), so a
            // control with no explicit order falls in right after them by default.
            val fallbackWithin = sensorPanels.size + controlIndex
            val icon = control.icon?.let { name -> TileIcon.entries.find { it.name.equals(name, ignoreCase = true) } }
                ?: TileIcon.POWER
            val clusterOverride = control.cluster?.takeIf { it.isNotBlank() }
            val clusterId = clusterIdFor(
                clusterOverride ?: deviceClusterName,
                control.clusterId ?: deviceConfig.clusterId.takeIf { clusterOverride == null }
            )
            if (control.momentary) {
                Panel.Button(
                    id = panelIdFor(control.id),
                    label = control.label,
                    brokerId = brokerId,
                    commandTopic = control.commandTopic,
                    payload = control.onPayload,
                    icon = icon,
                    clusterId = clusterId,
                    displayOrder = composedDisplayOrder(deviceConfig.groupOrder, control.order, fallbackWithin)
                )
            } else {
                Panel.Toggle(
                    id = panelIdFor(control.id),
                    label = control.label,
                    brokerId = brokerId,
                    commandTopic = control.commandTopic,
                    onPayload = control.onPayload,
                    offPayload = control.offPayload,
                    stateTopic = control.stateTopic ?: "",
                    stateJsonPath = control.stateField ?: "",
                    icon = icon,
                    clusterId = clusterId,
                    displayOrder = composedDisplayOrder(deviceConfig.groupOrder, control.order, fallbackWithin)
                )
            }
        }

        return BuiltDevice(
            panels = sensorPanels + controlPanels,
            clusters = clusterNamesById.map { [id, name] -> PanelCluster(id, name, deviceConfig.batteryType) },
            payloadPanelIds = payloadPanelIds
        )
    }

    /**
     * Rewrites a device's "/app" payload so it carries every id the app now identifies things by:
     * "group_id" (plus "group", if the payload didn't name one), the device's default "cluster_id",
     * "panel_cluster_ids"/"panel_ids" for its fields, and "cluster_id"/"id" on each control - all
     * taken from [panels], the panels this phone actually holds for the device (same order as
     * [deviceConfig]'s own fields then controls, as buildPanels returns them). A field/control
     * with no cluster override of its own (it uses the device's default cluster) gets a blank
     * "panel_cluster_ids" entry / no control "cluster_id", rather than repeating "cluster_id".
     * Leaves "order_version" alone - ids aren't ordering. Returns null when nothing would change
     * (every id already present and matching) or the payload isn't a JSON object.
     */
    fun stampIdsInAppPayload(
        currentPayload: String,
        deviceConfig: DeviceAppConfig,
        panels: List<Panel>,
        groupId: String,
        groupName: String
    ): String? = try {
        val obj = Json.parseToJsonElement(currentPayload) as? JsonObject
        val fieldCount = deviceConfig.panelFields.size
        if (obj == null || panels.size != fieldCount + deviceConfig.controls.size) {
            null
        } else {
            val fields = obj.toMutableMap()
            fields["group_id"] = JsonPrimitive(groupId)
            if (deviceConfig.group == null) fields["group"] = JsonPrimitive(groupName)

            val fieldUsesDefault = (0 until fieldCount).map { i ->
                deviceConfig.panelClusters.getOrNull(i).isNullOrBlank() &&
                    deviceConfig.panelClusterIds.getOrNull(i).isNullOrBlank()
            }
            val controlUsesDefault = deviceConfig.controls.map { it.cluster.isNullOrBlank() && it.clusterId == null }
            // The default cluster's id is whichever cluster a default-using field/control landed
            // in - every one of them resolved the same (name, cluster_id) pair, so any will do.
            val defaultClusterId = (0 until fieldCount).firstOrNull { fieldUsesDefault[it] }?.let { panels[it].clusterId }
                ?: controlUsesDefault.indexOfFirst { it }.takeIf { it >= 0 }?.let { panels[fieldCount + it].clusterId }
            defaultClusterId?.let { fields["cluster_id"] = JsonPrimitive(it) }

            if (fieldCount > 0) {
                fields["panel_ids"] = JsonArray((0 until fieldCount).map { JsonPrimitive(panels[it].id) })
                fields["panel_cluster_ids"] = JsonArray((0 until fieldCount).map { i ->
                    JsonPrimitive(if (fieldUsesDefault[i]) "" else panels[i].clusterId)
                })
            }
            (obj["controls"] as? JsonArray)?.let { controlsArray ->
                // Index-aligned with deviceConfig.controls only when every entry parsed - a
                // malformed control (skipped by parseControlConfig) would shift every index after
                // it, so the controls are left alone rather than stamped onto the wrong entries.
                if (controlsArray.size == deviceConfig.controls.size) {
                    fields["controls"] = JsonArray(controlsArray.mapIndexed { i, element ->
                        val control = element as? JsonObject ?: return@mapIndexed element
                        val panel = panels[fieldCount + i]
                        JsonObject(control.toMutableMap().apply {
                            put("id", JsonPrimitive(panel.id))
                            if (!controlUsesDefault[i]) put("cluster_id", JsonPrimitive(panel.clusterId))
                        })
                    })
                }
            }

            val updated = JsonObject(fields)
            if (updated == obj) null else Json.encodeToString(JsonElement.serializer(), updated)
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Whether [deviceConfig] is missing any id stampIdsInAppPayload would add - a cheap pre-check
     * so a device whose retained payload is unchanged (and so would otherwise be skipped
     * entirely) still gets its ids stamped once, e.g. on the first run after upgrading.
     */
    fun isMissingIds(deviceConfig: DeviceAppConfig): Boolean {
        if (deviceConfig.groupId == null) return true
        val fieldCount = deviceConfig.panelFields.size
        if (fieldCount > 0 && (deviceConfig.panelIds.size < fieldCount || deviceConfig.panelIds.any { it.isBlank() })) return true
        val anyFieldUsesDefault = (0 until fieldCount).any { i ->
            deviceConfig.panelClusters.getOrNull(i).isNullOrBlank() && deviceConfig.panelClusterIds.getOrNull(i).isNullOrBlank()
        }
        val anyControlUsesDefault = deviceConfig.controls.any { it.cluster.isNullOrBlank() && it.clusterId == null }
        if ((anyFieldUsesDefault || anyControlUsesDefault) && deviceConfig.clusterId == null) return true
        if ((0 until fieldCount).any { i ->
                !deviceConfig.panelClusters.getOrNull(i).isNullOrBlank() && deviceConfig.panelClusterIds.getOrNull(i).isNullOrBlank()
            }
        ) return true
        return deviceConfig.controls.any { it.id == null || (!it.cluster.isNullOrBlank() && it.clusterId == null) }
    }

    // e.g. "wind_direction" or "winddir" - not a bare "direction", which covers/fans use too.
    private fun isWindDirectionKey(key: String): Boolean =
        key.contains("wind", ignoreCase = true) && key.contains("dir", ignoreCase = true)

    // e.g. "rain", "rain_rate", "dailyrain" - but not "drain".
    private fun isRainKey(key: String): Boolean =
        key.contains("rain", ignoreCase = true) && !key.contains("drain", ignoreCase = true)

    // A rate ("rain_rate", "rainrate") rather than an amount fallen.
    private fun isRainRateKey(key: String): Boolean = isRainKey(key) && key.contains("rate", ignoreCase = true)

    fun suggestedIcon(key: String): TileIcon = when {
        isWindDirectionKey(key) -> TileIcon.WIND_VANE
        isRainKey(key) -> TileIcon.RAIN
        key.contains("fertility", ignoreCase = true) -> TileIcon.SEEDLING
        key.contains("pressure", ignoreCase = true) -> TileIcon.BAROMETER
        key.contains("liquid_level", ignoreCase = true) -> TileIcon.TANK
        key.contains("moisture", ignoreCase = true) -> TileIcon.MOISTURE
        key.contains("humidity", ignoreCase = true) -> TileIcon.HUMIDITY
        key.contains("temperature", ignoreCase = true) -> TileIcon.TEMPERATURE
        key.contains("battery", ignoreCase = true) -> TileIcon.BATTERY
        key.contains("linkquality", ignoreCase = true) -> TileIcon.SIGNAL
        key.contains("occupancy", ignoreCase = true) -> TileIcon.PRESENCE
        key.contains("presence", ignoreCase = true) -> TileIcon.PRESENCE
        key.contains("illuminance", ignoreCase = true) -> TileIcon.LIGHT
        key.contains("contact", ignoreCase = true) -> TileIcon.CONTACT
        key.contains("lock", ignoreCase = true) -> TileIcon.LOCK
        key.contains("leak", ignoreCase = true) -> TileIcon.WATER_LEAK
        key.contains("flow", ignoreCase = true) || key.contains("water_consumed", ignoreCase = true) -> TileIcon.TAP
        key.contains("countdown", ignoreCase = true) -> TileIcon.COUNTDOWN
        key.contains("smoke", ignoreCase = true) -> TileIcon.SMOKE
        key.contains("gas", ignoreCase = true) -> TileIcon.GAS
        key.contains("vibration", ignoreCase = true) || key.contains("tamper", ignoreCase = true) -> TileIcon.VIBRATION
        key.contains("co2", ignoreCase = true) || key.contains("voc", ignoreCase = true) ||
            key.contains("pm25", ignoreCase = true) || key.contains("aqi", ignoreCase = true) -> TileIcon.AIR_QUALITY
        key.contains("siren", ignoreCase = true) || key.contains("alarm", ignoreCase = true) ||
            key.contains("warning", ignoreCase = true) -> TileIcon.SIREN
        key.contains("action", ignoreCase = true) -> TileIcon.BUTTON
        key.contains("energy", ignoreCase = true) || key.contains("current", ignoreCase = true) ||
            key.contains("voltage", ignoreCase = true) || key == "power" -> TileIcon.ENERGY
        key.contains("color", ignoreCase = true) -> TileIcon.COLOR
        key.contains("position", ignoreCase = true) -> TileIcon.COVER
        else -> TileIcon.GAUGE
    }

    fun suggestedUnit(key: String): String = when {
        isWindDirectionKey(key) -> "\u00b0"
        isRainRateKey(key) -> "mm/h"
        isRainKey(key) -> "mm"
        key.contains("temperature", ignoreCase = true) -> "\u00b0C"
        key.contains("humidity", ignoreCase = true) -> "%"
        key.contains("moisture", ignoreCase = true) -> "%"
        key.contains("liquid_level", ignoreCase = true) -> "%"
        key.contains("battery", ignoreCase = true) -> "%"
        key.contains("illuminance", ignoreCase = true) -> "lx"
        key.contains("fertility", ignoreCase = true) -> "\u00b5S/cm"
        key.contains("pressure", ignoreCase = true) -> "hPa"
        key.contains("co2", ignoreCase = true) -> "ppm"
        key.contains("voltage", ignoreCase = true) -> "V"
        key.contains("current", ignoreCase = true) -> "A"
        key.contains("flow", ignoreCase = true) -> "L/min"
        key.contains("water_consumed", ignoreCase = true) -> "L"
        key.contains("countdown", ignoreCase = true) -> "s"
        key == "power" -> "W"
        key.contains("energy", ignoreCase = true) -> "kWh"
        else -> ""
    }

    /** Default decimal places for a field when the device's own "/app" config doesn't specify one via panel_decimals - temperature benefits from a decimal (e.g. "21.5"), everything else defaults to whole numbers. */
    fun suggestedDecimals(key: String): Int = when {
        key.contains("temperature", ignoreCase = true) -> 1
        isRainKey(key) -> 1
        else -> 0
    }

    /**
     * Best-effort common prefix across [panels]' topic-like fields (Sensor.topic, Toggle.command/
     * stateTopic, Button.commandTopic) - used to prefill the duplicate-cluster dialog's topic
     * field (and as the substring its edits replace), and to find the one topic a locally-created
     * cluster's own "/app" payload should be published to (see buildAppConfigPayload). Trimmed
     * back to the last "/" only when the raw prefix stops mid-segment (some topic continues past
     * it with a non-"/" character) - a clean, ordinary device topic like "zigbee2mqtt/Green Hose"
     * (shared by a "…/Green Hose" sensor topic and a "…/Green Hose/set" command topic) is returned
     * whole rather than chopped down to "zigbee2mqtt".
     */
    fun commonTopicPrefix(panels: List<Panel>): String {
        val topics = panels.flatMap { panel ->
            when (panel) {
                is Panel.Sensor -> listOfNotNull(panel.topic.takeIf { it.isNotBlank() })
                is Panel.Toggle -> listOfNotNull(
                    panel.commandTopic.takeIf { it.isNotBlank() },
                    panel.stateTopic.takeIf { it.isNotBlank() }
                )
                is Panel.Button -> listOfNotNull(panel.commandTopic.takeIf { it.isNotBlank() })
            }
        }
        if (topics.isEmpty()) return ""
        var prefix = topics.first()
        for (topic in topics.drop(1)) {
            prefix = prefix.commonPrefixWith(topic)
            if (prefix.isEmpty()) return ""
        }
        val endsCleanly = topics.all { it.length == prefix.length || it.getOrNull(prefix.length) == '/' }
        if (endsCleanly) return prefix
        val lastSlash = prefix.lastIndexOf('/')
        return if (lastSlash >= 0) prefix.substring(0, lastSlash) else prefix
    }

    /**
     * True when [prefix] (as [commonTopicPrefix] returns it) has no "/" at all - meaning every
     * panel's topic only agrees as far as a bare broker/bridge namespace (e.g. "zigbee2mqtt2"),
     * never reaching a specific device. A clean, single-device cluster's topics normally share at
     * least one full path segment past that (e.g. "zigbee2mqtt2/SoilSensor_01"), so this is a
     * reliable sign the cluster's panels don't actually all belong to the same device - most often
     * leftover corruption from an earlier bug (duplicate/mismatched panels mixed into one cluster)
     * rather than a deliberate choice. Retopic/Duplicate still work with a prefix like this (it's
     * not blocked, since a rare deliberate broad rename is possible), but a plain substring replace
     * against it can match unrelated segments of an unrelated panel's topic - confirmed by a user
     * report of a duplicated cluster's topic coming out mangled (an old bridge segment surviving
     * untouched, with the new text spliced into the middle instead of replacing it) - so callers
     * use this to warn before it's too late to notice.
     */
    fun isSuspiciouslyBroadTopicPrefix(prefix: String): Boolean = prefix.isBlank() || '/' !in prefix

    /**
     * The write-side counterpart to [parseDeviceAppConfig]/[buildPanels]: serialises [panels]
     * (all sharing [clusterName] and, per [commonTopicPrefix], one clean common topic) into a
     * fresh "<topic>/app" payload - so a cluster that only ever existed in this phone's local
     * config.json (e.g. one just created by duplicating another) can publish its own
     * self-describing device-style config, the same as a real device would. A Sensor field whose
     * own topic *is* [appTopic] itself (e.g. an editable min/max threshold) has nowhere else to
     * source its current value from, so [seedValuesByPanelId] (keyed by that panel's id) supplies
     * one - falling back to "0" - typically copied from whatever the cluster was duplicated from.
     */
    fun buildAppConfigPayload(
        panels: List<Panel>,
        clusterName: String,
        // Blank for a standalone panel being published as its own one-panel "cluster" (see
        // forceRepublishGroupAppTopics) - no "cluster_id" is written then, so a reader falls back
        // to matching/creating a cluster by [clusterName].
        clusterId: String,
        groupName: String,
        groupId: String,
        appTopic: String,
        seedValuesByPanelId: Map<String, String> = emptyMap(),
        // This cluster's rank among its siblings in the group (same 1-indexed scheme
        // pushGroupOrderUpdatesForClusters uses), if known - stamped as "group_order" below. Both
        // current callers (publishAppTopicForClusterIfMissing, forceRepublishGroupAppTopics)
        // always have one to give; see the group_order doc further down for why omitting it is a
        // real bug, not just a missing nicety.
        groupOrder: Int? = null,
        batteryType: BatteryType = BatteryType.STANDARD
    ): String {
        val ordered = panels.sortedBy { it.displayOrder }
        val sensors = ordered.filterIsInstance<Panel.Sensor>()
        val controls = ordered.filter { it is Panel.Toggle || it is Panel.Button }

        val obj = buildJsonObject {
            put("name", clusterName)
            if (clusterId.isNotBlank()) put("cluster_id", clusterId)
            put("group", groupName)
            put("group_id", groupId)
            if (batteryType != BatteryType.STANDARD) put("battery_type", batteryType.name.lowercase())
            // group_order/panel_order/controls[].order are stamped from the panels' CURRENT local
            // displayOrder, not left unset - composedDisplayOrder (what every reader, including
            // this app's own reconcile of its own echo, derives a panel's displayOrder from)
            // returns Int.MAX_VALUE for a panel whenever BOTH group_order and panel_order/order
            // are absent. A freshly-built payload for a cluster that's only ever lived in local
            // config.json (e.g. one just backfilled with its first-ever "/app" topic by
            // publishAppTopicForClusterIfMissing) used to omit both entirely, so the instant this
            // phone's own publish echoed back - which, since this is a brand-new
            // AutoConfiguredDevice with lastKnownOrderVersion starting low, always gets adopted -
            // every one of this cluster's panels silently reset to Int.MAX_VALUE, sorting the
            // whole cluster to the very bottom of its group. Confirmed by a user report: editing
            // any field (not only group_order itself) on a manually-created cluster's panel moved
            // the whole cluster to the bottom the moment that save happened to be the one that
            // first backfilled its "/app" topic.
            if (groupOrder != null) put("group_order", groupOrder)
            putJsonArray("panel_order") { sensors.indices.forEach { add(it) } }
            putJsonArray("panels") { sensors.forEach { add(it.jsonPath) } }
            putJsonArray("panel_ids") { sensors.forEach { add(it.id) } }
            putJsonArray("labels") { sensors.forEach { add(it.label) } }
            putJsonArray("panel_decimals") { sensors.forEach { add(it.decimals) } }
            if (sensors.any { it.tankCapacity != null }) {
                putJsonArray("panel_tank_capacities") { sensors.forEach { add(it.tankCapacity) } }
            }
            putJsonArray("panel_topics") { sensors.forEach { add(it.topic) } }
            putJsonArray("panel_units") { sensors.forEach { add(it.unit) } }
            putJsonArray("panel_icons") { sensors.forEach { add(it.icon.name) } }
            putJsonArray("panel_ideal_topics") { sensors.forEach { add(it.idealRangeTopic) } }
            putJsonArray("panel_ideal_min_paths") { sensors.forEach { add(it.idealMinPath) } }
            putJsonArray("panel_ideal_max_paths") { sensors.forEach { add(it.idealMaxPath) } }
            putJsonArray("controls") {
                controls.forEachIndexed { controlIndex, panel ->
                    addJsonObject {
                        put("id", panel.id)
                        when (panel) {
                            is Panel.Toggle -> {
                                put("label", panel.label)
                                put("command_topic", panel.commandTopic)
                                put("on_payload", panel.onPayload)
                                put("off_payload", panel.offPayload)
                                if (panel.stateTopic.isNotBlank()) put("state_topic", panel.stateTopic)
                                if (panel.stateJsonPath.isNotBlank()) put("state_field", panel.stateJsonPath)
                                put("icon", panel.icon.name)
                            }
                            is Panel.Button -> {
                                put("label", panel.label)
                                put("command_topic", panel.commandTopic)
                                put("on_payload", panel.payload)
                                put("icon", panel.icon.name)
                            }
                            else -> {}
                        }
                        // Same scheme buildPanels' own fallbackWithin uses when reading this back -
                        // controls are numbered right after sensors in one shared "within cluster"
                        // space, not from zero again.
                        put("order", sensors.size + controlIndex)
                    }
                }
            }
            // A field sourced from this very topic (not the device's separate main sensor
            // topic) has to have its current value embedded right here, or it'd read back as
            // "--" the moment this payload is retained.
            sensors.filter { it.topic == appTopic }.forEach { panel ->
                val seed = seedValuesByPanelId[panel.id] ?: "0"
                val numeric = seed.toDoubleOrNull()
                if (numeric != null) put(panel.jsonPath, numeric) else put(panel.jsonPath, seed)
            }
            put("order_version", System.currentTimeMillis())
        }
        return Json.encodeToString(JsonElement.serializer(), obj)
    }
}
