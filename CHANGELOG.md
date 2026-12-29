# Changelog

All notable user-facing changes to Z2M Dash, oldest first. Generated from
`metadata/en-US/changelogs/<versionCode>.txt`; dates are when each versionCode
first appeared in `app/build.gradle.kts` (or when its changelog was added).

## 0.0.1 (versionCode 1) – 2026-08-22

- First version: MQTT brokers over TCP, SSL, WS and WSS, with collapsible groups of sensor and toggle tiles.
- Optional background connection, and configuration export/import as a plain JSON file.

## 0.0.3 (versionCode 3) – 2026-08-24

- Initial release.

## 0.0.4 (versionCode 4) – 2026-08-24

- MQTT backups are now timestamped, so you can keep several and pick which one to restore.
- Added "Scan for Backups" to find the backups stored on a broker.

## 0.0.5 (versionCode 5) – 2026-08-25

- Added a Terminal tab showing recent messages from every broker.
- MQTT backups no longer include broker details, and restoring one keeps the brokers already on your device.
- MQTT backups can now be deleted from the app.
- Clusters now sit side by side when the screen is wide enough.

## 0.0.6 (versionCode 6) – 2026-08-25

- Backup/restore via a retained MQTT message, with optional encryption using a broker's own password
- Presence/occupancy sensor tiles
- Illuminance sensor icon support

## 0.0.7 (versionCode 7) – 2026-08-25

- Smoke alerts: watches every MQTT payload for "smoke": true, no per-device setup needed
- New Terminal screen: a live, filterable log of MQTT messages
- Momentary button panels, e.g. for blind-motor STOP commands
- Drag-to-reorder on the Groups screen
- Removed the unused Scripts tab

## 0.0.8 (versionCode 8) – 2026-08-28

- Per-field decimal places for auto-configured sensor panels
- Various small UI polish and code quality fixes

## 0.0.9 (versionCode 9) – 2026-08-28

- New Alarm/Alert screen with a test-notification button
- Backup & Restore moved to its own screen: brokers-only export/restore, optional encryption
- Group reordering and renaming moved directly onto the dashboard; the separate Groups screen is gone

## 0.0.10 (versionCode 10) – 2026-08-29

- No user-facing changes - internal versioning/metadata housekeeping only.

## 0.0.11 (versionCode 11) – 2026-08-29

- No user-facing changes - licence file update and metadata housekeeping only.

## 0.0.12 (versionCode 12) – 2026-08-29

- No user-facing app changes - store listing description update and version housekeeping only.

## 0.0.13 (versionCode 13) – 2026-08-29

- New monochrome launcher icon (Android 13+ themed icons)
- Manual reconnect button per broker
- Custom smoke-alert notification sound, distinct from other system alerts

## 0.0.14 (versionCode 14) – 2026-08-30

- Brokers-only backup files are now named to say so
- Various under-the-hood code quality and reliability fixes

## 0.0.15 (versionCode 15) – 2026-08-30

- No user-facing changes - a build configuration fix, removing an unnecessary metadata block from the package for F-Droid compatibility.

## 0.0.16 (versionCode 16) – 2026-08-31

- Sensor tiles now default to whole numbers (0 decimal places) instead of 1, except temperature fields, which still default to 1 decimal place
- Added a proper store-listing icon

## 0.0.17 (versionCode 17) – 2026-09-02

- Backup encryption now prompts for a dedicated password of your choosing, instead of using a broker's own password - it's remembered for next time
- Encryption is now available for brokers-only exports too, not just full configuration backups

## 0.0.18 (versionCode 18) – 2026-09-10

- Group headers now stay pinned at the top while scrolling through a long group's clusters
- Sensor data over an hour old now shows in red with a warning icon, so stale readings are easy to spot
- Fixed a layout bug in landscape where clusters wouldn't pack side-by-side correctly

## 0.0.19 (versionCode 19) – 2026-09-17

- Added Android TV support: appears on the TV's own launcher, full remote D-pad navigation throughout the app, and a side navigation rail in place of the phone's bottom bar
- Added a "Permit Join" toggle, on each broker's edit screen and right on the Home screen, to open your Zigbee network to new devices - with router/coordinator suggestions and a live countdown
- Added a "Tile & Cluster Width" slider in Settings to resize tiles, and a "Blink Warnings" setting for out-of-range sensor alerts
- Added "Import via code" for securely receiving a broker's settings, and an "Auto-Accept Discovered Devices" setting per broker
- Fixed reordering clusters/panels not syncing reliably when running the app on more than one phone against the same broker
- Fixed deleting a broker leaving orphaned panels behind, and added a "Clean Up Orphaned Data" option for any left over from before this fix
- Fixed "Background Work" (off) not actually stopping broker connections, and added a check on resume that reconnects if a connection quietly died in the background
- Fixed a sensor tile's value getting cut off on narrow tiles, and a cluster's 3rd column clipping its tile content
- Performance: faster cold start, and tiles no longer redraw on every unrelated incoming MQTT message

## 0.0.20 (versionCode 20) – 2026-09-20

- Code clean-up and library updates, no user-facing changes.

## 0.0.21 (versionCode 21) – 2026-09-22

- Editing a tile's cluster name now renames it for every tile that shared the old name.
- The "Import via code" service has moved to sync.odiousapps.com.

## 0.0.22 (versionCode 22) – 2026-09-22

- Release builds are now optimised. No other changes.

## 0.0.23 (versionCode 23) – 2026-09-22

- Updated the credential sync/pairing service address to sync.odiousapps.com.
- Editing a tile's cluster name now renames it for every tile that shared the old name, instead of just that one tile.
- Fixed a crash when restoring a backup on the Google Play build.
- Fixed brokers using WebSocket (ws/wss) getting stuck on "Connecting" on the Google Play build.
- You can now long-press-drag a cluster's caption onto another group to move it there, not just reorder it within its own group.

## 0.0.24 (versionCode 24) – 2026-09-22

- Renaming a cluster/tile label, or moving a cluster to a different group, now updates the owning device's retained "/app" message too (auto-configured devices only) - not just the local config, so the change survives the device's next config republish.

## 0.0.25 (versionCode 25) – 2026-09-22

- Fixed auto-configured devices that declare the same sensor field twice (e.g. a shared reading shown once per outlet) getting their tiles merged together and unable to be independently drag-reordered.

## 0.0.26 (versionCode 26) – 2026-09-22

- Fixed auto-configured toggle/button tiles that share a command topic (e.g. two outlets on the same device) also getting merged together and unable to be independently drag-reordered.

## 0.0.27 (versionCode 27) – 2026-09-22


## 0.0.28 (versionCode 28) – 2026-09-22

- You can now drag a tile out of a shared cluster card into its own independent card, instead of only being able to reorder it among the tiles it's stuck sharing a card with.

## 0.0.29 (versionCode 29) – 2026-09-22

- Added a duplicate button to cluster cards - clones every tile in the cluster into a new one, with a dialog to retarget the topic and rename the cluster in one step, instead of adding each tile again from scratch.

## 0.0.30 (versionCode 30) – 2026-09-23

- Sensor tiles that hold a fixed preference rather than a live reading (e.g. a soil moisture min/max threshold) can now be marked "Editable value" in their panel edit screen - tapping the tile then lets you type a new number, which republishes to that tile's own topic/field (including the device's "/app" config, when that's where the value lives), so it survives future reconciliation.

## 0.0.31 (versionCode 31) – 2026-09-23

- Dragging a tile, cluster, or group now shows an "Undo" prompt at the bottom of the screen, in case the drag was accidental. How long it stays up is configurable in Settings (default 10s, 0 turns it off).

## 0.0.32 (versionCode 32) – 2026-09-23

- Any change that gives a tile or cluster a new home - duplicating a cluster, adding or re-clustering a panel, dragging a tile out to its own cluster, or dragging a cluster to a new position or group - now publishes a retained "/app" config for it if one doesn't already exist, so it's a real, shareable device config (visible to other phones on the broker, and editable the same way as any other auto-configured cluster) instead of only existing in this phone's local config.

## 0.0.33 (versionCode 33) – 2026-09-23

- Fixed deleting a panel, cluster, or group that owned an auto-published "/app" config: it now clears that retained message on the broker too, instead of the deleted cluster immediately reappearing once the broker echoed the old config back.

## 0.0.34 (versionCode 34) – 2026-09-23

- Reordering top-level dashboard groups (not just clusters within a group) now syncs to every device's "/app" config on the broker, so other phones sharing the same broker pick up the new group order too.

## 0.0.35 (versionCode 35) – 2026-09-23

- Fixed dashboard group order sometimes coming back different after wiping app data and re-adding devices: groups now reliably rebuild in the order their "/app" configs declare, regardless of what order the broker happens to redeliver them in.
- Fixed a deleted panel (e.g. one of several tiles duplicated from an auto-published device) sometimes reappearing after editing another panel in the same cluster: deleting a panel now also removes it from that device's own "/app" config, instead of leaving it to get silently rebuilt.

## 0.0.36 (versionCode 36) – 2026-09-23

- Fixed several other panel edits (unit, icon, decimal places, ideal-range topic, and for toggles/buttons: command topic, on/off payload, state topic) on an auto-published device's panel silently reverting the next time that device's config gets reconciled - these are now saved into its "/app" config too, the same as label and cluster already were.

## 0.0.37 (versionCode 37) – 2026-09-23

- Added a "+" button next to each cluster's delete icon, to add another tile straight into that cluster - prefilled with its broker and base topic, instead of only being able to add panels via the group header and typing the cluster name to match.

## 0.0.38 (versionCode 38) – 2026-09-23

- Added many more tile icons (door/window contact, lock, water leak, smoke, gas, vibration, air quality, siren, warning, button, outlet, energy, colour light, cover/blind, climate, fan, router, valve, doorbell, water tap) to better represent the wide range of Zigbee device types.
- The Discover screen now auto-suggests a more fitting icon and unit for these device types when adding a panel.

## 0.0.39 (versionCode 39) – 2026-09-23

- Added a countdown timer icon (a clock face), used for devices/fields with a countdown feature instead of falling back to the generic gauge icon.
- The icon picker on the Add/Edit Panel screen now shows each icon next to its name, sorted alphabetically.

## 0.0.40 (versionCode 40) – 2026-09-25

- Fixed dragging groups and clusters: the drop target no longer drifts, and the list scrolls when you drag near the top or bottom of the screen.
- Dropping a cluster now names the group it landed in and scrolls to it.
- Added a "collapse/expand all groups" button next to "Add group".

## 0.0.41 (versionCode 41) – 2026-09-25

- Fixed dragging groups/clusters to reorder them: the drop target no longer drifts wildly the further you drag, the list auto-scrolls near the top/bottom of the screen, and a drag that gets stuck now recovers on its own instead of needing a restart.
- Dropping a cluster now names which group it landed in and scrolls straight to it, and dropping onto a group's own label moves it to the front of that group instead of doing nothing.
- Added a "collapse/expand all groups" button next to "Add group", for quickly tidying up a long Home screen.

## 0.0.42 (versionCode 42) – 2026-09-25

- Added watering alerts: vibrates and plays a short chime when a moisture sensor's reading rises up through the middle of its ideal range, so you can tell when a plant's had enough water without watching the screen. On by default, with a new "Watering Alerts" toggle and test button under Settings > Alarm/Alert to turn it off.
- Blink Warnings (the pulsing sensor-tile alert) now defaults to off instead of on - turn it back on under Settings if you preferred the pulsing.

## 0.0.43 (versionCode 43) – 2026-09-25

- Fixed the new watering alert chime being barely audible even at max volume - it's now at a comparable level to the smoke alarm sound, just noticeably softer.

## 0.0.44 (versionCode 44) – 2026-09-25

- The watering alert now only fires once moisture has genuinely risen by at least 5% from its recent low, rather than on any tiny increase - cuts down on false alerts from ordinary sensor noise.

## 0.0.45 (versionCode 45) – 2026-09-25

- The watering alert is now much louder: it plays through the phone's alarm volume (like the smoke alert) instead of the quieter notification volume, and the chime itself is a fuller double-ding at close to full volume - meant to be heard without having to hold or check the phone while watering.

## 0.0.46 (versionCode 46) – 2026-09-26

- Fixed a TV remote bug on the Add/Edit Broker screen where focusing the Protocol dropdown could get stuck, unable to move down to the rest of the form.

## 0.0.47 (versionCode 47) – 2026-09-26

- No user-facing changes - internal versioning/metadata housekeeping only.

## 0.0.48 (versionCode 48) – 2026-09-27

- Broker connection failures (wrong host, unreachable network, etc.) are now logged on the Terminal tab with a reason, instead of the Brokers screen sometimes just being stuck on "CONNECTING" with no explanation.
- Fixed a bug where a broker that reconnected automatically in the background could stay silently unsubscribed from its topics.

## 0.0.49 (versionCode 49) – 2026-09-27

- Fixed a TV remote bug where pressing Left on the main screen often couldn't reach the side menu (Home/Terminal/Settings) once scrolled down past the first group - it only worked near the very top of the screen before.

## 0.0.50 (versionCode 50) – 2026-09-27

- Fixed a TV remote annoyance on the Add/Edit Broker screen where the on-screen keyboard popped up automatically just from moving between text fields with the remote - it now only opens once you press OK on a field.

## 0.0.51 (versionCode 51) – 2026-09-28

- Fixed dragging a cluster to reorder or move it: the drop target now registers anywhere over the target cluster's card, not just near its centre.

## 0.0.52 (versionCode 52) – 2026-09-28

- No user-facing changes - internal versioning housekeeping only.

## 0.0.53 (versionCode 53) – 2026-09-28

- Fixed cluster drag-and-drop: the drop target now tracks the whole card instead of just its centre, a long drag no longer freezes partway through, and moving a cluster to another group now lands it exactly where you dropped it instead of always at the end.
- Added app version info to the About section in Settings.

## 0.0.54 (versionCode 54) – 2026-09-28

- Fixed watering alert notifications not naming which plant/sensor reached its target moisture level.

## 0.0.55 (versionCode 55) – 2026-09-28

- Fixed watering alert notifications sometimes firing right after app startup for a plant that wasn't actually just watered.

## 0.0.56 (versionCode 56) – 2026-09-28

- Added a search button for finding a cluster by name and jumping straight to it, wherever it is on the dashboard.

## 0.0.57 (versionCode 57) – 2026-09-28

- Added a way to see every sensor that hasn't reported in the last hour, with a tap to jump straight to it.

## 0.0.58 (versionCode 58) – 2026-09-28

- Dragging a panel onto an existing cluster now adds it to that cluster, in same group or a different one - previously a panel could only be split out of a cluster, not added into one.

## 0.0.59 (versionCode 59) – 2026-09-28

- The "sensors not reporting recently" list now shows stale sensors grouped by group and cluster, the same way they normally appear on the dashboard, instead of a plain list.

## 0.0.60 (versionCode 60) – 2026-09-28

- Replaced the "sensors not reporting recently" dialog with a toggle button that filters the dashboard itself down to just the clusters and sensors that haven't reported in the last hour.

## 0.0.61 (versionCode 61) – 2026-09-29

- Added low battery alerts: notifies (naming the cluster) when any device reports a battery level at or below 20%, with its own toggle and test button in Alarm/Alert settings.

## 0.0.62 (versionCode 62) – 2026-09-29

- Fixed the "only sensors not reporting recently" toggle resetting to off whenever the screen rotates.

## 0.0.63 (versionCode 63) – 2026-09-29

- Made the dashboard's floating action buttons easier to use with a TV remote: larger targets, more spacing between them, and a visible focus ring so it's clear which one is currently selected.

## 0.0.64 (versionCode 64) – 2026-09-29

- Fixed pressing OK on a toggle/button tile's remote sometimes opening its edit screen instead of triggering the switch or button - the focus ring now hugs whichever control actually has focus instead of the whole tile, so it's clear which one OK will activate.

## 0.0.65 (versionCode 65) – 2026-09-29

- Added a "Force Upload New Copy" option to the group edit dialog, to republish every cluster/panel in a group's device config from this phone's current settings - useful for fixing a broker that's drifted out of sync with another phone.

## 0.0.66 (versionCode 66) – 2026-09-29

- Added a "change topic" option per cluster, to move just that cluster onto a new MQTT topic (e.g. after splitting a Zigbee network) without affecting any other cluster.

## 0.0.67 (versionCode 67) – 2026-09-29

- The broker screen's base topic field now accepts a comma-separated list, so one broker can watch multiple Zigbee2MQTT namespaces at once (e.g. after splitting a network across two bridges) - each gets its own Permit Join toggle on the dashboard.

## 0.0.68 (versionCode 68) – 2026-09-29

- Reworked Permit Join into a single dashboard bar - tap it to pick any base topic (across every broker) and a router to target, all from one dialog, without visiting the broker screen. Removed the old per-broker Permit Join section from the broker edit screen.

## 0.0.69 (versionCode 69) – 2026-09-29

- Fixed changing a cluster's topic resetting any editable value stored there (e.g. a moisture min/max threshold) - it's now copied across to the new topic instead of being left behind.

## 0.0.70 (versionCode 70) – 2026-09-29

- Auto-discovered "min"/"max" threshold fields (e.g. moisture_min/max) are now editable by default, instead of needing that switched on manually for every device.

## 0.0.71 (versionCode 71) – 2026-09-29

- Fixed a watering alert notification sometimes firing just from editing a moisture threshold (min/max), even though the actual moisture reading hadn't changed at all.

## 0.0.72 (versionCode 72) – 2026-09-29

- Fixed a cluster jumping to the end of its group after editing an editable value (e.g. a moisture threshold) - re-publishing a device's config (via Force Upload or a topic change) was silently resetting its order tracking, making the next unrelated edit look like a brand new, unordered device.

## 0.0.73 (versionCode 73) – 2026-09-29

- Low battery alerts now re-notify as a battery keeps dropping, but only once it's moved by at least another 5% since the last alert, instead of repeating for every message reporting nearly the same level.

## 0.0.74 (versionCode 74) – 2026-09-29

- Fixed low battery notifications showing the Zigbee friendly name instead of the cluster name for a device whose dashboard panels use a "/app" companion topic rather than its raw sensor topic.

## 0.0.75 (versionCode 75) – 2026-09-29

- Fixed a watering alert that could fire incorrectly when only editing a moisture threshold, even if the reading had actually dropped, rather than genuinely risen by 5% or more.

## 0.0.76 (versionCode 76) – 2026-09-29

- Low battery notifications now show the battery percentage.

## 0.0.77 (versionCode 77) – 2026-09-29

- The Permit Join bar now shows a countdown and has its own toggle switch again, so it can be flicked on/off directly using its already-saved settings without opening the picker dialog.

## 0.0.78 (versionCode 78) – 2026-09-29

- Fixed changing a cluster's topic duplicating every one of its panels instead of just carrying its saved threshold values across to the new topic.

## 0.0.79 (versionCode 79) – 2026-09-29

- Fixed changing a panel's topic on the Edit Panel screen (and "Force Upload New Copy") sometimes duplicating every panel in its cluster.

## 0.0.80 (versionCode 80) – 2026-09-29

- Fixed a watering alert firing almost every time the app restarts - a stale cached reading loaded before the broker reconnects was being compared against the fresh live one, misread as a sudden rise.

## 0.0.81 (versionCode 81) – 2026-09-29

- Fixed changing a cluster's topic breaking or dropping its switch/button panels, because they still pointed at the old topic.

## 0.0.82 (versionCode 82) – 2026-09-29

- Fixed changing a cluster's topic (e.g. when splitting a Zigbee network onto a second bridge) breaking or dropping its switch/button panels, because the copied-forward config still pointed those controls at the old topic.
- Added a safety net so a corrupted or incomplete device config can no longer wipe out most of a cluster's panels in one go - a payload that would drop the majority of what a device already owns is now ignored instead of applied.

## 0.0.83 (versionCode 83) – 2026-09-29

- Fixed low-battery notifications repeating every time the app was restarted, even for a device that had been sitting at the same low level for weeks with nothing actually changing.

## 0.0.84 (versionCode 84) – 2026-09-30

- Fixed editing a switch/button's command topic on the Edit Panel screen never propagating to other phones sharing the broker - the update was silently dropped because it searched for the field using its own new topic instead of the old one.
- Fixed a sensor panel's own topic having no way to propagate to other phones at all when edited - the app's device config now carries each field's topic explicitly instead of always assuming one shared topic per device.

## 0.0.85 (versionCode 85) – 2026-09-30

- Added "Force Upload All Groups" to Settings, to republish every group's device config in one go instead of doing it one group at a time.

## 0.0.86 (versionCode 86) – 2026-09-30

- Fixed a Force Upload on one phone never showing up on other phones - a safety net added in the previous release to guard against corrupted device configs was also permanently blocking legitimate large republishes like Force Upload, with no way to recover once blocked.

## 0.0.87 (versionCode 87) – 2026-09-30

- Fixed Force Upload silently resetting a moisture sensor's min/max threshold to 0 when it didn't already have the real value cached (e.g. right after widening a broker's watched topics), which then caused repeated spurious watering alerts since every reading looked "above target" against a 0 threshold.
- Added a safety check so a 0 (or otherwise invalid) ideal range is never treated as a real threshold, as a second line of defence against the same failure mode.

## 0.0.88 (versionCode 88) – 2026-09-30

- No user-facing changes - fixed the project failing to build from a clean checkout (a TV on-screen-keyboard helper was called in a way that never actually compiled cleanly).

## 0.0.89 (versionCode 89) – 2026-09-30

- Fixed dragging a panel into a gap between clusters always creating its new cluster at the end of the group instead of in the gap it was actually dropped into.

## 0.0.90 (versionCode 90) – 2026-09-30

- Fixed the previous release's "drop a panel into a gap between clusters" fix only working when the gap's nearest cluster was the one below the drop point - dropping just above a cluster still sent the new cluster to the end of the group. It's now positioned correctly on either side of the gap.

## 0.0.91 (versionCode 91) – 2026-09-30

- Fixed dragging a group to reorder it not working at all (no long-press feedback) - a leftover tap handler on the whole header row was silently stealing the touch before the drag could ever start. Tap-to-collapse now lives on just the chevron icon instead.

## 0.0.92 (versionCode 92) – 2026-09-30

- Fixed the app permanently stopping all drag-and-drop (of any kind - groups, clusters, panels) after a handful of drags. Moving a group was the one drop action not protected against a failure ending the drag session for good; it's now guarded the same way the others already were.

## 0.0.93 (versionCode 93) – 2026-09-30

- Fixed changing a cluster's topic silently multiplying its panels forever, one more copy every time the app restarted, when that cluster's device tracking had drifted out of sync - the retopic no longer leaves the new topic untracked, which was what kept making it look like a brand-new device on every reconnect.

## 0.0.94 (versionCode 94) – 2026-09-30

- Added a warning on "Change topic" and "Duplicate" when a cluster's panels don't actually share one clean device topic, since renaming in that state can silently mangle the result rather than apply cleanly.

## 0.0.95 (versionCode 95) – 2026-10-01

- Fixed "Duplicate" silently merging the copied panels into an existing cluster instead of creating a new one, if a cluster already happened to have the suggested "<name> copy" name. The suggested name now avoids any clash with an existing cluster in the group.

## 0.0.96 (versionCode 96) – 2026-10-01

- Fixed renaming a sensor panel's field so the change is saved to the device's own auto-config instead of reverting or duplicating later.
- Fixed dragging a panel into a cluster sometimes picking the wrong, scrolled-off cluster.
- Fixed two discovered devices with the same name replacing each other's "new device found" notification.
- Other fixes to auto-config sync and reordering.

## 0.0.97 (versionCode 97) – 2026-10-01

- Fixed renaming a sensor panel's field so the change is actually saved back to the device's own auto-config, preventing it from silently reverting or duplicating later.
- Fixed dragging a panel to merge into a cluster sometimes targeting the wrong, scrolled-off cluster.
- Fixed two discovered devices with the same name silently replacing each other's "new device found" notification.
- Fixed dragging groups/clusters/panels sometimes stopping responding to touch-and-hold after a handful of drags, requiring an app restart to recover.
- Various other robustness fixes to the auto-config sync and drag/reorder logic.

## 0.0.98 (versionCode 98) – 2026-10-01

- Fixed dragging a cluster between groups landing in random, inconsistent groups. A cluster's remembered drop-target position was never cleared after it was renamed or moved, so old leftover positions could wrongly outrank the real one when deciding where a later drag actually landed.

## 0.0.99 (versionCode 99) – 2026-10-01

- Fixed the screen scrolling to the wrong cluster after moving one between groups, when more than one broker is configured.

## 0.0.100 (versionCode 100) – 2026-10-01

- Fixed a manually-created cluster jumping to the bottom of its group the moment any of its fields were first synced to its own auto-config (e.g. entering an ideal moisture range). Also fixes the same scrambling happening to every cluster in a group on "Force Upload".

## 0.0.101 (versionCode 101) – 2026-10-01

- Fixed an already-configured cluster jumping to the bottom of its group when editing a value panel on it, such as a moisture min/max threshold.

## 0.0.102 (versionCode 102) – 2026-10-01

- The undo message can now be swiped away instead of waiting for it to time out.

## 0.0.103 (versionCode 103) – 2026-10-02

- Fixed an already-configured cluster jumping to the bottom of its group when editing an editable value panel (e.g. a moisture min/max threshold) on it, by no longer letting a device's reported order silently override its panels' already-correct position when that report carries no real ordering information.
- The undo snackbar can now be swiped away to dismiss it immediately, instead of having to wait out its full timeout.
- Pressing the dropdown arrow on the Permit Join dialog's router field now clears whatever's typed, so it shows every router again instead of only ones still matching the old text.

## 0.0.104 (versionCode 104) – 2026-10-02

- Fixed the Permit Join dialog's router dropdown arrow sometimes closing the list instead of opening it with the cleared text.

## 0.0.105 (versionCode 105) – 2026-10-02

- Collapsing a group now scrolls it to the top of the screen, instead of leaving it wherever the content shift happened to land.

## 0.0.106 (versionCode 106) – 2026-10-02

- The Permit Join banner now stays fixed at the top of the screen while joining is open, instead of scrolling away, and shows which router it's open through.

## 0.0.107 (versionCode 107) – 2026-10-04

- The notification permission is now only asked for when you turn on an alert, Background Work, or send a test notification, rather than on first launch. The Alarm/Alert screen shows a prompt if notifications are blocked.
- "Import via code" now explains that it uses the sync.odiousapps.com online service, and nothing is sent until you choose to continue.

## 0.0.108 (versionCode 108) – 2026-10-04

- Exporting a backup without encryption now warns that it contains your broker passwords in plain text, and asks before continuing.

## 0.0.109 (versionCode 109) – 2026-10-04

- Backups are now encrypted by default. The Encrypt Backup setting is remembered, so if you turn it off it stays off.

## 0.0.110 (versionCode 110) – 2026-10-05

- The home screen's buttons now sit in a row along the bottom of the screen instead of stacked up the right-hand side.

## 0.0.111 (versionCode 111) – 2026-10-05

- Groups, clusters and tiles now have their own permanent IDs instead of being matched by name, so two clusters can share a name without merging and renames are more reliable.
- Device configs on the MQTT server now carry these IDs too (added automatically the first time each one is seen), keeping every phone in sync, and backups keep group and cluster order.

## 0.0.112 (versionCode 112) – 2026-10-05

- The home screen's buttons along the bottom are now all the same size.

## 0.0.113 (versionCode 113) – 2026-10-05

- New button to show only devices with 20% battery or less.
- Clusters with a low battery device are now outlined in blue (red still shows for devices that haven't reported in over an hour).

## 0.0.114 (versionCode 114) – 2026-10-05

- New button to show only devices with a weak Zigbee signal (link quality below 50).
- Clusters with a weak signal device are now outlined in amber.

## 0.0.115 (versionCode 115) – 2026-10-06

- The weak signal button and outline icon now use the same signal icon as link quality tiles.
- The home screen's bottom buttons are spaced a little closer together and no longer get cut off on narrower screens.

## 0.0.116 (versionCode 116) – 2026-10-06

- Restoring a backup now restores the order of groups and clusters, and keeps it on every phone sharing the broker.
- Fixed duplicate tiles appearing in a cluster after restoring a backup.
- Fixed dragging groups after a restore or with groups collapsed: the wrong tile or cluster could be moved instead, with no sign a drag had started.

## 0.0.117 (versionCode 117) – 2026-10-06

- Clusters with a weak signal device are now outlined in dark yellow instead of orange, so they're easier to tell apart from the red outline for devices that haven't reported recently.

## 0.0.118 (versionCode 118) – 2026-10-06

- New button to show only moisture sensors below their ideal range.
- Only one filter button can be on at a time - picking another switches to it.
- When the bottom buttons don't fit in one row they wrap onto a row above, and the list leaves room so nothing is hidden behind them.
- The weak signal outline is now a brighter yellow.

## 0.0.119 (versionCode 119) – 2026-10-06

- The filter buttons are now grouped behind a single filter button with a menu, which shows the active filter's icon while one is on.

## 0.0.120 (versionCode 120) – 2026-10-06

- The low moisture filter is now at the top of the filter menu.

## 0.0.121 (versionCode 121) – 2026-10-06

- Fixed the Terminal screen crashing when a device sent two messages at almost the same moment.

## 0.0.122 (versionCode 122) – 2026-10-07

- No user-facing changes - all on-screen text has been moved into string resources, ready for translation.

## 0.0.123 (versionCode 123) – 2026-10-07

- New filter option to show only moisture sensors above their ideal range.

## 0.0.124 (versionCode 124) – 2026-10-10

- Added translations
- Chinese now defaults to Simplified, with Traditional kept for Taiwan

## 0.0.125 (versionCode 125) – 2026-10-10

- Android TV: a scrollbar on the right of the home screen pages through the dashboard a screen at a time
- Added translations for 51 more languages

## 0.0.126 (versionCode 126) – 2026-10-11

- Undo prompt after dragging now defaults to 30 seconds, and can be set up to 60 seconds
- New 'Lock Layout' setting (on by default) stops tiles, clusters, and groups from being moved by dragging

## 0.0.127 (versionCode 127) – 2026-10-14

- Changing a min/max threshold tile's field to a live reading (e.g. illuminance) now moves it to the sensor's own topic, so it no longer shows "--".
- Retargeting or deleting a min/max threshold tile, or clearing a tile's ideal range topic, now removes that threshold, so tiles stop being coloured against it.
- Soil fertility readings get a new seedling icon and µS/cm unit.

## 0.0.128 (versionCode 128) – 2026-10-14

- Changing a min/max threshold tile's field to a live reading (e.g. illuminance) now moves it to the sensor's own topic, so it no longer shows "--"
- Retargeting or deleting a min/max threshold tile, or clearing a tile's ideal range topic, now removes that threshold, so tiles stop being coloured against it
- Soil fertility readings get a new seedling icon and µS/cm unit

## 0.0.129 (versionCode 129) – 2026-10-14

- Opening a min/max threshold tile that was changed to a live reading (e.g. illuminance) and saving it now moves it to the sensor's own topic, without waiting for the sensor to report

## 0.0.130 (versionCode 130) – 2026-10-25

- No user-facing changes - adds a GitHub workflow that archives the source code to Software Heritage on each release.

## 0.0.131 (versionCode 131) – 2026-10-27

- Clusters running on rechargeable NiMH batteries can now be marked as such (tap the cluster's battery icon), so they only show as low battery at 5% instead of 20%. NiMH runs at a lower voltage, which most sensors misreport as nearly flat.

## 0.0.132 (versionCode 132) – 2026-10-27

- A cluster's NiMH battery setting is now shared with other phones on the same broker, via the device's "/app" config ("battery_type": "nimh").

## 0.0.133 (versionCode 133) – 2026-10-28

- NiMH batteries are now flagged as low only below 5%, rather than at 5% or less.

## 0.0.134 (versionCode 134) – 2026-11-02

- Battery-powered devices now always show a battery icon on their cluster, so you can switch them to NiMH before they ever read as low. It shows a charging battery when set to NiMH.

## 0.0.135 (versionCode 135) – 2026-11-10

- Android 17: asks for the new local network permission, which is needed to reach MQTT brokers on your home network.

## 0.0.136 (versionCode 136) – 2026-11-10

- Android 17: the local network permission is now only asked for when a broker is actually on your home network.

## 0.0.137 (versionCode 137) – 2026-11-11

- Fixed changing a cluster's topic sometimes creating a duplicate copy of all its panels instead of just moving them.

## 0.0.138 (versionCode 138) – 2026-11-14

- Removed translations for languages that Google Play doesn't support. The app will show those languages in English instead.

## 0.0.139 (versionCode 139) – 2026-11-15

- Added Afrikaans, Amharic, Belarusian, Hebrew, Icelandic, Khmer, Lao, Malay, Mongolian, Romansh and Sinhala translations.

## 0.0.140 (versionCode 140) – 2026-11-18

- New temperature alerts: tap a temperature tile's reading to set a high and/or low limit, and get notified when it's reached - handy for a sensor in a window, to know when to shut it on a hot day or a cold night.
- Leave either limit blank to switch it off, and turn temperature alerts off entirely in Settings > Alerts.

## 0.0.141 (versionCode 141) – 2026-11-18

- Temperature alerts: the "rising to" and "dropping to" temperatures are now set independently, so pairs like rising to 23 and dropping to 26 can be saved, with clearer wording in the dialog and notifications.

## 0.0.142 (versionCode 142) – 2026-11-18

- Water tank support: tap a level tile with the new "Tank" icon, enter the tank's full capacity, and a separate tile shows the estimated litres, tracking the level as it changes.

## 0.0.143 (versionCode 143) – 2026-11-18

- Discover: devices are listed alphabetically, devices that haven't reported since the app started listening now show up straight away, and leftover entries for renamed or removed devices are hidden.

## 0.0.144 (versionCode 144) – 2026-11-18

- Discover: devices are now listed in natural order (Tank_2 before Tank_10).
- Discover: devices already on the dashboard are now listed (marked as such) instead of disappearing from the list.

## 0.0.145 (versionCode 145) – 2026-11-18

- Removing a base topic from a broker now stops listening to it, and its devices no longer linger in Discover or get offered as new devices.

## 0.0.146 (versionCode 146) – 2026-11-18

- Discover: every device with tiles on the dashboard is now marked "Already on the dashboard", not just ones whose /app config is on the broker.

## 0.0.147 (versionCode 147) – 2026-11-18

- Temperature alerts are much less chatty: each one fires at most once every 8 hours, and needs the reading to come back a full degree before it can fire again.
- Group, cluster and panel name fields now start each word with a capital letter.

## 0.0.148 (versionCode 148) – 2026-11-18

- Tank capacity dialog: no longer assumes litres - enter the capacity in any unit and type the unit to show (e.g. L or gal) on the volume tile.

## 0.0.149 (versionCode 149) – 2026-11-18

- Discover only lists devices under the broker's current base topics - entries from removed base topics no longer linger.
- Discover's refresh button now really rescans (the broker replays its retained messages) and shows a progress bar while it does.

## 0.0.150 (versionCode 150) – 2026-11-18

- Tiles turn bright red when their topic is outside every base topic the broker reads and nothing has arrived on it - e.g. left over from a removed base topic.

## 0.0.151 (versionCode 151) – 2026-11-18

- Force Upload now restores devices whose config was wiped from the broker (e.g. moisture Min/Max showing --), using the last config this phone applied.
- Editing a Min/Max value for such a device no longer replaces its whole config with just that one value.

## 0.0.152 (versionCode 152) – 2026-11-21

- New Periodic Checks setting: with Background Work off, temperature alerts are now checked roughly every 15 minutes while the app is closed.
- Periodic checks need retain turned on in Zigbee2MQTT - the app now warns about temperature sensors that aren't retained.
- A temperature limit crossed while the app was closed now still notifies, and restarting the app no longer resets alert cooldowns.

## 0.0.153 (versionCode 153) – 2026-11-21

- Cluster names now get their own line above the status and action icons, so long names are no longer cut off.

## 0.0.154 (versionCode 154) – 2026-12-26

- New BAROMETER tile icon: a pressure tile with it shows a barometer dial, blue for rain through to yellow for fair. Pressure fields now pick it (and hPa) automatically.

## 0.0.155 (versionCode 155) – 2026-12-26

- New WIND_VANE tile icon: a wind direction tile with it shows a compass with an arrow pointing to the bearing, in degrees or as a compass point such as "NE". Wind direction fields now pick it (and °) automatically.

## 0.0.156 (versionCode 156) – 2026-12-26

- Topic and JSON field boxes on the add/edit tile screen now suggest as you type: topics already seen on the broker (plus "/set" command topics), and the field names in that topic's latest message.

## 0.0.157 (versionCode 157) – 2026-12-26

- Wind direction tiles now show a compass point such as "NNW" under the vane instead of the bearing in degrees.

## 0.0.158 (versionCode 158) – 2026-12-26

- Wind direction compass points are now translated, e.g. "NO" in German or "北東" in Japanese.

## 0.0.159 (versionCode 159) – 2026-12-26

- Topic and JSON field suggestions now list every match instead of only the first 8, so e.g. a weather station's wind topics no longer stay hidden until more is typed.

## 0.0.160 (versionCode 160) – 2026-12-26

- New RAIN tile icon (an umbrella). Rain fields now pick it automatically, with mm (or mm/h for a rain rate) and one decimal place.

## 0.0.161 (versionCode 161) – 2026-12-26

- Saving a new or edited tile now scrolls back to its own cluster, instead of the top of its group.

## 0.0.162 (versionCode 162) – 2026-12-26

- Dragging tiles within a cluster no longer makes the cluster jump between the top and bottom of its group, on this phone or on others sharing the broker.

## 0.0.163 (versionCode 163) – 2026-12-29

- Clusters can now be marked as running on rechargeable alkaline batteries (tap the cluster's battery icon). As going flat can ruin them, they get a critical alert and an in-app popup at 10%, on top of the usual warning at 20%.

## 0.0.164 (versionCode 164) – 2026-12-29

- The 15-minute background check now covers batteries too, so rechargeable alkaline batteries running low are caught while the app is closed (needs retain turned on in Zigbee2MQTT).
- Critical alerts for rechargeable alkaline batteries now have their own switch and test button in the Alarm/Alert settings.

## 0.0.165 (versionCode 165) – 2026-12-29

- The Rechargeable Alkaline Alerts switch now covers both the usual warning at 20% and the critical alert at 10%, whether or not Low Battery Alerts is on.

## 0.0.166 (versionCode 166) – 2026-12-29

- Clusters can now be set to rechargeable alkaline batteries: the usual warning at 20%, then a critical alert and popup at 10%, as going flat can ruin them.
- These alerts have their own switch in the Alarm/Alert settings.
- The 15-minute background check now covers batteries too (needs retain turned on in Zigbee2MQTT).
