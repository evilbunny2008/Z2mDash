package com.odiousapps.z2mdash.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Blinds
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Co2
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Doorbell
import androidx.compose.material.icons.filled.GasMeter
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Outlet
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.SensorDoor
import androidx.compose.material.icons.filled.SignalWifi4Bar
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDamage
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringArrayResource
import com.odiousapps.z2mdash.R
import com.odiousapps.z2mdash.data.TileIcon
import com.odiousapps.z2mdash.ui.tv.tvFocusIndicator

/** Whether a sensor's current value sits inside, above, or below its configured ideal range. */
enum class SensorAlert { NONE, IN_RANGE, BELOW_MIN, ABOVE_MAX }

private val AlertRed = Color(0xFFE53935)
// Internal so HomeScreen's low-battery cluster outline uses this exact same blue.
internal val AlertBlue = Color(0xFF1E88E5)
// HomeScreen's weak-signal (low LQI) cluster outline - a true yellow (Material Yellow 600):
// orange, and then a darker mustard yellow, both read too close to the red stale-data outline.
// Distinct from red (stale), blue (low battery) and green (in range).
internal val AlertYellow = Color(0xFFFDD835)
private val AlertGreen = Color(0xFF43A047)

// material-icons-extended has no seedling, which suits soil fertility better than its leaf/grass
// glyphs - a stem with two leaves over a ground line, drawn on the same 24x24 grid as the rest.
private val Seedling: ImageVector by lazy {
    ImageVector.Builder(name = "Seedling", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(
                "M11,21V13.5C7,13.5 3.5,11 3.5,5.5C8,5.5 11,8 11.6,11.6C12,7.5 15,4 20.5,4C20.5,9.5 17,12.2 13,12.2V21Z" +
                    "M3,20H21V22H3Z"
            ),
            fill = SolidColor(Color.Black)
        )
        .build()
}

// Internal (not private) so pickers like AddPanelScreen's icon dropdown can render the same
// glyph next to each TileIcon option instead of duplicating this mapping.
internal fun iconFor(tileIcon: TileIcon): ImageVector = when (tileIcon) {
    TileIcon.HUMIDITY -> Icons.Default.WaterDrop
    TileIcon.MOISTURE -> Icons.Default.Opacity
    TileIcon.TEMPERATURE -> Icons.Default.Thermostat
    TileIcon.SIGNAL -> Icons.Default.SignalWifi4Bar
    TileIcon.POWER -> Icons.Default.Power
    TileIcon.GAUGE -> Icons.Default.Speed
    TileIcon.BATTERY -> Icons.Default.BatteryFull
    TileIcon.LIGHT -> Icons.Default.Lightbulb
    TileIcon.PRESENCE -> Icons.Default.Person
    TileIcon.CONTACT -> Icons.Default.SensorDoor
    TileIcon.LOCK -> Icons.Default.Lock
    TileIcon.WATER_LEAK -> Icons.Default.WaterDamage
    TileIcon.SMOKE -> Icons.Default.LocalFireDepartment
    TileIcon.GAS -> Icons.Default.GasMeter
    TileIcon.VIBRATION -> Icons.Default.Vibration
    TileIcon.AIR_QUALITY -> Icons.Default.Co2
    TileIcon.SIREN -> Icons.Default.NotificationsActive
    TileIcon.WARNING -> Icons.Default.Warning
    TileIcon.BUTTON -> Icons.Default.TouchApp
    TileIcon.OUTLET -> Icons.Default.Outlet
    TileIcon.ENERGY -> Icons.Default.Bolt
    TileIcon.COLOR -> Icons.Default.Palette
    TileIcon.COVER -> Icons.Default.Blinds
    TileIcon.CLIMATE -> Icons.Default.DeviceThermostat
    TileIcon.FAN -> Icons.Default.Air
    TileIcon.ROUTER -> Icons.Default.Router
    TileIcon.VALVE -> Icons.Default.Plumbing
    TileIcon.DOORBELL -> Icons.Default.Doorbell
    TileIcon.TAP -> Icons.Default.Water
    TileIcon.COUNTDOWN -> Icons.Default.Timer
    TileIcon.SEEDLING -> Seedling
    TileIcon.TANK -> Icons.Default.Waves
    // Only seen in pickers - on a tile it's drawn as BarometerDial instead.
    TileIcon.BAROMETER -> Icons.Default.Compress
    // Only seen in pickers - on a tile it's drawn as WindVaneDial instead.
    TileIcon.WIND_VANE -> Icons.Default.Explore
    TileIcon.RAIN -> Icons.Default.Umbrella
}

@Composable
fun SensorTile(
    modifier: Modifier = Modifier,
    icon: TileIcon,
    value: String,
    unit: String,
    label: String,
    alert: SensorAlert = SensorAlert.NONE,
    // When false, an alert shows as solid colour instead of pulsing - governed by the same
    // Blink Stale Data Indicator setting used for cluster-level stale-data blink too.
    blinkEnabled: Boolean = true,
    // Only meaningful for TileIcon.PRESENCE - tints the icon so an active "someone's here"
    // state stands out without needing a separate glyph for "clear".
    iconTint: Color? = null,
    // Proportional to the tile's configured width (1f at the 110dp default) - shrinks text,
    // icon, height and spacing together for TV's narrower tiles instead of keeping phone-sized
    // proportions in a smaller box.
    scale: Float = 1f,
    onEdit: () -> Unit = {},
    // See Panel.Sensor's editable doc - also set for a live temperature reading, whose value tap
    // opens its alert limits (see TemperatureAlertManager), and a tank level or volume, whose tap
    // opens its capacity. When true, the icon becomes the
    // config-edit affordance (matching ToggleTile/ButtonTile's own icon-is-edit convention) and
    // the rest of the tile opens onEditValue instead - any other tile is unaffected, keeping its
    // whole Surface as the config-edit click target exactly as before.
    editable: Boolean = false,
    onEditValue: () -> Unit = {},
    // Solid bright red when the tile's topic is outside every base topic its broker is set to read
    // and nothing has arrived on it this session - e.g. a base topic since removed from the broker
    // (see isOrphanedTopic in HomeScreen). Overrides any range alert colouring.
    orphaned: Boolean = false,
    // The reading as a number, for TileIcon.BAROMETER's dial needle and TileIcon.WIND_VANE's
    // bearing in degrees - null hides the needle (a wind vane also tries [value] as e.g. "NE").
    numericValue: Double? = null
) {
    val flashingAlertColor = when (alert) {
        SensorAlert.BELOW_MIN -> AlertRed
        SensorAlert.ABOVE_MAX -> AlertBlue
        SensorAlert.IN_RANGE, SensorAlert.NONE -> null
    }

    val backgroundColor = when {
        orphaned -> MaterialTheme.colorScheme.error
        flashingAlertColor != null && blinkEnabled -> {
            val infiniteTransition = rememberInfiniteTransition(label = "sensorAlert")
            val flashFraction = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 600, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "flashFraction"
            ).value
            lerp(MaterialTheme.colorScheme.surfaceVariant, flashingAlertColor, flashFraction)
        }
        flashingAlertColor != null -> flashingAlertColor
        alert == SensorAlert.IN_RANGE -> AlertGreen
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Surface(
        modifier = modifier
            .heightIn(min = 120.dp * scale)
            .tvFocusIndicator()
            .clickable(onClick = if (editable) onEditValue else onEdit),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        contentColor = if (orphaned) MaterialTheme.colorScheme.onError else contentColorFor(backgroundColor),
        tonalElevation = if (orphaned || flashingAlertColor != null || alert == SensorAlert.IN_RANGE) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp * scale).fillMaxWidth().fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val iconClick = if (editable) Modifier.clickable(onClick = onEdit) else Modifier
            if (icon == TileIcon.BAROMETER) {
                // 40dp + 4dp spacer stands in for the 24dp icon + 8dp spacer, keeping the tile
                // within its usual 120dp height so it doesn't stretch the row it sits in.
                BarometerDial(numericValue, Modifier.width(72.dp * scale).height(40.dp * scale).then(iconClick))
                Spacer(Modifier.height(4.dp * scale))
            } else if (icon == TileIcon.WIND_VANE) {
                // Same 40dp + 4dp footprint as the barometer dial above.
                WindVaneDial(windBearing(numericValue, value), Modifier.size(40.dp * scale).then(iconClick))
                Spacer(Modifier.height(4.dp * scale))
            } else {
                Icon(
                    iconFor(icon),
                    contentDescription = null,
                    tint = iconTint ?: LocalContentColor.current,
                    modifier = Modifier.size(24.dp * scale).then(iconClick)
                )
                Spacer(Modifier.height(8.dp * scale))
            }
            // A wind vane reads as a compass point ("NNW") rather than degrees ("335°") - the dial
            // above already shows the exact angle. Anything that isn't a bearing shows as sent.
            val compassLabels = stringArrayResource(R.array.tile_wind_compass_points)
            val windPoint = if (icon == TileIcon.WIND_VANE) {
                windBearing(numericValue, value)?.let { compassLabels.getOrNull(compassPointIndex(it)) }
            } else null
            Text(
                when {
                    windPoint != null -> windPoint
                    icon == TileIcon.WIND_VANE || unit.isBlank() -> value
                    else -> "$value$unit"
                },
                // lineHeight scaled alongside fontSize - Material3's typography styles set an
                // explicit lineHeight that doesn't shrink with fontSize on its own, leaving
                // reserved vertical space even as the tile shrank (confirmed: ~25dp box for ~12sp
                // text), the real cause of a "spare space" complaint at small tile sizes.
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = MaterialTheme.typography.titleLarge.fontSize * scale,
                    lineHeight = MaterialTheme.typography.titleLarge.lineHeight * scale
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                // Clip rather than Ellipsis - the unit suffix is a nice-to-have, but "…" eating
                // into the number itself (e.g. "30.0°C" -> "30…") is worse than clipping the unit
                // ("30.0°"), which keeps the number fully visible.
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(4.dp * scale))
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * scale,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * scale
                ),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * The scale a barometer's dial spans, picked from the reading's own magnitude so it works whatever
 * unit the sensor reports in - each roughly the classic 950-1050 hPa barometer face.
 */
private fun barometerRange(value: Double): ClosedFloatingPointRange<Double> = when {
    value < 50 -> 28.0..31.0 // inHg
    value < 200 -> 95.0..105.0 // kPa
    value < 900 -> 712.0..788.0 // mmHg
    else -> 950.0..1050.0 // hPa / mbar
}

/**
 * A half-circle barometer face: blue for low pressure (rain), neutral through the middle (change),
 * yellow for high (fair), with a needle at [value]. Null draws the face with no needle.
 */
@Composable
private fun BarometerDial(value: Double?, modifier: Modifier = Modifier) {
    val needleColor = LocalContentColor.current
    val neutral = needleColor.copy(alpha = 0.3f)
    Canvas(modifier) {
        val stroke = 5.dp.toPx()
        val pivotRadius = 3.dp.toPx()
        val radius = minOf(size.width / 2 - stroke / 2, size.height - stroke / 2 - pivotRadius)
        val centre = Offset(size.width / 2, size.height - pivotRadius)
        val arcTopLeft = Offset(centre.x - radius, centre.y - radius)
        val arcSize = Size(radius * 2, radius * 2)
        // (start fraction, end fraction, colour) across the 180 degrees from left to right.
        listOf(Triple(0f, 0.45f, AlertBlue), Triple(0.45f, 0.7f, neutral), Triple(0.7f, 1f, AlertYellow))
            .forEach { (from, to, colour) ->
                drawArc(colour, 180f + from * 180f, (to - from) * 180f, false, arcTopLeft, arcSize, style = Stroke(stroke))
            }
        val tickOuter = radius - stroke / 2 - 1.dp.toPx()
        val tickInner = tickOuter - 3.dp.toPx()
        for (i in 0..10) {
            val angle = Math.toRadians(180.0 + i * 18.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            drawLine(
                neutral,
                Offset(centre.x + cos * tickInner, centre.y + sin * tickInner),
                Offset(centre.x + cos * tickOuter, centre.y + sin * tickOuter),
                strokeWidth = 1.dp.toPx()
            )
        }
        if (value != null) {
            val range = barometerRange(value)
            val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0.0, 1.0)
            val angle = Math.toRadians(180.0 + fraction * 180.0)
            val length = radius - stroke
            drawLine(
                needleColor,
                centre,
                Offset(centre.x + kotlin.math.cos(angle).toFloat() * length, centre.y + kotlin.math.sin(angle).toFloat() * length),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
        drawCircle(needleColor, pivotRadius, centre)
    }
}

// The 16 compass points, clockwise from north, 22.5 degrees apart - in English, for reading a sensor
// that reports its direction as text. What the tile shows is R.array.tile_wind_compass_points.
private val compassPoints = listOf(
    "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
)

/**
 * A wind vane's bearing in degrees: the numeric reading if there is one, else [text] as a compass
 * point such as "NE" (or "north"). Null when it's neither, which hides the arrow.
 */
private fun windBearing(numeric: Double?, text: String): Double? {
    if (numeric != null) return ((numeric % 360) + 360) % 360
    val cleaned = text.trim().uppercase()
    val index = compassPoints.indexOf(cleaned).takeIf { it >= 0 }
        ?: listOf("NORTH", "EAST", "SOUTH", "WEST").indexOf(cleaned).takeIf { it >= 0 }?.times(4)
        ?: return null
    return index * 22.5
}

/**
 * Which of the 16 compass points, clockwise from north, is nearest [bearing] degrees - e.g. 335 -> 15
 * (NNW). Indexes both [compassPoints] and the translated R.array.tile_wind_compass_points.
 */
private fun compassPointIndex(bearing: Double): Int = kotlin.math.round(bearing / 22.5).toInt() % 16

/**
 * A compass face with north marked in red and an arrow pointing to [bearing] degrees (clockwise from
 * north) - the way the wind is reported as coming from, as a real vane points. Null draws the face
 * with no arrow.
 */
@Composable
private fun WindVaneDial(bearing: Double?, modifier: Modifier = Modifier) {
    val arrowColor = LocalContentColor.current
    val neutral = arrowColor.copy(alpha = 0.3f)
    Canvas(modifier) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2 - stroke / 2
        val centre = Offset(size.width / 2, size.height / 2)
        drawCircle(neutral, radius, centre, style = Stroke(stroke))
        // Cardinal ticks, north longer and red so the face reads at a glance.
        for (i in 0 until 4) {
            val angle = Math.toRadians(i * 90.0 - 90.0)
            val cos = kotlin.math.cos(angle).toFloat()
            val sin = kotlin.math.sin(angle).toFloat()
            val inner = radius - (if (i == 0) 7.dp else 4.dp).toPx()
            drawLine(
                if (i == 0) AlertRed else neutral,
                Offset(centre.x + cos * inner, centre.y + sin * inner),
                Offset(centre.x + cos * radius, centre.y + sin * radius),
                strokeWidth = (if (i == 0) 2.5.dp else 1.5.dp).toPx()
            )
        }
        if (bearing != null) {
            val tip = radius - 4.dp.toPx()
            val head = 6.dp.toPx()
            rotate(bearing.toFloat(), centre) {
                // Drawn pointing straight up (north), then rotated to the bearing.
                drawLine(
                    arrowColor,
                    Offset(centre.x, centre.y + tip * 0.75f),
                    Offset(centre.x, centre.y - tip + head / 2),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawPath(
                    Path().apply {
                        moveTo(centre.x, centre.y - tip)
                        lineTo(centre.x - head / 2, centre.y - tip + head)
                        lineTo(centre.x + head / 2, centre.y - tip + head)
                        close()
                    },
                    arrowColor
                )
            }
        }
        drawCircle(arrowColor, 2.5.dp.toPx(), centre)
    }
}

@Composable
fun ToggleTile(
    modifier: Modifier = Modifier,
    icon: TileIcon,
    label: String,
    isOn: Boolean,
    onToggle: () -> Unit,
    // See SensorTile's `scale` param - same proportional sizing. The Switch itself stays full
    // size regardless of scale - it's an interactive control with a mandated touch target, not
    // decorative, so shrinking it would only make it harder to hit for no benefit.
    scale: Float = 1f,
    onEdit: () -> Unit = {},
    // See SensorTile's `orphaned` param.
    orphaned: Boolean = false
) {
    // The edit click is deliberately NOT on the whole Surface - Switch's Material-mandated 48dp
    // touch target can swallow most of a tile this small, making a whole-card edit click
    // unreachable. Icon and label get their own clickable regions instead. Long-press anywhere
    // still reaches the drag detector from the outer modifier (clickable doesn't intercept it).
    //
    // tvFocusIndicator lives on the icon and the Switch individually, NOT on this outer Surface -
    // confirmed on-device as a real bug when it did: `hasFocus` lights up the SAME whole-tile
    // border whether the icon or the Switch is the one actually focused, so a D-pad user had no
    // way to tell which of the two OK would trigger, and pressing OK while the border was showing
    // often opened edit (the icon) when they expected to flip the switch. Each control now gets
    // its own, separately-scoped ring, tight around just that control, so it's unambiguous.
    Surface(
        modifier = modifier.heightIn(min = 120.dp * scale),
        shape = RoundedCornerShape(12.dp),
        color = if (orphaned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surface,
        contentColor = if (orphaned) MaterialTheme.colorScheme.onError else contentColorFor(MaterialTheme.colorScheme.surface),
        tonalElevation = if (orphaned) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp * scale).fillMaxWidth().fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                iconFor(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp * scale)
                    .tvFocusIndicator(RoundedCornerShape(4.dp))
                    .clickable(onClick = onEdit)
            )
            Spacer(Modifier.height(4.dp * scale))
            Switch(
                checked = isOn,
                onCheckedChange = { onToggle() },
                modifier = Modifier.tvFocusIndicator(RoundedCornerShape(50))
            )
            Spacer(Modifier.height(8.dp * scale))
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * scale,
                    lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * scale
                ),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** A momentary action tile - tapping the button sends its payload immediately; there's no on/off state to reflect, unlike ToggleTile. */
@Composable
fun ButtonTile(
    modifier: Modifier = Modifier,
    icon: TileIcon,
    label: String,
    onPress: () -> Unit,
    // See SensorTile's `scale` param - same proportional sizing. The Button itself stays full
    // size regardless of scale, same reasoning as ToggleTile's Switch.
    scale: Float = 1f,
    onEdit: () -> Unit = {},
    // See SensorTile's `orphaned` param.
    orphaned: Boolean = false
) {
    // See ToggleTile's own comment on tvFocusIndicator living on the icon/Button individually,
    // not this outer Surface - same ambiguous-whole-tile-border bug applies here.
    Surface(
        modifier = modifier.heightIn(min = 120.dp * scale),
        shape = RoundedCornerShape(12.dp),
        color = if (orphaned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surface,
        contentColor = if (orphaned) MaterialTheme.colorScheme.onError else contentColorFor(MaterialTheme.colorScheme.surface),
        tonalElevation = if (orphaned) 0.dp else 1.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp * scale).fillMaxWidth().fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Same separation as ToggleTile: icon is the edit affordance, Button is the actual
            // action and should be the dominant tap target, not competing with a whole-card edit.
            Icon(
                iconFor(icon),
                contentDescription = null,
                modifier = Modifier.size(24.dp * scale)
                    .tvFocusIndicator(RoundedCornerShape(4.dp))
                    .clickable(onClick = onEdit)
            )
            Spacer(Modifier.height(8.dp * scale))
            Button(onClick = onPress, modifier = Modifier.tvFocusIndicator()) {
                Text(label, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
