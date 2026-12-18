package com.ivantorbey.ecran.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivantorbey.ecran.domain.BatteryState
import com.ivantorbey.ecran.domain.FrenchFormat
import com.ivantorbey.ecran.domain.buildAgendaLines
import com.ivantorbey.ecran.domain.nightClockShift
import com.ivantorbey.ecran.ui.icons.LineIcons
import com.ivantorbey.ecran.ui.theme.EcranColors
import com.ivantorbey.ecran.ui.theme.EcranTheme
import java.time.LocalDateTime

/** Reference canvas: a 20:9 phone in landscape (~915 × 412 dp). Everything scales from it. */
private val DesignWidth = 915.dp
private val DesignHeight = 412.dp

@Composable
fun DashboardRoute(
    onNightModeChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val battery = rememberBatteryState()
    LaunchedEffect(state.isNight) { onNightModeChanged(state.isNight) }
    DashboardScreen(state, battery = battery, onOpenSettings = onOpenSettings)
}

/** Hidden entry to the settings: keep a finger on the clock for 3 seconds. */
private fun Modifier.longPress3s(onLongPress: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        val released = withTimeoutOrNull(3_000) { waitForUpOrCancellation() }
        if (released == null) onLongPress()
    }
}

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
    battery: BatteryState? = null,
    onOpenSettings: () -> Unit = {},
) {
    val background = if (state.isNight) Color.Black else EcranColors.Background
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            // Edge to edge: keep the content clear of the camera cutout.
            .windowInsetsPadding(WindowInsets.displayCutout),
        contentAlignment = Alignment.Center,
    ) {
        // Scale the design canvas to the screen and ignore the system font scale:
        // this is a wall display, its layout must not move.
        val scale = minOf(maxWidth / DesignWidth, maxHeight / DesignHeight)
        val density = LocalDensity.current
        val scaled = remember(density, scale) { Density(density.density * scale, fontScale = 1f) }
        val width = maxWidth / scale
        val height = maxHeight / scale
        CompositionLocalProvider(LocalDensity provides scaled) {
            Box(Modifier.requiredSize(width, height)) {
                if (state.isNight) {
                    NightContent(state.now, onOpenSettings)
                } else {
                    if (state.data.rain != null) {
                        RainOverlay(color = EcranColors.Rain, modifier = Modifier.fillMaxSize())
                    }
                    DayContent(state, battery, onOpenSettings)
                }
            }
        }
    }
}

/** Night: pure black, the time alone in very dark grey, moved every 10 minutes (OLED). */
@Composable
private fun NightContent(now: LocalDateTime, onOpenSettings: () -> Unit) {
    val shift = remember(now) { nightClockShift(now) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 28.dp),
        contentAlignment = BiasAlignment(shift.x, shift.y),
    ) {
        ClockText(
            FrenchFormat.time(now),
            color = EcranColors.NightClock,
            fontSize = 150.sp,
            modifier = Modifier.longPress3s(onOpenSettings),
        )
    }
}

@Composable
private fun DayContent(state: DashboardUiState, battery: BatteryState?, onOpenSettings: () -> Unit) {
    val data = state.data
    val now = state.now
    val agendaLines = remember(data.agenda, data.rain, now) {
        buildAgendaLines(data.agenda, data.rain, now)
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 22.dp),
    ) {
        // Header: clock on the left, date and chips on the right.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            ClockText(
                FrenchFormat.time(now),
                color = EcranColors.TextPrimary,
                modifier = Modifier.longPress3s(onOpenSettings),
            )
            Spacer(Modifier.weight(1f))
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                DateText(FrenchFormat.date(now.toLocalDate()))
                data.rain?.let { rain ->
                    InfoChip(
                        text = FrenchFormat.rainChip(rain, now.toLocalTime()),
                        icon = LineIcons.Umbrella,
                        color = EcranColors.Rain,
                        pulse = true,
                    )
                }
                // All of today's birthdays share one chip, so the header never grows past two chips.
                if (data.birthdays.isNotEmpty()) {
                    InfoChip(
                        text = data.birthdays.joinToString(" · "),
                        icon = LineIcons.Candle,
                        color = EcranColors.PostItPaper,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Body: today | trains + sea | post-it.
        Row(
            Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            TodaySection(agendaLines, Modifier.weight(1.08f), accessMissing = data.calendarAccessMissing)
            Spacer(Modifier.width(28.dp))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                TrainsSection(data.trainTowardsNice, data.trainTowardsCannes, now, loading = data.trainsLoading)
                Spacer(Modifier.weight(1f))
                data.weather?.let { WeatherLine(it) }
                Spacer(Modifier.height(8.dp))
                data.seaTemperature?.let { SeaTemperatureLine(it) }
            }
            data.postIt?.let { postIt ->
                Spacer(Modifier.width(32.dp))
                PostItNote(
                    message = postIt.message,
                    modifier = Modifier
                        .width(190.dp)
                        .padding(top = 8.dp),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Footer: verse of the day, offline indicator, phone battery.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                data.verse?.let { VerseLine(it.text, "${it.reference} · ${it.translation}") }
            }
            if (data.isOffline) {
                Spacer(Modifier.width(16.dp))
                OfflineIndicator()
            }
            battery?.let {
                Spacer(Modifier.width(16.dp))
                BatteryIndicator(it)
            }
        }
    }
}

@Preview(widthDp = 915, heightDp = 412, showBackground = true, backgroundColor = 0xFF0E1014)
@Composable
private fun DashboardPreview() {
    val now = LocalDateTime.of(2026, 12, 14, 15, 32)
    EcranTheme {
        DashboardScreen(DashboardUiState(now, PreviewData.fakeData(now)), battery = BatteryState(82, charging = true))
    }
}

@Preview(widthDp = 915, heightDp = 412, showBackground = true, backgroundColor = 0xFF0E1014)
@Composable
private fun DashboardEmptyPreview() {
    val now = LocalDateTime.of(2026, 12, 14, 9, 5)
    EcranTheme {
        DashboardScreen(
            DashboardUiState(now, com.ivantorbey.ecran.domain.DashboardData(isOffline = true)),
            battery = BatteryState(14, charging = false),
        )
    }
}

@Preview(widthDp = 915, heightDp = 412, showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun DashboardNightPreview() {
    val now = LocalDateTime.of(2026, 12, 15, 2, 14)
    EcranTheme {
        DashboardScreen(DashboardUiState(now, PreviewData.fakeData(now), isNight = true))
    }
}
