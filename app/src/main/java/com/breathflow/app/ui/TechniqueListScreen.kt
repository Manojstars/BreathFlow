package com.breathflow.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.breathflow.app.CueVoice
import com.breathflow.app.Prefs
import com.breathflow.app.SessionRecord
import com.breathflow.app.Technique
import com.breathflow.app.allTechniques
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class HomeTab(val label: String, val glyph: Glyph) {
    HOME("Home", Glyph.HOME),
    EXPLORE("Explore", Glyph.COMPASS),
    JOURNEY("Journey", Glyph.JOURNEY),
    YOU("You", Glyph.PERSON)
}

/** The app's front door: four tabs under one starry sky. */
@Composable
fun HomeScreen(
    prefs: Prefs,
    voice: CueVoice,
    onSelect: (Technique) -> Unit,
    onDailyBegin: (Technique) -> Unit
) {
    var tab by remember { mutableStateOf(HomeTab.HOME) }
    val ambient = rememberAmbient()
    // Re-read whenever the Home tab is shown again (a session may just have ended).
    val refreshKey = tab

    Box(modifier = Modifier.fillMaxSize()) {
        StarfieldBackground(ambient = ambient)
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(200)) },
                    label = "homeTabs"
                ) { current ->
                    when (current) {
                        HomeTab.HOME -> HomeTabContent(
                            prefs = prefs,
                            refreshKey = refreshKey,
                            ambient = ambient,
                            onSelect = onSelect,
                            onDailyBegin = onDailyBegin,
                            onSeeAll = { tab = HomeTab.EXPLORE }
                        )
                        HomeTab.EXPLORE -> ExploreTabContent(onSelect = onSelect)
                        HomeTab.JOURNEY -> JourneyTabContent(prefs = prefs, refreshKey = refreshKey)
                        HomeTab.YOU -> YouTabContent(prefs = prefs, voice = voice)
                    }
                }
            }
            BottomBar(tab = tab, onTab = { tab = it })
        }
    }
}

@Composable
private fun BottomBar(tab: HomeTab, onTab: (HomeTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xE60B0820))
            .border(width = 0.8.dp, color = Night.GlassBorder)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        HomeTab.entries.forEach { item ->
            val selected = item == tab
            val tint = if (selected) Night.Gold else Night.TextLow
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(role = Role.Tab) { onTab(item) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlyphCanvas(item.glyph, tint, Modifier.size(23.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.label,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = tint
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Home tab
// ---------------------------------------------------------------------------

@Composable
private fun HomeTabContent(
    prefs: Prefs,
    refreshKey: HomeTab,
    ambient: Float,
    onSelect: (Technique) -> Unit,
    onDailyBegin: (Technique) -> Unit,
    onSeeAll: () -> Unit
) {
    val streak = remember(refreshKey) { prefs.streakDays() }
    val historyDays = remember(refreshKey) { prefs.history().map { it.epochDay }.toSet() }
    val calendar = Calendar.getInstance()
    val greeting = when (calendar.get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        in 17..22 -> "GOOD EVENING"
        else -> "GOOD NIGHT"
    }
    val dayName = SimpleDateFormat("EEEE", Locale.ENGLISH).format(Date())
    val dateLine = dayName +
        if (streak > 0) " · Day $streak of your streak" else " · Begin your streak today"
    val daily = remember {
        val pool = listOf("478", "box", "sigh", "resonance", "belly", "equal", "ujjayi")
            .mapNotNull { id -> allTechniques.firstOrNull { it.id == id } }
        pool[calendar.get(Calendar.DAY_OF_YEAR) % pool.size]
    }
    val dailyIdentity = identityOf(daily)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = greeting,
                    style = MaterialTheme.typography.labelLarge,
                    color = Night.Gold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = dateLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.TextMid
                )
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Night.SunsetBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "M", color = Night.Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        // The last seven days as dots — gold where a practice landed
        val nowMs = System.currentTimeMillis()
        val todayDay = Math.floorDiv(nowMs + TimeZone.getDefault().getOffset(nowMs), 86_400_000L)
        val weekLetters = listOf("S", "M", "T", "W", "T", "F", "S")
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            (6 downTo 0).forEach { back ->
                val day = todayDay - back
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .then(
                                if (day in historyDays) Modifier.background(Night.Gold)
                                else Modifier.background(Night.GlassFill)
                                    .border(1.dp, Night.GlassBorder, CircleShape)
                            )
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = weekLetters[((day + 4) % 7).toInt()],
                        fontSize = 10.sp,
                        color = Night.TextLow
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = buildAnnotatedString {
                append("Breathe into\nthe ")
                withStyle(
                    SpanStyle(
                        brush = Brush.horizontalGradient(listOf(Night.Gold, Color(0xFFF0A58A), Night.Lavender)),
                        fontWeight = FontWeight.Bold
                    )
                ) { append("night sky") }
            },
            style = MaterialTheme.typography.displaySmall,
            color = Night.TextHi,
            lineHeight = 42.sp
        )
        Spacer(Modifier.height(18.dp))

        // Daily Breath hero card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF2C2168), Color(0xFF171238))
                    )
                )
                .border(1.dp, Night.GlassBorder, RoundedCornerShape(28.dp))
                .clickable(role = Role.Button) { onSelect(daily) }
                .padding(20.dp)
        ) {
            LungsArt(
                fill = 0.46f - 0.10f * kotlin.math.cos(ambient * 2f * Math.PI.toFloat() * 6f),
                fillTop = Color(0xFFF7CE7B),
                fillBottom = dailyIdentity.colorA,
                haloColor = dailyIdentity.colorA,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .width(92.dp)
                    .height(118.dp)
            )
            Column {
                Text(
                    text = "DAILY BREATH",
                    style = MaterialTheme.typography.labelLarge,
                    color = Night.Gold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = daily.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Night.TextHi,
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${durationLabel(daily).replace("About ", "")} · ${dailyIdentity.tagline}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.TextMid,
                    modifier = Modifier.fillMaxWidth(0.78f)
                )
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .clickable(role = Role.Button) { onDailyBegin(daily) }
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Night.Ink),
                        contentAlignment = Alignment.Center
                    ) {
                        GlyphCanvas(Glyph.PLAY, Color.White, Modifier.size(11.dp))
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(text = "Begin", color = Night.Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Intent sections with gradient art tiles
        intentOrder.forEach { intent ->
            val techniques = techniquesForIntent(intent)
            if (techniques.isEmpty()) return@forEach
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "For ${intent.lowercase()}",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Night.TextHi,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.Lavender,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { onSeeAll() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                techniques.forEach { technique -> IntentTile(technique, onSelect) }
            }
        }

        // All practices
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "All practices",
                style = MaterialTheme.typography.headlineSmall,
                color = Night.TextHi,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${allTechniques.size} techniques",
                style = MaterialTheme.typography.bodyMedium,
                color = Night.Lavender
            )
        }
        Spacer(Modifier.height(6.dp))
        allTechniques.forEach { technique ->
            TechniqueRow(technique, onSelect)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun IntentTile(technique: Technique, onSelect: (Technique) -> Unit) {
    val identity = identityOf(technique)
    Column(
        modifier = Modifier
            .width(168.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(identity.colorB.copy(alpha = 0.85f), identity.colorB.copy(alpha = 0.45f)),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .border(1.dp, Night.GlassBorder, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button) { onSelect(technique) }
            .padding(15.dp)
    ) {
        Text(
            text = identity.intentWord.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f),
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = technique.name,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = patternChip(technique),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

/** One practice row: medallion, name + origin, pattern chip, chevron. */
@Composable
fun TechniqueRow(technique: Technique, onSelect: (Technique) -> Unit) {
    val identity = identityOf(technique)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onSelect(technique) }
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Medallion(identity = identity, size = 50.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = technique.name,
                style = MaterialTheme.typography.titleMedium,
                color = Night.TextHi
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = technique.origin,
                style = MaterialTheme.typography.bodySmall,
                color = Night.TextLow,
                maxLines = 1
            )
        }
        Text(
            text = patternChip(technique),
            style = MaterialTheme.typography.labelMedium,
            color = Night.Gold,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(0.32f)
        )
        GlyphCanvas(Glyph.CHEVRON, Night.TextLow, Modifier.size(16.dp))
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(Color.White.copy(alpha = 0.07f))
    )
}

// ---------------------------------------------------------------------------
// Explore tab — the library grouped by tradition
// ---------------------------------------------------------------------------

@Composable
private fun ExploreTabContent(onSelect: (Technique) -> Unit) {
    val groups = allTechniques.groupBy { it.origin.substringBefore(" ·") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Explore",
            style = MaterialTheme.typography.headlineLarge,
            color = Night.TextHi
        )
        Text(
            text = "Every practice, grouped by the tradition it comes from.",
            style = MaterialTheme.typography.bodyMedium,
            color = Night.TextMid
        )
        groups.forEach { (tradition, techniques) ->
            Spacer(Modifier.height(20.dp))
            Text(
                text = tradition.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = Night.Gold
            )
            Spacer(Modifier.height(4.dp))
            techniques.forEach { TechniqueRow(it, onSelect) }
        }
        Spacer(Modifier.height(18.dp))
    }
}

// ---------------------------------------------------------------------------
// Journey tab — streak and the on-device session log
// ---------------------------------------------------------------------------

@Composable
private fun JourneyTabContent(prefs: Prefs, refreshKey: HomeTab) {
    val history = remember(refreshKey) { prefs.history() }
    val streak = remember(refreshKey) { prefs.streakDays() }
    val totalSessions = remember(refreshKey) { prefs.totalSessions() }
    val totalMinutes = remember(refreshKey) { prefs.totalMinutes() }
    val formatter = SimpleDateFormat("EEE d MMM", Locale.ENGLISH).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Your journey",
            style = MaterialTheme.typography.headlineLarge,
            color = Night.TextHi
        )
        Text(
            text = "Kept on this phone only — no account, no server.",
            style = MaterialTheme.typography.bodyMedium,
            color = Night.TextMid
        )
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            JourneyStat(value = "$streak", label = if (streak == 1) "DAY STREAK" else "DAY STREAK", modifier = Modifier.weight(1f))
            JourneyStat(value = "$totalSessions", label = "SESSIONS", modifier = Modifier.weight(1f))
            JourneyStat(value = "$totalMinutes", label = "MINUTES", modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(20.dp))
        WeekChart(history = history)
        Spacer(Modifier.height(22.dp))
        Text(
            text = "HISTORY",
            style = MaterialTheme.typography.labelLarge,
            color = Night.TextLow
        )
        Spacer(Modifier.height(8.dp))
        if (history.isEmpty()) {
            GlassBox(modifier = Modifier.fillMaxWidth(), corner = 20.dp) {
                Text(
                    text = "No sessions yet. Your first practice will appear here — and start your streak.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.TextMid,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            history.take(30).forEach { record -> HistoryRow(record, formatter) }
        }
        Spacer(Modifier.height(18.dp))
    }
}

/** The last seven days of practice as a small bar chart inside a glass card. */
@Composable
private fun WeekChart(history: List<SessionRecord>) {
    val nowMs = System.currentTimeMillis()
    val today = Math.floorDiv(nowMs + TimeZone.getDefault().getOffset(nowMs), 86_400_000L)
    val days = (6 downTo 0).map { today - it }  // oldest → today
    val minutes = days.map { day -> history.filter { it.epochDay == day }.sumOf { it.seconds } / 60 }
    val maxMinutes = minutes.maxOrNull() ?: 0
    val letters = listOf("S", "M", "T", "W", "T", "F", "S")

    GlassBox(modifier = Modifier.fillMaxWidth(), corner = 20.dp) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "This week",
                style = MaterialTheme.typography.titleMedium,
                color = Night.TextHi
            )
            if (maxMinutes <= 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Your week of breath will appear here",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.TextMid
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                days.forEachIndexed { i, day ->
                    val mins = minutes[i]
                    val isToday = i == days.lastIndex
                    val barDp = if (maxMinutes > 0) {
                        8f + (mins.toFloat() / maxMinutes) * 88f
                    } else 8f
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (isToday && mins > 0) {
                            Text(
                                text = "$mins",
                                style = MaterialTheme.typography.labelMedium,
                                color = Night.Gold,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Spacer(Modifier.height(15.dp))
                        }
                        Spacer(Modifier.height(4.dp))
                        Box(
                            modifier = Modifier.height(96.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(barDp.dp)
                                    .clip(
                                        RoundedCornerShape(
                                            topStart = 11.dp, topEnd = 11.dp,
                                            bottomStart = 3.dp, bottomEnd = 3.dp
                                        )
                                    )
                                    .then(
                                        if (isToday) Modifier.background(
                                            Brush.verticalGradient(Night.Sunset)
                                        )
                                        else Modifier.background(Night.Sky.copy(alpha = 0.55f))
                                    )
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = letters[((day + 4) % 7).toInt()],
                            fontSize = 10.sp,
                            color = Night.TextLow
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JourneyStat(value: String, label: String, modifier: Modifier = Modifier) {
    GlassBox(modifier = modifier, corner = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.headlineMedium, color = Night.Gold)
            Spacer(Modifier.height(3.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = Night.TextLow)
        }
    }
}

@Composable
private fun HistoryRow(record: SessionRecord, formatter: SimpleDateFormat) {
    val technique = allTechniques.firstOrNull { it.id == record.techniqueId }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        technique?.let { Medallion(identity = identityOf(it), size = 40.dp) }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = technique?.name ?: record.techniqueId,
                style = MaterialTheme.typography.bodyLarge,
                color = Night.TextHi
            )
            Text(
                text = formatter.format(Date(record.epochDay * 86_400_000L)),
                style = MaterialTheme.typography.bodySmall,
                color = Night.TextLow
            )
        }
        Text(
            text = "${record.seconds / 60}:${"%02d".format(record.seconds % 60)}",
            style = MaterialTheme.typography.bodyMedium,
            color = Night.TextMid
        )
    }
}

// ---------------------------------------------------------------------------
// You tab — the person, and the app's few settings
// ---------------------------------------------------------------------------

@Composable
private fun YouTabContent(prefs: Prefs, voice: CueVoice) {
    var voiceOn by remember { mutableStateOf(voice.voiceEnabled) }
    var soundOn by remember { mutableStateOf(voice.soundEnabled) }
    var hapticsOn by remember { mutableStateOf(prefs.hapticsOn) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(Night.SunsetBrush),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "M", color = Night.Ink, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(text = "Manu", style = MaterialTheme.typography.headlineSmall, color = Night.TextHi)
                Text(
                    text = "Breathing under the night sky",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Night.TextMid
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "SETTINGS",
            style = MaterialTheme.typography.labelLarge,
            color = Night.TextLow
        )
        Spacer(Modifier.height(6.dp))
        YouToggleRow(
            title = "Voice guide",
            subtitle = "Spoken cues at each phase change",
            checked = voiceOn,
            onChange = {
                voiceOn = it
                voice.voiceEnabled = it
                prefs.voiceOn = it
            }
        )
        YouToggleRow(
            title = "Ambient sound",
            subtitle = "Breath sounds and singing-bowl chimes",
            checked = soundOn,
            onChange = {
                soundOn = it
                voice.soundEnabled = it
                prefs.soundOn = it
            }
        )
        YouToggleRow(
            title = "Haptics",
            subtitle = "A gentle tap as each phase changes",
            checked = hapticsOn,
            onChange = {
                hapticsOn = it
                prefs.hapticsOn = it
            }
        )
        Spacer(Modifier.height(20.dp))
        GlassBox(modifier = Modifier.fillMaxWidth(), corner = 20.dp) {
            Text(
                text = "BreathFlow 1.4 · Night Sky, Living Light.\nEvery technique follows its researched protocol; your history never leaves this phone. If your phone's reduce-motion setting is on, BreathFlow calms its animations to match.",
                style = MaterialTheme.typography.bodyMedium,
                color = Night.TextMid,
                modifier = Modifier.padding(16.dp)
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun YouToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = Night.TextHi)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = Night.TextLow)
        }
        GradientToggle(checked = checked, onChange = onChange)
    }
}
