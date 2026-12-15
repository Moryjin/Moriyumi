package com.moryjin.vaelith.desktop.ui.studios

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moryjin.moriyumi.core.model.CustomPlanetRecord
import com.moryjin.moriyumi.core.model.DefaultSolarSystem
import com.moryjin.moriyumi.core.model.NoteItem
import com.moryjin.moriyumi.core.model.SolarPlanetDef
import com.moryjin.moriyumi.core.model.WorldCountryDirectory
import com.moryjin.moriyumi.core.model.deriveDisplayTitle
import com.moryjin.vaelith.desktop.state.DesktopVaultController
import com.moryjin.vaelith.desktop.ui.theme.LocalReduceMotion
import com.moryjin.vaelith.desktop.ui.theme.VaelithDesktopTheme
import com.moryjin.vaelith.desktop.ui.theme.VaelithGlassCard
import com.moryjin.vaelith.desktop.ui.theme.VaelithPrimaryButton
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object SolarAndEarthLogic {
    fun mergePlanets(
        defaults: List<SolarPlanetDef>,
        customs: List<CustomPlanetRecord>,
    ): List<SolarPlanetDef> {
        val overrides = customs.filter { it.isOverrideForDefault }.associateBy { it.id }
        val base = defaults.map { def ->
            val ov = overrides[def.id]
            if (ov != null) {
                def.copy(
                    nameAr = ov.nameAr,
                    subtitleAr = ov.subtitleAr,
                    primaryColorHex = ov.primaryColorHex,
                    accentColorHex = ov.accentColorHex,
                    atmosphereHex = ov.atmosphereHex,
                    radiusScale = ov.radiusScale,
                    orbitDistance = ov.orbitDistance,
                    eccentricity = ov.eccentricity,
                    hasRings = ov.hasRings,
                    moons = ov.moons.ifEmpty { def.moons },
                )
            } else {
                def
            }
        }
        val added = customs.filterNot { it.isOverrideForDefault }.map { rec ->
            SolarPlanetDef(
                id = rec.id,
                nameAr = rec.nameAr,
                subtitleAr = rec.subtitleAr,
                primaryColorHex = rec.primaryColorHex,
                accentColorHex = rec.accentColorHex,
                atmosphereHex = rec.atmosphereHex,
                baseRadiusFactor = 0.82f,
                orbitDistance = rec.orbitDistance,
                eccentricity = rec.eccentricity,
                hasRings = rec.hasRings,
                radiusScale = rec.radiusScale,
                isCustom = true,
                moons = rec.moons,
            )
        }
        return base + added
    }

    fun filterNotesByPlanet(notes: List<NoteItem>, planetId: String): List<NoteItem> =
        notes.filter { !it.isTrashed && it.planetId == planetId }

    fun filterNotesByCountry(notes: List<NoteItem>, countryCode: String): List<NoteItem> =
        notes.filter { !it.isTrashed && it.countryCode.equals(countryCode, ignoreCase = true) }
}

private fun hexToColor(hex: String, fallback: Color): Color = runCatching {
    Color(("FF" + hex.removePrefix("#")).toLong(16))
}.getOrDefault(fallback)

@Composable
fun SolarSystemAndEarthStudio(
    controller: DesktopVaultController,
) {
    val c = VaelithDesktopTheme.colors
    val reduceMotion = LocalReduceMotion.current
    val customPlanets by controller.repo.customPlanets.collectAsState()
    val summaries by controller.repo.activeSummaries.collectAsState()
    val uiScope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    var allNotes by remember { mutableStateOf<List<NoteItem>>(emptyList()) }
    LaunchedEffect(summaries) {
        allNotes = controller.repo.getAllActiveNotesOnce(unlockSecrets = false)
    }

    val planets = remember(customPlanets) { SolarAndEarthLogic.mergePlanets(DefaultSolarSystem.PLANETS, customPlanets) }
    var earthMapMode by remember { mutableStateOf(false) }
    var selectedPlanetId by remember { mutableStateOf(DefaultSolarSystem.EARTH_ID) }
    var selectedContinentId by remember { mutableStateOf(WorldCountryDirectory.CONTINENTS.first().id) }
    var selectedCountryCode by remember { mutableStateOf<String?>(null) }
    var newPlanetName by remember { mutableStateOf("") }
    var orbitTilt by remember { mutableStateOf(0.46f) }
    var orbitYaw by remember { mutableStateOf(0f) }
    var simTimeSec by remember { mutableStateOf(0f) }

    LaunchedEffect(reduceMotion, earthMapMode) {
        if (reduceMotion || earthMapMode) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = ((ns - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                    simTimeSec += dt
                }
                lastNs = ns
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        VaelithGlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(if (earthMapMode) Icons.Rounded.TravelExplore else Icons.Rounded.Public, contentDescription = null, tint = c.primary)
                    Column {
                        Text(if (earthMapMode) "خريطة دول كوكب الأرض (${WorldCountryDirectory.COUNTRIES.size} دولة)" else "النظام الشمسي 3D والكواكب المخصّصة", style = MaterialTheme.typography.titleLarge, color = c.foreground)
                        Text("اسحب بالماوس لتدوير المنظور واستكشاف ملاحظاتك الموزّعة على الكواكب والدول", style = MaterialTheme.typography.bodySmall, color = c.muted)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!earthMapMode) c.primary.copy(alpha = 0.22f) else c.surface,
                        border = BorderStroke(1.dp, if (!earthMapMode) c.primary else c.border),
                        modifier = Modifier.clickable { earthMapMode = false },
                    ) {
                        Text("النظام الشمسي 3D", style = MaterialTheme.typography.labelLarge, color = c.foreground, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (earthMapMode) c.primary.copy(alpha = 0.22f) else c.surface,
                        border = BorderStroke(1.dp, if (earthMapMode) c.primary else c.border),
                        modifier = Modifier.clickable { earthMapMode = true },
                    ) {
                        Text("خريطة دول الأرض", style = MaterialTheme.typography.labelLarge, color = c.foreground, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Left: Interactive 3D Solar or Earth Map Canvas
            VaelithGlassCard(modifier = Modifier.weight(1.7f).fillMaxHeight(), contentPadding = PaddingValues(12.dp)) {
                if (!earthMapMode) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                orbitYaw += drag.x * 0.008f
                                orbitTilt = (orbitTilt + drag.y * 0.004f).coerceIn(0.22f, 0.92f)
                            }
                        },
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxRadius = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(80f)

                        // Deep-space starfield
                        for (s in 0 until 70) {
                            val sx = ((s * 197.3f) % 1f) * size.width
                            val sy = ((s * 311.7f) % 1f) * size.height
                            drawCircle(Color.White.copy(alpha = 0.18f + (s % 5) * 0.08f), radius = if (s % 7 == 0) 1.8f else 1.1f, center = Offset(sx, sy))
                        }

                        // Orbital ellipses + Keplerian 3D planets
                        planets.forEach { planet ->
                            val rOrbit = planet.orbitDistance * maxRadius
                            if (!planet.isSun && rOrbit > 6f) {
                                drawOval(
                                    color = c.border.copy(alpha = 0.45f),
                                    topLeft = Offset(cx - rOrbit, cy - rOrbit * orbitTilt),
                                    size = Size(rOrbit * 2f, rOrbit * 2f * orbitTilt),
                                    style = Stroke(width = 1.1f),
                                )
                            }
                            val angle = planet.initialAngleRad + orbitYaw + simTimeSec * planet.keplerAngularSpeed
                            val px = cx + cos(angle) * rOrbit
                            val py = cy + sin(angle) * rOrbit * orbitTilt
                            val pr = (planet.effectiveRadius * 16f).coerceIn(7f, 34f)
                            val primaryColor = hexToColor(planet.primaryColorHex, c.primary)
                            val atmoColor = hexToColor(planet.atmosphereHex, c.primary)

                            drawCircle(
                                brush = Brush.radialGradient(listOf(atmoColor.copy(alpha = 0.42f), Color.Transparent), center = Offset(px, py), radius = pr * 2.1f),
                                radius = pr * 2.1f,
                                center = Offset(px, py),
                            )
                            if (planet.hasRings) {
                                drawOval(
                                    color = hexToColor(planet.ringColorHex, Color(0xFFE5CFA3)).copy(alpha = 0.7f),
                                    topLeft = Offset(px - pr * 1.9f, py - pr * 0.55f),
                                    size = Size(pr * 3.8f, pr * 1.1f),
                                    style = Stroke(width = 2.6f),
                                )
                            }
                            drawCircle(color = primaryColor, radius = pr, center = Offset(px, py))
                            if (planet.id == selectedPlanetId) {
                                drawCircle(color = Color.White, radius = pr + 4f, center = Offset(px, py), style = Stroke(width = 2f))
                            }
                            // Moons
                            planet.moons.forEach { moon ->
                                val ma = moon.phaseOffsetRad + simTimeSec * moon.speedFactor
                                val mr = pr * moon.orbitRadiusFactor
                                drawCircle(
                                    color = hexToColor(moon.primaryColorHex, Color.LightGray),
                                    radius = (pr * moon.radiusFactor).coerceIn(2.5f, 7f),
                                    center = Offset(px + cos(ma) * mr, py + sin(ma) * mr * orbitTilt),
                                )
                            }
                            val label = textMeasurer.measure(planet.nameAr, TextStyle(color = c.foreground, fontSize = 11.sp))
                            drawText(label, topLeft = Offset(px - label.size.width / 2f, py + pr + 5f))
                        }
                    }
                } else {
                    // Earth Countries Map Projection (Equirectangular Atlas on Skia Canvas)
                    val continentCountries = remember(selectedContinentId) {
                        WorldCountryDirectory.COUNTRIES.filter { it.continentId == selectedContinentId }
                    }
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                            WorldCountryDirectory.CONTINENTS.forEach { cont ->
                                val active = cont.id == selectedContinentId
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (active) c.primary.copy(alpha = 0.22f) else c.surface,
                                    border = BorderStroke(1.dp, if (active) c.primary else c.border),
                                    modifier = Modifier.clickable { selectedContinentId = cont.id; selectedCountryCode = null },
                                ) {
                                    Text(cont.nameAr, style = MaterialTheme.typography.labelSmall, color = c.foreground, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                }
                            }
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Latitude/Longitude graticule
                            for (i in 1..5) {
                                val y = size.height * i / 6f
                                drawLine(c.border.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), 1f)
                            }
                            for (j in 1..7) {
                                val x = size.width * j / 8f
                                drawLine(c.border.copy(alpha = 0.25f), Offset(x, 0f), Offset(x, size.height), 1f)
                            }
                            WorldCountryDirectory.COUNTRIES.forEach { country ->
                                val x = ((country.lonDeg + 180f) / 360f) * size.width
                                val y = ((90f - country.latDeg) / 180f) * size.height
                                val inContinent = country.continentId == selectedContinentId
                                val noteCount = allNotes.count { it.countryCode.equals(country.code, ignoreCase = true) }
                                val isSel = country.code == selectedCountryCode
                                val r = when {
                                    isSel -> 9f
                                    noteCount > 0 -> 7f
                                    inContinent -> 5f
                                    else -> 3f
                                }
                                drawCircle(
                                    color = when {
                                        isSel -> Color.White
                                        noteCount > 0 -> c.success
                                        inContinent -> c.primary
                                        else -> c.muted.copy(alpha = 0.35f)
                                    },
                                    radius = r,
                                    center = Offset(x, y),
                                )
                                if (inContinent && (country.priority == 1 || isSel || noteCount > 0)) {
                                    val lbl = textMeasurer.measure(country.nameAr, TextStyle(color = c.foreground, fontSize = 10.sp))
                                    drawText(lbl, topLeft = Offset((x - lbl.size.width / 2f).coerceIn(4f, size.width - lbl.size.width - 4f), (y + r + 2f).coerceAtMost(size.height - 16f)))
                                }
                            }
                        }
                    }
                }
            }

            // Right Inspector: Planets/Countries List + Custom Planet Creator + Filtered Notes
            VaelithGlassCard(modifier = Modifier.weight(0.95f).fillMaxHeight(), contentPadding = PaddingValues(16.dp)) {
                if (!earthMapMode) {
                    Text("كواكب المنظومة (${planets.size})", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPlanetName,
                            onValueChange = { newPlanetName = it },
                            placeholder = { Text("اسم كوكب مخصّص...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        VaelithPrimaryButton(
                            text = "إنشاء",
                            icon = Icons.Rounded.Add,
                            onClick = {
                                val name = newPlanetName.trim()
                                if (name.isNotEmpty()) {
                                    newPlanetName = ""
                                    uiScope.launch {
                                        val rec = CustomPlanetRecord(
                                            id = "planet_${UUID.randomUUID().toString().take(6)}",
                                            nameAr = name,
                                            orbitDistance = (0.95f + (customPlanets.size * 0.12f)).coerceAtMost(1.35f),
                                            hasRings = customPlanets.size % 2 == 0,
                                        )
                                        controller.repo.upsertCustomPlanet(rec)
                                        selectedPlanetId = rec.id
                                    }
                                }
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val planetNotes = remember(allNotes, selectedPlanetId) { SolarAndEarthLogic.filterNotesByPlanet(allNotes, selectedPlanetId) }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(planets, key = { it.id }) { p ->
                            val isSel = p.id == selectedPlanetId
                            val count = allNotes.count { it.planetId == p.id }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) c.primary.copy(alpha = 0.18f) else c.surfaceElevated,
                                border = BorderStroke(1.dp, if (isSel) c.primary else c.border),
                                modifier = Modifier.fillMaxWidth().clickable { selectedPlanetId = p.id },
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(p.nameAr, style = MaterialTheme.typography.titleSmall, color = c.foreground)
                                        Text(p.subtitleAr, style = MaterialTheme.typography.labelSmall, color = c.muted)
                                    }
                                    Text("$count", style = MaterialTheme.typography.labelMedium, color = c.primary)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("ملاحظات الكوكب المحدد (${planetNotes.size})", style = MaterialTheme.typography.labelLarge, color = c.primary)
                    planetNotes.take(4).forEach { note ->
                        Text(
                            text = "• ${deriveDisplayTitle(note.title, note.content)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.foreground,
                            modifier = Modifier.padding(vertical = 3.dp).clickable { uiScope.launch { controller.openNote(note.id) } },
                        )
                    }
                } else {
                    val continentCountries = remember(selectedContinentId) {
                        WorldCountryDirectory.COUNTRIES.filter { it.continentId == selectedContinentId }
                    }
                    Text("دول القارة (${continentCountries.size})", style = MaterialTheme.typography.titleMedium, color = c.foreground)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        items(continentCountries, key = { it.code }) { country ->
                            val isSel = country.code == selectedCountryCode
                            val count = allNotes.count { it.countryCode.equals(country.code, ignoreCase = true) }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSel) c.primary.copy(alpha = 0.18f) else c.surfaceElevated,
                                border = BorderStroke(1.dp, if (isSel) c.primary else c.border),
                                modifier = Modifier.fillMaxWidth().clickable { selectedCountryCode = country.code },
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${country.nameAr} (${country.code})", style = MaterialTheme.typography.bodySmall, color = c.foreground)
                                    Text("$count", style = MaterialTheme.typography.labelSmall, color = c.success)
                                }
                            }
                        }
                    }
                    selectedCountryCode?.let { code ->
                        val cNotes = SolarAndEarthLogic.filterNotesByCountry(allNotes, code)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("ملاحظات $code (${cNotes.size})", style = MaterialTheme.typography.labelLarge, color = c.success)
                        cNotes.take(4).forEach { note ->
                            Text(
                                text = "• ${deriveDisplayTitle(note.title, note.content)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = c.foreground,
                                modifier = Modifier.padding(vertical = 3.dp).clickable { uiScope.launch { controller.openNote(note.id) } },
                            )
                        }
                    }
                }
            }
        }
    }
}
