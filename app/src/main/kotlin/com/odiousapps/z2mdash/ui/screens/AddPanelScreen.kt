package com.odiousapps.z2mdash.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.odiousapps.z2mdash.R
import com.odiousapps.z2mdash.Z2mDashApplication
import com.odiousapps.z2mdash.data.JsonPath
import com.odiousapps.z2mdash.data.Panel
import com.odiousapps.z2mdash.data.SensorDiscovery
import com.odiousapps.z2mdash.data.TileIcon
import com.odiousapps.z2mdash.data.clearRetainedAppTopicsForOrphanedDevices
import com.odiousapps.z2mdash.data.clusterKey
import com.odiousapps.z2mdash.data.clusterName
import com.odiousapps.z2mdash.data.publishAppTopicForClusterIfMissing
import com.odiousapps.z2mdash.data.pushClusterRenameForAutoConfiguredDevices
import com.odiousapps.z2mdash.data.pushLabelUpdateIfAutoConfigured
import com.odiousapps.z2mdash.data.pushPanelClusterOverrideIfAutoConfigured
import com.odiousapps.z2mdash.ui.components.SuggestingTextField
import com.odiousapps.z2mdash.ui.components.iconFor
import com.odiousapps.z2mdash.data.pushPanelDetailsIfAutoConfigured
import com.odiousapps.z2mdash.data.pushPanelRemovalIfAutoConfigured
import com.odiousapps.z2mdash.ui.tv.clearFocusOnBack
import com.odiousapps.z2mdash.ui.tv.nameKeyboardOptions
import com.odiousapps.z2mdash.ui.tv.tvAwareKeyboardOptions
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddPanelScreen(navController: NavController, groupId: String, panelId: String? = null) {
    val app = LocalContext.current.applicationContext as Z2mDashApplication
    val config by app.configRepository.config.collectAsState()

    val existing = remember(groupId, panelId, config) {
        panelId?.let { id -> config.groups.find { it.id == groupId }?.panels?.find { it.id == id } }
    }
    val isEditing = existing != null
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Set by ClusterCard's "+" (add tile) button via Navigation Compose's result-passing pattern
    // (same idea as HomeScreen's own scrollToGroupId, just forward instead of back) - prefills a
    // brand-new panel's cluster/broker/topic with that cluster's own values, so adding another
    // tile to an existing device's card doesn't mean re-typing them. Read once and cleared
    // immediately so a later, unrelated navigation to this screen (e.g. the group header's plain
    // "Add" button, which never sets these) doesn't pick up a stale value from a previous visit.
    val presetClusterId = remember {
        navController.previousBackStackEntry?.savedStateHandle?.get<String>("presetClusterId").also {
            navController.previousBackStackEntry?.savedStateHandle?.set<String?>("presetClusterId", null)
        }
    }
    val presetBrokerId = remember {
        navController.previousBackStackEntry?.savedStateHandle?.get<String>("presetBrokerId").also {
            navController.previousBackStackEntry?.savedStateHandle?.set<String?>("presetBrokerId", null)
        }
    }
    val presetTopic = remember {
        navController.previousBackStackEntry?.savedStateHandle?.get<String>("presetTopic").also {
            navController.previousBackStackEntry?.savedStateHandle?.set<String?>("presetTopic", null)
        }
    }

    var panelType by remember(existing) {
        mutableStateOf(
            when (existing) {
                is Panel.Toggle -> "Toggle"
                is Panel.Button -> "Button"
                else -> "Sensor"
            }
        )
    }
    var selectedBrokerId by remember(existing) {
        mutableStateOf(existing?.brokerId ?: presetBrokerId ?: config.brokers.firstOrNull()?.id ?: "")
    }
    var label by remember(existing) { mutableStateOf(existing?.label ?: "") }
    // The cluster this panel starts out in - its own when editing, or the one whose "+" was tapped.
    // The field below edits a name, but the panel is saved against a cluster id (see the save
    // handler): leaving the name as-is keeps this exact cluster even if another one shares its name.
    val originalClusterId = remember(existing) { existing?.clusterId ?: presetClusterId ?: "" }
    val originalClusterName = remember(existing, config) {
        config.groups.find { it.id == groupId }?.clusterName(originalClusterId).orEmpty()
    }
    var clusterName by remember(existing) { mutableStateOf(originalClusterName) }
    var displayOrderText by remember(existing) {
        mutableStateOf(existing?.displayOrder?.takeIf { it != Int.MAX_VALUE }?.toString() ?: "")
    }
    var icon by remember(existing) {
        mutableStateOf(
            when (existing) {
                is Panel.Sensor -> existing.icon
                is Panel.Toggle -> existing.icon
                is Panel.Button -> existing.icon
                else -> TileIcon.GAUGE
            }
        )
    }

    // Sensor fields
    var topic by remember(existing) { mutableStateOf((existing as? Panel.Sensor)?.topic ?: presetTopic ?: "") }
    var jsonPath by remember(existing) { mutableStateOf((existing as? Panel.Sensor)?.jsonPath ?: "") }
    var unit by remember(existing) { mutableStateOf((existing as? Panel.Sensor)?.unit ?: "") }
    var decimalsText by remember(existing) {
        mutableStateOf(((existing as? Panel.Sensor)?.decimals ?: 0).toString())
    }
    // Blank = an ordinary reading; see Panel.Sensor.tankCapacity.
    var tankCapacityText by remember(existing) {
        mutableStateOf((existing as? Panel.Sensor)?.tankCapacity?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }
    var idealRangeTopic by remember(existing) {
        mutableStateOf((existing as? Panel.Sensor)?.idealRangeTopic ?: "")
    }
    var idealMinPath by remember(existing) {
        mutableStateOf((existing as? Panel.Sensor)?.idealMinPath ?: "min")
    }
    var idealMaxPath by remember(existing) {
        mutableStateOf((existing as? Panel.Sensor)?.idealMaxPath ?: "max")
    }
    var editableValue by remember(existing) {
        mutableStateOf((existing as? Panel.Sensor)?.editable ?: false)
    }

    // Toggle fields
    var commandTopic by remember(existing) {
        mutableStateOf(
            (existing as? Panel.Toggle)?.commandTopic ?: (existing as? Panel.Button)?.commandTopic
                ?: presetTopic ?: ""
        )
    }
    var onPayload by remember(existing) { mutableStateOf((existing as? Panel.Toggle)?.onPayload ?: "ON") }
    var offPayload by remember(existing) { mutableStateOf((existing as? Panel.Toggle)?.offPayload ?: "OFF") }
    var stateTopic by remember(existing) { mutableStateOf((existing as? Panel.Toggle)?.stateTopic ?: "") }
    var stateJsonPath by remember(existing) {
        mutableStateOf((existing as? Panel.Toggle)?.stateJsonPath ?: "")
    }

    // Button field
    var buttonPayload by remember(existing) { mutableStateOf((existing as? Panel.Button)?.payload ?: "") }

    // Suggestions for the topic and JSON field boxes, from what this broker has already sent.
    // derivedStateOf so a busy broker's every message doesn't recompose the form - only a new topic
    // (or a changed set of fields) does.
    val payloadsState = app.connectionManager.latestPayloads.collectAsState()
    val knownTopics by remember(selectedBrokerId) {
        derivedStateOf {
            val prefix = "$selectedBrokerId|"
            payloadsState.value.keys.filter { it.startsWith(prefix) }.map { it.removePrefix(prefix) }.sorted()
        }
    }
    // Zigbee2MQTT takes commands on "<device>/set" - offer that for every device topic seen.
    val commandTopicSuggestions by remember {
        derivedStateOf {
            knownTopics.filterNot { it.endsWith("/app") || it.endsWith("/set") || it.contains("/bridge") }
                .map { "$it/set" } + knownTopics
        }
    }
    @Composable
    fun fieldsOf(fieldTopic: String): List<String> {
        val fields by remember(selectedBrokerId, fieldTopic) {
            derivedStateOf {
                payloadsState.value["$selectedBrokerId|${fieldTopic.trim()}"]?.let { JsonPath.fieldPaths(it) } ?: emptyList()
            }
        }
        return fields
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (isEditing) R.string.panel_edit_title else R.string.panel_add_title)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                }
            )
        },
        bottomBar = {
            if (config.brokers.isNotEmpty()) {
                Button(
                    onClick = {
                        val displayOrderValue = displayOrderText.toIntOrNull() ?: Int.MAX_VALUE
                        // Renaming the cluster an existing panel already belongs to renames that
                        // cluster (every member follows); otherwise a typed name joins the
                        // group's existing cluster of that name, or starts a new one.
                        val renamingOwnCluster = isEditing && existing.clusterId.isNotBlank() &&
                            clusterName.isNotBlank() && clusterName != originalClusterName
                        val [clusterId, newCluster] = when {
                            clusterName.isBlank() -> "" to null
                            originalClusterId.isNotBlank() && clusterName == originalClusterName -> originalClusterId to null
                            renamingOwnCluster -> existing.clusterId to null
                            else -> app.configRepository.clusterForName(groupId, clusterName)
                        }
                        // On save rather than while typing the field, so a tile retyped before
                        // this check existed is fixed just by opening and saving it.
                        val retargetedTopic = if (panelType == "Sensor") liveReadingTopicFor(app, selectedBrokerId, topic, jsonPath) else null
                        val panel: Panel = when (panelType) {
                            "Sensor" -> Panel.Sensor(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                label = label.ifBlank { "Sensor" },
                                brokerId = selectedBrokerId,
                                topic = retargetedTopic ?: topic,
                                jsonPath = jsonPath,
                                unit = unit,
                                icon = icon,
                                idealRangeTopic = idealRangeTopic,
                                idealMinPath = idealMinPath,
                                idealMaxPath = idealMaxPath,
                                editable = editableValue && retargetedTopic == null,
                                clusterId = clusterId,
                                displayOrder = displayOrderValue,
                                decimals = decimalsText.toIntOrNull() ?: 0,
                                tankCapacity = tankCapacityText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
                            )
                            "Toggle" -> Panel.Toggle(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                label = label.ifBlank { "Toggle" },
                                brokerId = selectedBrokerId,
                                commandTopic = commandTopic,
                                onPayload = onPayload,
                                offPayload = offPayload,
                                stateTopic = stateTopic,
                                stateJsonPath = stateJsonPath,
                                icon = icon,
                                clusterId = clusterId,
                                displayOrder = displayOrderValue
                            )
                            else -> Panel.Button(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                label = label.ifBlank { "Button" },
                                brokerId = selectedBrokerId,
                                commandTopic = commandTopic,
                                payload = buttonPayload,
                                icon = icon,
                                clusterId = clusterId,
                                displayOrder = displayOrderValue
                            )
                        }
                        if (isEditing) {
                            app.configRepository.updatePanel(groupId, panel, newCluster)
                            if (existing.label != panel.label) {
                                pushLabelUpdateIfAutoConfigured(app, panel)
                            }
                            pushPanelDetailsIfAutoConfigured(app, existing, panel)
                            if (renamingOwnCluster) {
                                val renamedPanelIds = config.groups.find { it.id == groupId }
                                    ?.panels?.filter { it.clusterId == existing.clusterId }?.map { it.id }
                                    ?: emptyList()
                                app.configRepository.renameCluster(groupId, existing.clusterId, clusterName)
                                pushClusterRenameForAutoConfiguredDevices(
                                    app, renamedPanelIds, originalClusterName, clusterName
                                )
                            } else if (clusterId.isNotBlank() && clusterId != existing.clusterId) {
                                // Moved into a different (existing or brand-new) cluster - same
                                // payload push as dragging it there on the Home screen.
                                pushPanelClusterOverrideIfAutoConfigured(app, panel, clusterName, clusterId)
                            }
                        } else {
                            app.configRepository.addPanelToGroup(groupId, panel, newCluster)
                        }
                        // Backfills a "/app" for this panel's (possibly just-created, possibly
                        // just-renamed) cluster if its topic doesn't already have one - see
                        // AutoConfigPush's own doc. A no-op for a standalone (blank-cluster) panel,
                        // or one whose cluster already has a config topic.
                        if (clusterId.isNotBlank()) {
                            publishAppTopicForClusterIfMissing(app, groupId, clusterId)
                        }
                        // Signal back to HomeScreen where to scroll: the group (which gets its
                        // content composed) and then the saved panel's own cluster card, for an
                        // edit as well as an add - otherwise it was left at the top of the group.
                        // Read back from the saved config, since saving may have moved the panel
                        // into another cluster.
                        val savedClusterKey = app.configRepository.config.value.groups
                            .find { it.id == groupId }?.panels?.find { it.id == panel.id }?.clusterKey
                            ?: panel.clusterKey
                        navController.previousBackStackEntry?.savedStateHandle?.let { handle ->
                            handle["scrollToGroupId"] = groupId
                            handle["scrollToClusterKey"] = "$groupId::$savedClusterKey"
                        }
                        navController.popBackStack()
                    },
                    enabled = selectedBrokerId.isNotBlank() &&
                        (if (panelType == "Sensor") topic.isNotBlank() else commandTopic.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) { Text(stringResource(if (isEditing) R.string.common_save else R.string.common_add)) }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (config.brokers.isEmpty()) {
                Text(stringResource(R.string.panel_no_broker))
            } else {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = panelType == "Sensor",
                        onClick = { if (!isEditing) panelType = "Sensor" },
                        shape = SegmentedButtonDefaults.itemShape(0, 3)
                    ) { Text(stringResource(R.string.panel_type_sensor)) }
                    SegmentedButton(
                        selected = panelType == "Toggle",
                        onClick = { if (!isEditing) panelType = "Toggle" },
                        shape = SegmentedButtonDefaults.itemShape(1, 3)
                    ) { Text(stringResource(R.string.panel_type_toggle)) }
                    SegmentedButton(
                        selected = panelType == "Button",
                        onClick = { if (!isEditing) panelType = "Button" },
                        shape = SegmentedButtonDefaults.itemShape(2, 3)
                    ) { Text(stringResource(R.string.panel_type_button)) }
                }
                if (isEditing) {
                    Text(
                        stringResource(R.string.panel_type_locked),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(16.dp))
                var brokerExpanded by remember { mutableStateOf(false) }
                val selectedBrokerName = config.brokers.find { it.id == selectedBrokerId }?.name ?: ""
                ExposedDropdownMenuBox(expanded = brokerExpanded, onExpandedChange = { brokerExpanded = it }) {
                    OutlinedTextField(
                        readOnly = true,
                        value = selectedBrokerName,
                        onValueChange = {},
                        label = { Text(stringResource(R.string.terminal_broker)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = brokerExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = brokerExpanded, onDismissRequest = { brokerExpanded = false }) {
                        config.brokers.forEach { b ->
                            DropdownMenuItem(text = { Text(b.name) }, onClick = {
                                selectedBrokerId = b.id
                                brokerExpanded = false
                            })
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.panel_label)) },
                    keyboardOptions = nameKeyboardOptions(),
                    modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                )

                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = clusterName,
                    onValueChange = { clusterName = it },
                    label = { Text(stringResource(R.string.panel_cluster)) },
                    placeholder = { Text(stringResource(R.string.panel_cluster_hint)) },
                    keyboardOptions = nameKeyboardOptions(),
                    modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                )

                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = displayOrderText,
                    onValueChange = { displayOrderText = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.panel_order)) },
                    placeholder = { Text(stringResource(R.string.panel_order_hint)) },
                    keyboardOptions = tvAwareKeyboardOptions(KeyboardOptions(keyboardType = KeyboardType.Number)),
                    modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                )

                Spacer(Modifier.height(16.dp))
                var iconExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = iconExpanded, onExpandedChange = { iconExpanded = it }) {
                    OutlinedTextField(
                        readOnly = true,
                        value = icon.name,
                        onValueChange = {},
                        label = { Text(stringResource(R.string.panel_icon)) },
                        leadingIcon = { Icon(iconFor(icon), contentDescription = null) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = iconExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = iconExpanded, onDismissRequest = { iconExpanded = false }) {
                        TileIcon.entries.sortedBy { it.name }.forEach { ic ->
                            DropdownMenuItem(
                                text = { Text(ic.name) },
                                leadingIcon = { Icon(iconFor(ic), contentDescription = null) },
                                onClick = { icon = ic; iconExpanded = false }
                            )
                        }
                    }
                }

                when (panelType) {
                    "Sensor" -> {
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = topic,
                            suggestions = knownTopics,
                            onValueChange = { topic = it },
                            label = { Text(stringResource(R.string.panel_topic)) },
                            placeholder = { Text(stringResource(R.string.panel_topic_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = jsonPath,
                            suggestions = fieldsOf(topic),
                            onValueChange = { newPath ->
                                val oldPath = jsonPath
                                jsonPath = newPath
                                // Anything still at the old field's suggested default follows the
                                // new field (e.g. a duplicated soil sensor's "moisture_min" tile
                                // retyped to "illuminance" picks up "lx" and the light icon) -
                                // something the user has customised is left alone.
                                if (oldPath.isNotBlank() && label == SensorDiscovery.suggestedLabel(oldPath)) {
                                    label = SensorDiscovery.suggestedLabel(newPath)
                                }
                                if (unit == SensorDiscovery.suggestedUnit(oldPath)) unit = SensorDiscovery.suggestedUnit(newPath)
                                if (icon == SensorDiscovery.suggestedIcon(oldPath)) icon = SensorDiscovery.suggestedIcon(newPath)
                                if (decimalsText == SensorDiscovery.suggestedDecimals(oldPath).toString()) {
                                    decimalsText = SensorDiscovery.suggestedDecimals(newPath).toString()
                                }
                            },
                            label = { Text(stringResource(R.string.panel_json_field)) },
                            placeholder = { Text(stringResource(R.string.panel_json_field_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text(stringResource(R.string.panel_unit)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = decimalsText,
                            onValueChange = { decimalsText = it.filter { c -> c.isDigit() } },
                            label = { Text(stringResource(R.string.panel_decimals)) },
                            placeholder = { Text(stringResource(R.string.panel_decimals_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(KeyboardOptions(keyboardType = KeyboardType.Number)),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = tankCapacityText,
                            onValueChange = { tankCapacityText = it },
                            label = { Text(stringResource(R.string.panel_tank_capacity)) },
                            placeholder = { Text(stringResource(R.string.panel_tank_capacity_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(KeyboardOptions(keyboardType = KeyboardType.Number)),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.panel_editable))
                                Text(
                                    stringResource(R.string.panel_editable_detail),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Switch(checked = editableValue, onCheckedChange = { editableValue = it })
                        }
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = idealRangeTopic,
                            suggestions = knownTopics,
                            onValueChange = { idealRangeTopic = it },
                            label = { Text(stringResource(R.string.panel_ideal_topic)) },
                            placeholder = { Text(stringResource(R.string.panel_ideal_topic_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        if (idealRangeTopic.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                SuggestingTextField(
                                    value = idealMinPath,
                                    suggestions = fieldsOf(idealRangeTopic),
                                    onValueChange = { idealMinPath = it },
                                    label = { Text(stringResource(R.string.panel_min_field)) },
                                    keyboardOptions = tvAwareKeyboardOptions(),
                                    modifier = Modifier.weight(1f).clearFocusOnBack()
                                )
                                Spacer(Modifier.width(8.dp))
                                SuggestingTextField(
                                    value = idealMaxPath,
                                    suggestions = fieldsOf(idealRangeTopic),
                                    onValueChange = { idealMaxPath = it },
                                    label = { Text(stringResource(R.string.panel_max_field)) },
                                    keyboardOptions = tvAwareKeyboardOptions(),
                                    modifier = Modifier.weight(1f).clearFocusOnBack()
                                )
                            }
                            Text(
                                stringResource(R.string.panel_min_max_help),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            stringResource(R.string.panel_ideal_help),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    "Toggle" -> {
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = commandTopic,
                            suggestions = commandTopicSuggestions,
                            onValueChange = { commandTopic = it },
                            label = { Text(stringResource(R.string.panel_command_topic)) },
                            placeholder = { Text(stringResource(R.string.panel_command_topic_hint_toggle)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = onPayload,
                                onValueChange = { onPayload = it },
                                label = { Text(stringResource(R.string.panel_on_payload)) },
                                keyboardOptions = tvAwareKeyboardOptions(),
                                modifier = Modifier.weight(1f).clearFocusOnBack()
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = offPayload,
                                onValueChange = { offPayload = it },
                                label = { Text(stringResource(R.string.panel_off_payload)) },
                                keyboardOptions = tvAwareKeyboardOptions(),
                                modifier = Modifier.weight(1f).clearFocusOnBack()
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = stateTopic,
                            suggestions = knownTopics,
                            onValueChange = { stateTopic = it },
                            label = { Text(stringResource(R.string.panel_state_topic)) },
                            placeholder = { Text(stringResource(R.string.panel_state_topic_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = stateJsonPath,
                            suggestions = fieldsOf(stateTopic),
                            onValueChange = { stateJsonPath = it },
                            label = { Text(stringResource(R.string.panel_state_field)) },
                            placeholder = { Text(stringResource(R.string.panel_state_field_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                    }
                    else -> {
                        // Button
                        Spacer(Modifier.height(16.dp))
                        SuggestingTextField(
                            value = commandTopic,
                            suggestions = commandTopicSuggestions,
                            onValueChange = { commandTopic = it },
                            label = { Text(stringResource(R.string.panel_command_topic)) },
                            placeholder = { Text(stringResource(R.string.panel_command_topic_hint_button)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Spacer(Modifier.height(16.dp))
                        OutlinedTextField(
                            value = buttonPayload,
                            onValueChange = { buttonPayload = it },
                            label = { Text(stringResource(R.string.panel_payload)) },
                            placeholder = { Text(stringResource(R.string.panel_payload_hint)) },
                            keyboardOptions = tvAwareKeyboardOptions(),
                            modifier = Modifier.fillMaxWidth().clearFocusOnBack()
                        )
                        Text(
                            stringResource(R.string.panel_button_help),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                if (existing != null) {
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.panel_delete)) }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showDeleteConfirm && existing != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(stringResource(R.string.panel_delete_title)) },
            text = { Text(stringResource(R.string.panel_delete_text, existing.label)) },
            confirmButton = {
                TextButton(onClick = {
                    val devicesBefore = app.configRepository.config.value.autoConfiguredDevices
                    // Must run before removePanel - it resolves existing's index among the
                    // device's still-intact local panels (see its own doc).
                    pushPanelRemovalIfAutoConfigured(app, existing)
                    app.configRepository.removePanel(groupId, existing.id)
                    clearRetainedAppTopicsForOrphanedDevices(app, devicesBefore)
                    showDeleteConfirm = false
                    navController.popBackStack()
                }) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

/**
 * The live sensor topic a Sensor tile on [topic] should read [path] from instead, or null to leave
 * it be. A min/max threshold tile reads its cluster's "<topic>/app" config topic, not the live
 * sensor topic - retyping its field to a live reading (e.g. "illuminance") left it on "/app",
 * where that field never appears, so it sat on "--" forever. Moved unless the field is actually
 * on "/app" or is itself a "_min"/"_max" threshold. Doesn't wait for the sensor topic to have
 * published: soil sensors in particular can go a long while between reports.
 */
private fun liveReadingTopicFor(app: Z2mDashApplication, brokerId: String, topic: String, path: String): String? {
    if (!topic.endsWith("/app") || path.isBlank() || path.endsWith("_min") || path.endsWith("_max")) return null
    val appPayload = app.connectionManager.latestPayloads.value["$brokerId|$topic"]
    if (appPayload?.let { JsonPath.extract(it, path) } != null) return null
    return topic.removeSuffix("/app")
}
