package com.moryjin.moriyumi.ui.screens

import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moryjin.moriyumi.MoriyumiViewModel
import com.moryjin.moriyumi.core.data.GeoPoint
import com.moryjin.moriyumi.core.data.SolarWorldKeplerEngine
import com.moryjin.moriyumi.core.model.CustomPlanetRecord
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.SolarMoonDef
import com.moryjin.moriyumi.core.model.SolarPlanetDef
import com.moryjin.moriyumi.core.model.WorldContinentPolygons
import com.moryjin.moriyumi.core.model.WorldCountryDirectory
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.moriyumi.core.ui.theme.LocalReduceMotion
import com.moryjin.moriyumi.core.ui.theme.MoriyumiTheme
import com.moryjin.moriyumi.core.ui.theme.VaelithPrimitives
import com.moryjin.moriyumi.core.ui.theme.parseHexColor
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private enum class CelestialStage { ORRERY, PLANET_DETAIL }

/**
 * VÆLITH 1.0 «رين» (Ren) — Realistic 3D Solar System Orrery + Earth Continents + Moons + Custom Resizable Planets:
 * - Kepler's 3rd Law realistic orbital velocities + 3D Z-sorted orbiting moons
 * - 3-stage Interplanetary Space Flight (~950ms Star-Streak Parallax) between planets & moons
 * - Van Wijk & Nuij + Great-Circle SLERP smooth flight between Continents & coordinate pins on Earth
 * - Offline Vector Continents (country labels removed; legacy countryCode notes silently resolve to coordinates)
 * - Pin & Transfer notes between ANY planet, moon, or Earth coordinate + Create & Resize custom planets
 */
@Composable
fun SolarSystemAndEarthScreen(
    vm: MoriyumiViewModel,
    onOpenDrawer: () -> Unit,
    onOpenNote: (String) -> Unit,
) {
    val c = MoriyumiTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val notes by vm.activeNotes.collectAsState()
    val customPlanets by vm.customPlanets.collectAsState()
    val planets = remember(customPlanets) { DefaultSolarSystem.mergeWithCustom(customPlanets) }

    val noteCountsByPlanet = remember(notes) { SolarWorldKeplerEngine.groupNoteCountsByPlanet(notes) }
    val earthNotePins = remember(notes) {
        notes.asSequence()
            .filter { !it.isTrashed && it.planetId == DefaultSolarSystem.EARTH_ID && it.moonId == null }
            .mapNotNull { n -> SolarWorldKeplerEngine.resolveEarthCoordinates(n)?.let { n to it } }
            .toList()
    }
    val earthNoteArcs = remember(notes) { SolarWorldKeplerEngine.computeEarthNoteArcs(notes) }

    var stage by remember { mutableStateOf(CelestialStage.ORRERY) }
    var activePlanetId by remember { mutableStateOf(DefaultSolarSystem.EARTH_ID) }
    var activeMoonId by remember { mutableStateOf<String?>(null) }
    var focusedEarthNoteId by remember { mutableStateOf<String?>(null) }

    // Orbital Time Controls (Kepler simulation)
    var orbitsRunning by remember { mutableStateOf(true) }
    var timeSpeed by remember { mutableFloatStateOf(1f) }
    var simElapsedSec by remember { mutableFloatStateOf(0f) }
    var orreryTilt by remember { mutableFloatStateOf(0.48f) }
    var orreryZoom by remember { mutableFloatStateOf(1f) }

    // Interplanetary Star-Streak Space Travel animation state
    val travelAnim = remember { Animatable(0f) }
    var travelBannerText by remember { mutableStateOf<String?>(null) }

    // Earth 3D Globe camera state (Great-Circle SLERP + Van Wijk altitude curve)
    var globeLatDeg by remember { mutableFloatStateOf(28f) }
    var globeLonDeg by remember { mutableFloatStateOf(30f) }
    var globeZoom by remember { mutableFloatStateOf(1.06f) }
    var flightTrailFrom by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    var flightTrailTo by remember { mutableStateOf<Pair<Float, Float>?>(null) }
    val flyAnim = remember { Animatable(1f) }

    var showCreatePlanetDialog by remember { mutableStateOf(false) }
    var showResizeDialog by remember { mutableStateOf(false) }
    var transferNoteTarget by remember { mutableStateOf<NoteItem?>(null) }

    val activePlanet = planets.firstOrNull { it.id == activePlanetId } ?: planets.first { it.isEarth }
    val activeMoon = activePlanet.moons.firstOrNull { it.id == activeMoonId }

    // Deterministic procedural starfield (120 layered stars)
    val stars = remember {
        List(120) { i ->
            val sx = ((i * 73 + 17) % 1000) / 1000f
            val sy = ((i * 197 + 43) % 1000) / 1000f
            val depth = 0.35f + ((i * 31) % 65) / 100f
            Triple(sx, sy, depth)
        }
    }

    // Frame-paced orbital clock (respects reduceMotion)
    LaunchedEffect(orbitsRunning, timeSpeed, reduceMotion) {
        if (!orbitsRunning || reduceMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    simElapsedSec += dt * timeSpeed
                }
                lastNs = ns
            }
        }
    }

    fun travelToPlanet(planet: SolarPlanetDef, moon: SolarMoonDef? = null) {
        scope.launch {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val label = if (moon != null) "جارٍ الانتقال إلى قمر ${moon.nameAr}..." else "جارٍ الانتقال إلى ${planet.nameAr}..."
            travelBannerText = label
            if (!reduceMotion) {
                travelAnim.snapTo(0f)
                travelAnim.animateTo(0.5f, tween(340, easing = FastOutSlowInEasing))
                activePlanetId = planet.id
                activeMoonId = moon?.id
                focusedEarthNoteId = null
                stage = CelestialStage.PLANET_DETAIL
                travelAnim.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                travelAnim.snapTo(0f)
            } else {
                activePlanetId = planet.id
                activeMoonId = moon?.id
                focusedEarthNoteId = null
                stage = CelestialStage.PLANET_DETAIL
            }
            travelBannerText = null
        }
    }

    fun flyEarthTo(targetLat: Float, targetLon: Float, targetZoom: Float = 1.16f, noteId: String? = null) {
        scope.launch {
            val fromLat = globeLatDeg
            val fromLon = globeLonDeg
            val dist = SolarWorldKeplerEngine.angularDistanceRad(fromLat, fromLon, targetLat, targetLon)
            flightTrailFrom = fromLat to fromLon
            flightTrailTo = targetLat to targetLon
            focusedEarthNoteId = noteId
            if (reduceMotion) {
                globeLatDeg = targetLat
                globeLonDeg = targetLon
                globeZoom = targetZoom
                flyAnim.snapTo(1f)
                return@launch
            }
            val durationMs = (540 + (dist / PI.toFloat()) * 620).toInt().coerceIn(520, 1180)
            flyAnim.snapTo(0f)
            flyAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMs, easing = FastOutSlowInEasing),
            ) {
                val pt = SolarWorldKeplerEngine.greatCircleInterpolate(fromLat, fromLon, targetLat, targetLon, value)
                globeLatDeg = pt.latDeg
                globeLonDeg = pt.lonDeg
                globeZoom = SolarWorldKeplerEngine.vanWijkAltitudeZoomFactor(dist, value, baseZoom = targetZoom)
            }
            globeLatDeg = targetLat
            globeLonDeg = targetLon
            globeZoom = targetZoom
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Filtered notes for current celestial body (Moon or Planet)
    val bodyNotes = remember(notes, activePlanetId, activeMoonId, stage) {
        val active = notes.filterNot { it.isTrashed }
        when {
            stage == CelestialStage.ORRERY -> active.take(6)
            activeMoonId != null -> active.filter { it.planetId == activePlanetId && it.moonId == activeMoonId }
            else -> active.filter { it.planetId == activePlanetId && it.moonId == null }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(VaelithPrimitives.Obsidian950, VaelithPrimitives.Obsidian900, VaelithPrimitives.Midnight800),
                ),
            ),
    ) {
        // ==================== MAIN 3D CELESTIAL CANVAS ====================
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stage, activePlanetId, planets, simElapsedSec, orreryTilt, orreryZoom, globeLatDeg, globeLonDeg, globeZoom) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (stage == CelestialStage.ORRERY) {
                            orreryTilt = (orreryTilt + dragAmount.y * 0.002f).coerceIn(0.24f, 0.88f)
                        } else {
                            globeLonDeg = ((globeLonDeg - dragAmount.x * 0.32f + 540f) % 360f) - 180f
                            globeLatDeg = (globeLatDeg + dragAmount.y * 0.28f).coerceIn(-75f, 75f)
                        }
                    }
                }
                .pointerInput(stage, activePlanetId, planets, simElapsedSec, orreryTilt, orreryZoom, globeLatDeg, globeLonDeg, globeZoom) {
                    detectTapGestures { tap ->
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.42f
                        if (stage == CelestialStage.ORRERY) {
                            val maxOrbit = min(size.width, size.height) * 0.44f * orreryZoom
                            val hit = planets.minByOrNull { p ->
                                val pos = SolarWorldKeplerEngine.planetPosition2D(p, simElapsedSec, maxOrbit, orreryTilt)
                                hypot(tap.x - (cx + pos.x), tap.y - (cy + pos.y))
                            }
                            if (hit != null) {
                                val pos = SolarWorldKeplerEngine.planetPosition2D(hit, simElapsedSec, maxOrbit, orreryTilt)
                                if (hypot(tap.x - (cx + pos.x), tap.y - (cy + pos.y)) < 68f) {
                                    travelToPlanet(hit)
                                }
                            }
                        } else if (activePlanet.isEarth && activeMoon == null) {
                            // Hit-test front-hemisphere Earth note pins by coordinates
                            val radius = min(size.width, size.height) * 0.30f * globeZoom * activePlanet.radiusScale.coerceIn(0.75f, 1.35f)
                            val hitPin = earthNotePins.mapNotNull { (note, coord) ->
                                val proj = projectGeo3D(coord.latDeg, coord.lonDeg, globeLatDeg, globeLonDeg, cx, cy, radius)
                                if (proj.z > 0.05f) {
                                    Triple(note, coord, hypot(tap.x - proj.x, tap.y - proj.y))
                                } else null
                            }.minByOrNull { it.third }
                            if (hitPin != null && hitPin.third < 56f) {
                                flyEarthTo(hitPin.second.latDeg, hitPin.second.lonDeg, targetZoom = 1.24f, noteId = hitPin.first.id)
                            }
                        } else if (activeMoon == null && activePlanet.moons.isNotEmpty()) {
                            // Hit-test orbiting moons around non-Earth planet!
                            val radius = min(size.width, size.height) * 0.26f * activePlanet.radiusScale.coerceIn(0.65f, 1.45f)
                            val hitMoon = activePlanet.moons.firstOrNull { m ->
                                val mp = SolarWorldKeplerEngine.moonPosition3D(m, simElapsedSec, radius)
                                hypot(tap.x - (cx + mp.dx), tap.y - (cy + mp.dy)) < 48f
                            }
                            if (hitMoon != null) travelToPlanet(activePlanet, hitMoon)
                        }
                    }
                },
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f
            val warpIntensity = sin(travelAnim.value * PI.toFloat()).coerceIn(0f, 1f)

            // 1. Multi-Depth Starfield & Warp Star-Streaks during Space Travel
            drawStarfieldWithWarp(stars, warpIntensity, simElapsedSec)

            if (stage == CelestialStage.ORRERY) {
                val maxOrbit = min(size.width, size.height) * 0.44f * orreryZoom
                // Draw Elliptical Orbits
                planets.filterNot { it.isSun }.forEach { planet ->
                    val a = planet.orbitDistance * maxOrbit
                    val b = a * sqrt((1f - planet.eccentricity * planet.eccentricity).coerceIn(0.3f, 1f)) * orreryTilt
                    val shift = a * planet.eccentricity * 0.45f
                    drawOval(
                        color = parseHexColor(planet.atmosphereHex, Color(0xFF7BE3FF)).copy(alpha = 0.22f),
                        topLeft = Offset(cx - a - shift, cy - b),
                        size = Size(a * 2f, b * 2f),
                        style = Stroke(width = 1.6f),
                    )
                }

                // Draw Sun & Planets sorted by Y depth (front/back realism!)
                val positioned = planets.map { p ->
                    val pos = SolarWorldKeplerEngine.planetPosition2D(p, simElapsedSec, maxOrbit, orreryTilt)
                    p to Offset(cx + pos.x, cy + pos.y)
                }.sortedBy { it.second.y }

                positioned.forEach { (planet, center) ->
                    val r = (15f * planet.effectiveRadius * orreryZoom).coerceIn(8f, 44f)
                    drawCinematicPlanetBody(planet, center, r, simElapsedSec, showMoonsInMini = true)
                    val count = noteCountsByPlanet[planet.id] ?: 0
                    val label = if (count > 0) "${planet.nameAr} ($count)" else planet.nameAr
                    drawArabicLabel(label, center.x, center.y + r + 24f, Color(0xFFE6F2FF), 26f)
                }
            } else {
                // ==================== PLANET / EARTH / MOON DETAIL VIEW ====================
                val scalePulse = 1f - 0.18f * warpIntensity
                val hostRadius = (min(size.width, size.height) * 0.29f * globeZoom * activePlanet.radiusScale.coerceIn(0.65f, 1.45f) * scalePulse)
                    .coerceIn(70f, min(size.width, size.height) * 0.41f)

                if (activeMoon != null) {
                    // Focused Moon Surface View
                    val moonCol = parseHexColor(activeMoon.primaryColorHex, Color(0xFFE2E8F0))
                    drawMoonHero(Offset(cx, cy), hostRadius * 0.78f, moonCol, activeMoon.nameAr)
                } else {
                    // Back-side orbiting moons (z < 0)
                    activePlanet.moons.forEach { moon ->
                        val mp = SolarWorldKeplerEngine.moonPosition3D(moon, simElapsedSec, hostRadius)
                        if (mp.dz < 0f) {
                            drawOrbitingMoon(Offset(cx + mp.dx, cy + mp.dy), (hostRadius * moon.radiusFactor).coerceIn(10f, 26f), moon)
                        }
                    }

                    if (activePlanet.isEarth) {
                        drawCinematicEarthWithContinents(
                            center = Offset(cx, cy),
                            radius = hostRadius,
                            camLatDeg = globeLatDeg,
                            camLonDeg = globeLonDeg,
                            earthNotePins = earthNotePins,
                            focusedNoteId = focusedEarthNoteId,
                            earthNoteArcs = earthNoteArcs,
                            flightFrom = flightTrailFrom,
                            flightTo = flightTrailTo,
                            flightProgress = flyAnim.value,
                            phaseSec = simElapsedSec,
                        )
                    } else {
                        drawCinematicPlanetBody(activePlanet, Offset(cx, cy), hostRadius, simElapsedSec, showMoonsInMini = false)
                    }

                    // Front-side orbiting moons (z >= 0)
                    activePlanet.moons.forEach { moon ->
                        val mp = SolarWorldKeplerEngine.moonPosition3D(moon, simElapsedSec, hostRadius)
                        if (mp.dz >= 0f) {
                            val mc = Offset(cx + mp.dx, cy + mp.dy)
                            val mr = (hostRadius * moon.radiusFactor).coerceIn(11f, 28f)
                            drawOrbitingMoon(mc, mr, moon)
                            drawArabicLabel("🌙 ${moon.nameAr}", mc.x, mc.y + mr + 22f, Color(0xFFCBD5E1), 24f)
                        }
                    }
                }
            }
        }

        // ==================== TOP GLASS HUD HEADER ====================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = VaelithPrimitives.Midnight800.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, VaelithPrimitives.Violet400.copy(alpha = 0.35f)),
                    ) {
                        IconButton(
                            onClick = {
                                when {
                                    activeMoonId != null -> activeMoonId = null
                                    stage == CelestialStage.PLANET_DETAIL -> stage = CelestialStage.ORRERY
                                    else -> onOpenDrawer()
                                }
                            },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = if (stage == CelestialStage.ORRERY) Icons.Rounded.Menu else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع / القائمة",
                                tint = VaelithPrimitives.Platinum200,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = when {
                                stage == CelestialStage.ORRERY -> "المجموعة الشمسية"
                                activeMoon != null -> "قمر ${activeMoon.nameAr} (${activePlanet.nameAr})"
                                activePlanet.isEarth -> "كوكب الأرض · القارات"
                                else -> "كوكب ${activePlanet.nameAr}"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = VaelithPrimitives.Ivory100,
                        )
                        Text(
                            text = if (stage == CelestialStage.ORRERY) "مدارات كبلر · انقر أي كوكب للانتقال إليه"
                            else activeMoon?.subtitleAr ?: activePlanet.subtitleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = VaelithPrimitives.Platinum400,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (stage == CelestialStage.ORRERY) {
                        GlassCircleHudBtn(
                            icon = if (orbitsRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            desc = "تشغيل/إيقاف المدار",
                            onClick = { orbitsRunning = !orbitsRunning },
                        )
                        GlassCircleHudBtn(
                            icon = Icons.Rounded.Add,
                            desc = "إضافة كوكب جديد",
                            onClick = { showCreatePlanetDialog = true },
                        )
                    } else {
                        GlassCircleHudBtn(
                            icon = Icons.Rounded.Tune,
                            desc = "تغيير حجم الكوكب",
                            onClick = { showResizeDialog = true },
                        )
                    }
                }
            }

            // Space-Travel Telemetry Banner
            AnimatedVisibility(visible = travelBannerText != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VaelithPrimitives.Midnight800.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, VaelithPrimitives.Violet400.copy(alpha = 0.55f)),
                ) {
                    Text(
                        text = travelBannerText.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = VaelithPrimitives.Violet300,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            // Quick Continent Flight Bar when inside Earth
            if (stage == CelestialStage.PLANET_DETAIL && activePlanet.isEarth && activeMoon == null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WorldCountryDirectory.CONTINENTS) { cont ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = VaelithPrimitives.Midnight800.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, VaelithPrimitives.Midnight600),
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable {
                                flyEarthTo(cont.centerLatDeg, cont.centerLonDeg, targetZoom = cont.zoomScale, noteId = null)
                            },
                        ) {
                            Text(
                                text = cont.nameAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = VaelithPrimitives.Platinum200,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Direct Planet/Moon Space-Travel Quick Bar
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(planets) { p ->
                    val isCurrent = stage == CelestialStage.PLANET_DETAIL && activePlanet.id == p.id && activeMoon == null
                    val cnt = noteCountsByPlanet[p.id] ?: 0
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) VaelithPrimitives.Violet400.copy(alpha = 0.22f) else VaelithPrimitives.Obsidian850.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, if (isCurrent) VaelithPrimitives.Violet400 else VaelithPrimitives.Midnight600.copy(alpha = 0.7f)),
                        modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { travelToPlanet(p) },
                    ) {
                        Text(
                            text = if (cnt > 0) "${p.nameAr} · $cnt" else p.nameAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) VaelithPrimitives.Violet300 else VaelithPrimitives.Platinum200,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // ==================== BOTTOM ARCHITECTURAL DOCK SHEET ====================
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = VaelithPrimitives.Obsidian900.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, VaelithPrimitives.Midnight600),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 76.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Orbital Speed Controls in Orrery OR Active Planet Action Bar
                if (stage == CelestialStage.ORRERY) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("سرعة الدورة الفلكية: ${"%.1f".format(timeSpeed)}x", style = MaterialTheme.typography.labelMedium, color = VaelithPrimitives.Platinum200)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5f, 1f, 3f, 8f).forEach { spd ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (timeSpeed == spd) VaelithPrimitives.Violet400.copy(alpha = 0.24f) else VaelithPrimitives.Midnight800,
                                    border = BorderStroke(1.dp, if (timeSpeed == spd) VaelithPrimitives.Violet400 else VaelithPrimitives.Midnight600),
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { timeSpeed = spd },
                                ) {
                                    Text("${spd}x", fontSize = 11.sp, color = VaelithPrimitives.Platinum50, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }
                } else {
                    // Moons Quick Switcher inside any planet
                    if (activePlanet.moons.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (activeMoon == null) VaelithPrimitives.Violet400.copy(alpha = 0.22f) else VaelithPrimitives.Midnight800,
                                    border = BorderStroke(1.dp, if (activeMoon == null) VaelithPrimitives.Violet400 else VaelithPrimitives.Midnight600),
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { activeMoonId = null },
                                ) {
                                    Text(activePlanet.nameAr, style = MaterialTheme.typography.labelSmall, color = VaelithPrimitives.Platinum50, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                            items(activePlanet.moons) { m ->
                                val isCur = activeMoon?.id == m.id
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCur) VaelithPrimitives.Violet400.copy(alpha = 0.22f) else VaelithPrimitives.Midnight800,
                                    border = BorderStroke(1.dp, if (isCur) VaelithPrimitives.Violet300 else VaelithPrimitives.Midnight600),
                                    modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { travelToPlanet(activePlanet, m) },
                                ) {
                                    Text("قمر ${m.nameAr}", style = MaterialTheme.typography.labelSmall, color = VaelithPrimitives.Platinum200, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    activeMoon != null -> "ملاحظات قمر ${activeMoon.nameAr} (${bodyNotes.size})"
                                    else -> "ملاحظات ${activePlanet.nameAr} (${bodyNotes.size})"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = VaelithPrimitives.Ivory100,
                            )
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    val id = vm.createNoteForCelestialLocation(
                                        planetId = activePlanet.id,
                                        moonId = activeMoon?.id,
                                        countryCode = null,
                                        geoLat = if (activePlanet.isEarth && activeMoon == null) globeLatDeg else null,
                                        geoLon = if (activePlanet.isEarth && activeMoon == null) globeLonDeg else null,
                                    )
                                    onOpenNote(id)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = VaelithPrimitives.Violet400, contentColor = VaelithPrimitives.Obsidian900),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ملاحظة هنا",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (bodyNotes.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(bodyNotes.take(8), key = { it.id }) { note ->
                                val isFocused = focusedEarthNoteId == note.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isFocused) VaelithPrimitives.Violet400.copy(alpha = 0.18f) else VaelithPrimitives.Midnight800,
                                    border = BorderStroke(1.dp, if (isFocused) VaelithPrimitives.Violet400 else VaelithPrimitives.Midnight600),
                                    modifier = Modifier.width(190.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenNote(note.id) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (note.isSecretLocked) "ملاحظة سرّية" else deriveDisplayTitle(note.title, note.content),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VaelithPrimitives.Platinum50,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { transferNoteTarget = note },
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "نقل لكوكب/قمر", tint = VaelithPrimitives.Violet300, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== DIALOG 1: CREATE CUSTOM PLANET ====================
    if (showCreatePlanetDialog) {
        CreateCustomPlanetDialog(
            onCreate = { rec ->
                vm.saveCustomPlanet(rec)
                showCreatePlanetDialog = false
            },
            onDismiss = { showCreatePlanetDialog = false },
        )
    }

    // ==================== DIALOG 2: RESIZE ACTIVE PLANET ====================
    if (showResizeDialog) {
        var scaleDraft by remember(activePlanet.id) { mutableFloatStateOf(activePlanet.radiusScale) }
        Dialog(onDismissRequest = { showResizeDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = c.surface, border = BorderStroke(1.dp, c.primary.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("🪐 حجم كوكب ${activePlanet.nameAr}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                    Text("الحجم الحالي: ${"%.2f".format(scaleDraft)}x", color = c.primary)
                    Slider(value = scaleDraft, onValueChange = { scaleDraft = it }, valueRange = 0.5f..2.2f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (activePlanet.isCustom) {
                            TextButton(
                                onClick = {
                                    vm.deleteCustomPlanet(activePlanet.id)
                                    stage = CelestialStage.ORRERY
                                    showResizeDialog = false
                                },
                            ) { Text("حذف الكوكب", color = c.error) }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { showResizeDialog = false }) { Text("إلغاء", color = c.muted) }
                        Button(
                            onClick = {
                                vm.resizePlanet(activePlanet.id, scaleDraft)
                                showResizeDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                        ) { Text("حفظ الحجم", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    // ==================== DIALOG 3: TRANSFER NOTE BETWEEN PLANETS / MOONS ====================
    val movingNote = transferNoteTarget
    if (movingNote != null) {
        Dialog(onDismissRequest = { transferNoteTarget = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = c.surface, border = BorderStroke(1.dp, c.primary.copy(alpha = 0.5f))) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🚀 نقل «${deriveDisplayTitle(movingNote.title, movingNote.content)}»", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                    LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(planets) { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = c.surfaceTint.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                    vm.moveNoteToCelestialBody(movingNote.id, p.id, null, null, null, null)
                                    transferNoteTarget = null
                                },
                            ) {
                                Text("🪐 ${p.nameAr}", color = c.foreground, modifier = Modifier.padding(11.dp))
                            }
                            p.moons.forEach { m ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.background.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth().padding(start = 18.dp, top = 4.dp).clip(RoundedCornerShape(10.dp)).clickable {
                                        vm.moveNoteToCelestialBody(movingNote.id, p.id, m.id, null, null, null)
                                        transferNoteTarget = null
                                    },
                                ) {
                                    Text("🌙 ${m.nameAr} (${p.nameAr})", color = c.secondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(9.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassCircleHudBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = VaelithPrimitives.Midnight800.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, VaelithPrimitives.Violet400.copy(alpha = 0.35f)),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
            Icon(icon, contentDescription = desc, tint = VaelithPrimitives.Platinum200, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun CreateCustomPlanetDialog(
    onCreate: (CustomPlanetRecord) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = MoriyumiTheme.colors
    var name by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var moonName by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("#A882FF") }
    var radiusScale by remember { mutableFloatStateOf(1.1f) }
    var hasRings by remember { mutableStateOf(true) }
    val palette = listOf("#7BE3FF", "#A882FF", "#F5C469", "#34D399", "#FB7185", "#FB923C")

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = c.surface, border = BorderStroke(1.dp, c.primary.copy(alpha = 0.5f))) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🪐 إنشاء كوكب جديد في منظومتك", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = c.foreground)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم الكوكب (مثلاً: روايتي)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("وصف مختصر") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = moonName, onValueChange = { moonName = it }, label = { Text("اسم قمر تابع (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.forEach { hex ->
                        val col = parseHexColor(hex, c.primary)
                        Box(
                            modifier = Modifier.size(30.dp).clip(CircleShape).background(col).clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) { if (colorHex == hex) Text("✓", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
                Text("حجم الكوكب: ${"%.1f".format(radiusScale)}x", style = MaterialTheme.typography.labelSmall, color = c.muted)
                Slider(value = radiusScale, onValueChange = { radiusScale = it }, valueRange = 0.6f..2.0f)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("حلقات فلكية حول الكوكب", color = c.foreground)
                    Switch(checked = hasRings, onCheckedChange = { hasRings = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء", color = c.muted) }
                    Button(
                        onClick = {
                            val moons = if (moonName.isNotBlank()) listOf(SolarMoonDef("m_${UUID.randomUUID().toString().take(6)}", moonName.trim(), "قمر مخصّص")) else emptyList()
                            onCreate(
                                CustomPlanetRecord(
                                    id = "planet_${UUID.randomUUID().toString().take(8)}",
                                    nameAr = name.trim().ifBlank { "كوكب جديد" },
                                    subtitleAr = subtitle.trim().ifBlank { "عالم خاص بملاحظاتك" },
                                    primaryColorHex = colorHex,
                                    accentColorHex = colorHex,
                                    atmosphereHex = colorHex,
                                    radiusScale = radiusScale,
                                    orbitDistance = 1.38f,
                                    hasRings = hasRings,
                                    moons = moons,
                                ),
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary, contentColor = c.onPrimary),
                    ) { Text("إنشاء الكوكب", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

// ==================== 3D PROJECTION & CINEMATIC PLANET / EARTH RENDERERS ====================

private data class Projected3D(val x: Float, val y: Float, val z: Float)

private fun projectGeo3D(
    latDeg: Float,
    lonDeg: Float,
    camLatDeg: Float,
    camLonDeg: Float,
    cx: Float,
    cy: Float,
    radius: Float,
): Projected3D {
    val lat = latDeg * (PI / 180.0)
    val lon = (lonDeg - camLonDeg) * (PI / 180.0)
    val pitch = camLatDeg * (PI / 180.0)

    val x0 = cos(lat) * sin(lon)
    val y0 = sin(lat)
    val z0 = cos(lat) * cos(lon)

    val y1 = y0 * cos(pitch) - z0 * sin(pitch)
    val z1 = y0 * sin(pitch) + z0 * cos(pitch)

    return Projected3D(
        x = (cx + x0 * radius).toFloat(),
        y = (cy - y1 * radius).toFloat(),
        z = z1.toFloat(),
    )
}

private fun DrawScope.drawStarfieldWithWarp(
    stars: List<Triple<Float, Float, Float>>,
    warpIntensity: Float,
    elapsedSec: Float,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.42f
    stars.forEachIndexed { i, (sx, sy, depth) ->
        val x = sx * size.width
        val y = sy * size.height
        val twinkle = 0.45f + 0.55f * ((sin(elapsedSec * 1.6f + i) + 1f) * 0.5f)
        val alpha = (0.28f + depth * 0.55f) * twinkle
        if (warpIntensity > 0.05f) {
            val dx = x - cx
            val dy = y - cy
            val streakLen = warpIntensity * depth * 54f
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            drawLine(
                color = Color(0xFFBEEBFF).copy(alpha = alpha),
                start = Offset(x, y),
                end = Offset(x + (dx / dist) * streakLen, y + (dy / dist) * streakLen),
                strokeWidth = 1.4f + depth * 1.6f,
            )
        } else {
            drawCircle(
                color = Color(0xFFE0F2FE).copy(alpha = alpha),
                radius = 1.1f + depth * 1.6f,
                center = Offset(x, y),
            )
        }
    }
}

private fun DrawScope.drawCinematicPlanetBody(
    planet: SolarPlanetDef,
    center: Offset,
    radius: Float,
    elapsedSec: Float,
    showMoonsInMini: Boolean,
) {
    val primary = parseHexColor(planet.primaryColorHex, Color(0xFF38BDF8))
    val accent = parseHexColor(planet.accentColorHex, Color(0xFF1D4ED8))
    val atmo = parseHexColor(planet.atmosphereHex, Color(0xFF7BE3FF))

    // Back Ring Half (Saturn / Uranus / Custom Rings)
    if (planet.hasRings) {
        drawPlanetRingHalf(center, radius, parseHexColor(planet.ringColorHex, Color(0xFFEAD6A8)), frontHalf = false)
    }

    // Atmospheric Corona / Fresnel Halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(atmo.copy(alpha = if (planet.isSun) 0.58f else 0.34f), Color.Transparent),
            center = center,
            radius = radius * if (planet.isSun) 2.25f else 1.55f,
        ),
        radius = radius * if (planet.isSun) 2.25f else 1.55f,
        center = center,
    )

    // Illuminated 3D Sphere Gradient (Directional Sunlight Top-Right -> Crescent Night Terminator Bottom-Left)
    val litOffset = Offset(center.x + radius * 0.34f, center.y - radius * 0.34f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (planet.isSun) listOf(Color(0xFFFFFBEB), primary, accent)
            else listOf(atmo.copy(alpha = 0.9f), primary, accent, Color(0xFF040A16)),
            center = litOffset,
            radius = radius * 1.68f,
        ),
        radius = radius,
        center = center,
    )

    // Iconic Jupiter Atmospheric Storm Bands + Great Red Spot
    if (planet.id == "jupiter" && radius > 22f) {
        for (band in -2..2) {
            val by = center.y + band * radius * 0.28f
            val halfW = sqrt((radius * radius - (by - center.y) * (by - center.y)).coerceAtLeast(0f)) * 0.94f
            drawLine(
                color = (if (band % 2 == 0) Color(0xFFFDE68A) else Color(0xFF9A3412)).copy(alpha = 0.32f),
                start = Offset(center.x - halfW, by),
                end = Offset(center.x + halfW, by),
                strokeWidth = radius * 0.14f,
            )
        }
        drawOval(
            color = Color(0xFFDC2626).copy(alpha = 0.52f),
            topLeft = Offset(center.x + radius * 0.12f, center.y + radius * 0.14f),
            size = Size(radius * 0.36f, radius * 0.22f),
        )
    }

    // Specular Atmospheric Rim
    drawCircle(
        color = atmo.copy(alpha = 0.45f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.8f),
    )

    // Front Ring Half crossing IN FRONT of planet!
    if (planet.hasRings) {
        drawPlanetRingHalf(center, radius, parseHexColor(planet.ringColorHex, Color(0xFFEAD6A8)), frontHalf = true)
    }

    // Subtle mini moons in Orrery view
    if (showMoonsInMini && planet.moons.isNotEmpty() && radius >= 14f) {
        planet.moons.take(2).forEach { m ->
            val mp = SolarWorldKeplerEngine.moonPosition3D(m, elapsedSec, radius)
            drawCircle(
                color = parseHexColor(m.primaryColorHex, Color.White),
                radius = (radius * 0.17f).coerceIn(2.5f, 5.5f),
                center = Offset(center.x + mp.dx * 0.9f, center.y + mp.dy * 0.9f),
            )
        }
    }
}

private fun DrawScope.drawPlanetRingHalf(center: Offset, radius: Float, ringColor: Color, frontHalf: Boolean) {
    val rx = radius * 1.92f
    val ry = radius * 0.54f
    val startAngle = if (frontHalf) 0f else 180f
    drawArc(
        color = ringColor.copy(alpha = if (frontHalf) 0.68f else 0.36f),
        startAngle = startAngle,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - rx, center.y - ry),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = (radius * 0.22f).coerceIn(3f, 22f)),
    )
    drawArc(
        color = Color.White.copy(alpha = if (frontHalf) 0.32f else 0.16f),
        startAngle = startAngle,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - rx * 0.86f, center.y - ry * 0.86f),
        size = Size(rx * 1.72f, ry * 1.72f),
        style = Stroke(width = (radius * 0.08f).coerceIn(1.5f, 8f)),
    )
}

private fun DrawScope.drawOrbitingMoon(center: Offset, radius: Float, moon: SolarMoonDef) {
    val col = parseHexColor(moon.primaryColorHex, Color(0xFFE2E8F0))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, col, Color(0xFF1E293B)),
            center = Offset(center.x + radius * 0.3f, center.y - radius * 0.3f),
            radius = radius * 1.5f,
        ),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawMoonHero(center: Offset, radius: Float, color: Color, nameAr: String) {
    drawCircle(
        brush = Brush.radialGradient(listOf(color.copy(alpha = 0.35f), Color.Transparent), center, radius * 1.5f),
        radius = radius * 1.5f,
        center = center,
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, color, Color(0xFF0F172A)),
            center = Offset(center.x + radius * 0.32f, center.y - radius * 0.32f),
            radius = radius * 1.6f,
        ),
        radius = radius,
        center = center,
    )
    drawArabicLabel("🌙 $nameAr", center.x, center.y + radius + 36f, Color(0xFFFDE68A), 34f)
}

private fun DrawScope.drawCinematicEarthWithContinents(
    center: Offset,
    radius: Float,
    camLatDeg: Float,
    camLonDeg: Float,
    earthNotePins: List<Pair<NoteItem, GeoPoint>>,
    focusedNoteId: String?,
    earthNoteArcs: List<Pair<GeoPoint, GeoPoint>>,
    flightFrom: Pair<Float, Float>?,
    flightTo: Pair<Float, Float>?,
    flightProgress: Float,
    phaseSec: Float,
) {
    // 1. Atmospheric Fresnel Glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.36f), Color.Transparent),
            center = center,
            radius = radius * 1.38f,
        ),
        radius = radius * 1.38f,
        center = center,
    )

    // 2. Deep Sapphire Ocean Sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF1E6FA8), Color(0xFF0C3B68), Color(0xFF051830)),
            center = Offset(center.x + radius * 0.28f, center.y - radius * 0.28f),
            radius = radius * 1.55f,
        ),
        radius = radius,
        center = center,
    )

    // 3. Subtle Graticule Lat/Lon Lines (front hemisphere only)
    for (latDeg in listOf(-60f, -30f, 0f, 30f, 60f)) {
        val path = Path()
        var started = false
        for (lonStep in -180..180 step 10) {
            val p = projectGeo3D(latDeg, lonStep.toFloat(), camLatDeg, camLonDeg, center.x, center.y, radius)
            if (p.z > 0.02f) {
                if (!started) { path.moveTo(p.x, p.y); started = true } else path.lineTo(p.x, p.y)
            } else {
                started = false
            }
        }
        drawPath(path, color = VaelithPrimitives.Platinum200.copy(alpha = if (latDeg == 0f) 0.20f else 0.09f), style = Stroke(width = 1.2f))
    }

    // 4. Offline Vector Continents & Coastlines (Back-hemisphere culled)
    WorldContinentPolygons.POLYGONS.forEach { poly ->
        val path = Path()
        var started = false
        var visibleCount = 0
        poly.forEach { (lat, lon) ->
            val p = projectGeo3D(lat, lon, camLatDeg, camLonDeg, center.x, center.y, radius)
            if (p.z > -0.04f) {
                visibleCount++
                if (!started) { path.moveTo(p.x, p.y); started = true } else path.lineTo(p.x, p.y)
            } else {
                started = false
            }
        }
        if (visibleCount >= 3) {
            drawPath(path, color = Color(0xFF22A07B).copy(alpha = 0.42f))
            drawPath(path, color = Color(0xFF66E6B0).copy(alpha = 0.78f), style = Stroke(width = 2.2f))
        }
    }

    // 5. Coordinate-based [[WikiLink]] Orbital Arcs between Earth notes
    earthNoteArcs.forEach { (src, dst) ->
        val arcPath = Path()
        var started = false
        for (step in 0..18) {
            val t = step / 18f
            val pt = SolarWorldKeplerEngine.greatCircleInterpolate(src.latDeg, src.lonDeg, dst.latDeg, dst.lonDeg, t)
            val lift = 1f + sin(t * PI.toFloat()) * 0.22f
            val p = projectGeo3D(pt.latDeg, pt.lonDeg, camLatDeg, camLonDeg, center.x, center.y, radius * lift)
            if (p.z > 0f) {
                if (!started) { arcPath.moveTo(p.x, p.y); started = true } else arcPath.lineTo(p.x, p.y)
            } else started = false
        }
        drawPath(arcPath, color = VaelithPrimitives.Violet300.copy(alpha = 0.80f), style = Stroke(width = 2.6f))
    }

    // 6. Active Great-Circle Flight Trail Arc during Continent Flyover
    if (flightFrom != null && flightTo != null && flightProgress < 0.99f) {
        val trail = Path()
        var started = false
        val steps = 20
        for (i in 0..steps) {
            val t = (i / steps.toFloat()) * flightProgress
            val pt = SolarWorldKeplerEngine.greatCircleInterpolate(flightFrom.first, flightFrom.second, flightTo.first, flightTo.second, t)
            val lift = 1f + sin(t * PI.toFloat()) * 0.16f
            val p = projectGeo3D(pt.latDeg, pt.lonDeg, camLatDeg, camLonDeg, center.x, center.y, radius * lift)
            if (p.z > 0f) {
                if (!started) { trail.moveTo(p.x, p.y); started = true } else trail.lineTo(p.x, p.y)
            }
        }
        drawPath(trail, color = VaelithPrimitives.Violet400.copy(alpha = 0.9f), style = Stroke(width = 3.2f))
    }

    // 7. Coordinate Note Pins on Earth (no country labels)
    val placedLabels = mutableListOf<Offset>()
    earthNotePins.forEach { (note, coord) ->
        val p = projectGeo3D(coord.latDeg, coord.lonDeg, camLatDeg, camLonDeg, center.x, center.y, radius)
        if (p.z <= 0.14f) return@forEach

        val isFocused = note.id == focusedNoteId
        val pinRadius = if (isFocused) 8.5f else 6.5f
        val pinColor = if (isFocused) VaelithPrimitives.Violet300 else Color(0xFFF5C469)

        if (isFocused) {
            val pulse = 1.7f + 0.8f * ((sin(phaseSec * 3.5f) + 1f) * 0.5f)
            drawCircle(VaelithPrimitives.Violet400.copy(alpha = 0.48f), radius = pinRadius * pulse, center = Offset(p.x, p.y), style = Stroke(width = 2.2f))
        }
        drawCircle(pinColor, radius = pinRadius, center = Offset(p.x, p.y))

        val labelPt = Offset(p.x, p.y - pinRadius - 10f)
        val collides = placedLabels.any { existing ->
            kotlin.math.abs(existing.x - labelPt.x) < 110f && kotlin.math.abs(existing.y - labelPt.y) < 30f
        }
        if (isFocused || !collides) {
            placedLabels += labelPt
            val noteLabel = if (note.isSecretLocked) "ملاحظة سرّية" else deriveDisplayTitle(note.title, note.content).take(20)
            drawArabicLabel(
                text = noteLabel,
                x = labelPt.x,
                y = labelPt.y,
                color = if (isFocused) VaelithPrimitives.Violet300 else VaelithPrimitives.Ivory100,
                textSizePx = if (isFocused) 27f else 22f,
            )
        }
    }

    // 8. Specular Atmospheric Rim
    drawCircle(VaelithPrimitives.Violet400.copy(alpha = 0.45f), radius = radius, center = center, style = Stroke(width = 2.2f))
}

private fun DrawScope.drawArabicLabel(text: String, x: Float, y: Float, color: Color, textSizePx: Float) {
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            textSize = textSizePx
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.argb(200, 2, 8, 20))
        }
        drawText(text, x, y, paint)
    }
}
