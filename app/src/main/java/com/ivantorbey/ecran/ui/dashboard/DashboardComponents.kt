package com.ivantorbey.ecran.ui.dashboard

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ivantorbey.ecran.domain.AgendaLine
import com.ivantorbey.ecran.domain.Departure
import com.ivantorbey.ecran.domain.Direction
import com.ivantorbey.ecran.domain.FrenchFormat
import com.ivantorbey.ecran.domain.LineState
import com.ivantorbey.ecran.domain.TodayWeather
import com.ivantorbey.ecran.domain.TrainStatus
import com.ivantorbey.ecran.domain.WeatherKind
import com.ivantorbey.ecran.domain.label
import com.ivantorbey.ecran.domain.weatherKind
import com.ivantorbey.ecran.domain.minutesUntil
import com.ivantorbey.ecran.ui.icons.LineIcons
import com.ivantorbey.ecran.ui.theme.BaseText
import com.ivantorbey.ecran.ui.theme.EcranColors
import com.ivantorbey.ecran.ui.theme.LocalAccent
import com.ivantorbey.ecran.ui.theme.SpaceGrotesk
import java.time.LocalDateTime
import kotlin.math.roundToInt

// ---------------------------------------------------------------- Clock & date

/** Cap height of Space Grotesk digits, as a fraction of the font size. */
private const val DigitCapHeight = 0.70f

@Composable
fun ClockText(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 180.sp,
) {
    Text(
        text = text,
        // Keep only the digits' box (no ascent/descent padding) so the layout stays tight.
        modifier = modifier.layout { measurable, constraints ->
            val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
            val baseline = placeable[FirstBaseline]
            val capHeight = (fontSize.toPx() * DigitCapHeight).roundToInt()
            layout(placeable.width, capHeight) {
                placeable.place(0, capHeight - baseline)
            }
        },
        style = TextStyle(
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Medium,
            fontSize = fontSize,
            letterSpacing = (-5).sp,
            color = color,
        ),
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
fun DateText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = BaseText.copy(
            fontSize = 30.sp,
            fontWeight = FontWeight.Medium,
            color = EcranColors.TextPrimary,
        ),
        maxLines = 1,
    )
}

// ---------------------------------------------------------------- Chips

@Composable
fun InfoChip(
    text: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    pulse: Boolean = false,
) {
    val pulseAlpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "chipPulse")
        val value by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.55f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "chipAlpha",
        )
        value
    } else {
        1f
    }
    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .widthIn(max = 420.dp)
            .background(color.copy(alpha = 0.12f), shape)
            .border(1.dp, color.copy(alpha = 0.35f * pulseAlpha), shape)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(18.dp)
                .graphicsLayer { alpha = pulseAlpha },
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = BaseText.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium, color = color),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- Section header

@Composable
fun SectionHeader(title: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = EcranColors.TextMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = BaseText.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp,
                color = EcranColors.TextMuted,
            ),
        )
    }
}

// ---------------------------------------------------------------- Agenda

@Composable
fun TodaySection(
    lines: List<AgendaLine>,
    modifier: Modifier = Modifier,
    accessMissing: Boolean = false,
) {
    Column(modifier) {
        SectionHeader("Aujourd'hui", LineIcons.Calendar)
        Spacer(Modifier.height(10.dp))
        if (accessMissing) {
            Text(
                "Accès à l'agenda non autorisé",
                style = BaseText.copy(fontSize = 17.sp, color = EcranColors.TextMuted),
            )
            Spacer(Modifier.height(6.dp))
        } else if (lines.isEmpty()) {
            Text(
                "Rien de prévu aujourd'hui",
                style = BaseText.copy(fontSize = 19.sp, color = EcranColors.TextMuted),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            lines.forEach { line ->
                when (line) {
                    is AgendaLine.Event -> EventRow(line)
                    is AgendaLine.Rain -> RainRow(line)
                }
            }
        }
    }
}

@Composable
private fun AgendaRow(
    time: String,
    title: String,
    timeColor: Color,
    titleColor: Color,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    timeIsLabel: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = time,
            modifier = Modifier.width(70.dp),
            style = if (timeIsLabel) {
                BaseText.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = timeColor)
            } else {
                TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 21.sp,
                    color = timeColor,
                )
            },
            maxLines = 1,
        )
        if (leading != null) {
            leading()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            modifier = Modifier.weight(1f, fill = false),
            style = BaseText.copy(fontSize = 20.sp, color = titleColor),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
private fun EventRow(line: AgendaLine.Event) {
    val accent = LocalAccent.current
    val time = FrenchFormat.time(line.event.start)
    when (line.state) {
        LineState.Next -> AgendaRow(
            time = time,
            title = line.event.title,
            timeColor = accent,
            titleColor = accent,
            trailing = { line.minutesUntil?.let { Badge(FrenchFormat.inMinutes(it), accent) } },
        )
        LineState.Ongoing -> AgendaRow(
            time = time,
            title = line.event.title,
            timeColor = EcranColors.TextPrimary,
            titleColor = EcranColors.TextPrimary,
            trailing = { Badge("en cours", EcranColors.TextSecondary) },
        )
        LineState.Upcoming -> AgendaRow(
            time = time,
            title = line.event.title,
            timeColor = EcranColors.TextSecondary,
            titleColor = EcranColors.TextPrimary,
        )
        LineState.AllDay -> AgendaRow(
            time = "Journée",
            title = line.event.title,
            timeColor = EcranColors.TextSecondary,
            titleColor = EcranColors.TextPrimary,
            timeIsLabel = true,
        )
    }
}

@Composable
private fun RainRow(line: AgendaLine.Rain) {
    AgendaRow(
        time = FrenchFormat.time(line.alert.start),
        title = FrenchFormat.rainLine(line.alert),
        timeColor = EcranColors.Rain,
        titleColor = EcranColors.Rain,
        leading = {
            Icon(LineIcons.Umbrella, null, tint = EcranColors.Rain, modifier = Modifier.size(18.dp))
        },
    )
}

@Composable
private fun Badge(text: String, color: Color) {
    Text(
        text = text,
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        style = BaseText.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color),
        maxLines = 1,
    )
}

// ---------------------------------------------------------------- Trains

@Composable
fun TrainsSection(
    towardsNice: Departure?,
    towardsCannes: Departure?,
    now: LocalDateTime,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    Column(modifier) {
        SectionHeader("Trains · Golfe-Juan", LineIcons.Train)
        Spacer(Modifier.height(10.dp))
        if (loading) {
            Text(
                "Chargement des horaires…",
                style = BaseText.copy(fontSize = 17.sp, color = EcranColors.TextMuted),
            )
            return@Column
        }
        TrainRow(Direction.TowardsNice, towardsNice, now)
        Spacer(Modifier.height(10.dp))
        TrainRow(Direction.TowardsCannes, towardsCannes, now)
    }
}

@Composable
private fun TrainRow(direction: Direction, departure: Departure?, now: LocalDateTime) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (departure == null) {
            Spacer(Modifier.width(96.dp))
            Column {
                Text(
                    "Aucun train",
                    style = BaseText.copy(fontSize = 19.sp, color = EcranColors.TextMuted),
                )
                DirectionLabel(direction)
            }
            return@Row
        }
        val status = departure.status
        val cancelled = status == TrainStatus.Cancelled
        Text(
            text = FrenchFormat.time(departure.baseTime),
            modifier = Modifier.width(96.dp),
            style = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 32.sp,
                color = if (cancelled) EcranColors.TextMuted else EcranColors.TextPrimary,
                textDecoration = if (cancelled) TextDecoration.LineThrough else TextDecoration.None,
            ),
            maxLines = 1,
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = departure.destination,
                style = BaseText.copy(
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (cancelled) EcranColors.TextMuted else EcranColors.TextPrimary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            DirectionLabel(direction)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (!cancelled) {
                Text(
                    text = FrenchFormat.inMinutes(minutesUntil(now, departure.realTime)),
                    style = BaseText.copy(fontSize = 17.sp, color = EcranColors.TextSecondary),
                    maxLines = 1,
                )
            }
            Text(
                text = FrenchFormat.trainStatus(status),
                style = BaseText.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor(status),
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DirectionLabel(direction: Direction) {
    Text(
        text = FrenchFormat.direction(direction),
        style = BaseText.copy(fontSize = 14.sp, color = EcranColors.TextMuted),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun statusColor(status: TrainStatus): Color = when (status) {
    TrainStatus.OnTime -> EcranColors.OnTime
    is TrainStatus.Delayed -> EcranColors.Delayed
    TrainStatus.Cancelled -> EcranColors.Cancelled
    TrainStatus.Scheduled -> EcranColors.TextMuted
}

// ---------------------------------------------------------------- Weather

private fun weatherIcon(kind: WeatherKind, isDay: Boolean): ImageVector = when (kind) {
    WeatherKind.Clear -> if (isDay) LineIcons.Sun else LineIcons.Moon
    WeatherKind.PartlyCloudy -> if (isDay) LineIcons.CloudSun else LineIcons.Cloud
    WeatherKind.Cloudy -> LineIcons.Cloud
    WeatherKind.Fog -> LineIcons.Fog
    WeatherKind.Drizzle, WeatherKind.Rain, WeatherKind.Showers -> LineIcons.CloudRain
    WeatherKind.Snow -> LineIcons.CloudSnow
    WeatherKind.Storm -> LineIcons.CloudStorm
}

/** "☁ 11° Nuageux · 9° / 17° · Annecy" — current weather, today's range, town when not home. */
@Composable
fun WeatherLine(weather: TodayWeather, modifier: Modifier = Modifier) {
    val current = weather.current
    val code = current?.weatherCode ?: weather.daily?.weatherCode ?: return
    val isDay = current?.isDay ?: true
    val kind = weatherKind(code)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(
            weatherIcon(kind, isDay),
            contentDescription = null,
            tint = EcranColors.TextPrimary,
            modifier = Modifier.size(30.dp),
        )
        Spacer(Modifier.width(10.dp))
        if (current != null) {
            Text(
                FrenchFormat.degrees(current.temperature),
                style = TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 30.sp,
                    color = EcranColors.TextPrimary,
                ),
                maxLines = 1,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column {
            Text(
                kind.label(isDay),
                style = BaseText.copy(fontSize = 17.sp, color = EcranColors.TextPrimary),
                maxLines = 1,
            )
            val range = weather.daily?.let { "${FrenchFormat.degrees(it.min)} / ${FrenchFormat.degrees(it.max)}" }
            val details = listOfNotNull(range, weather.placeName)
            if (details.isNotEmpty()) {
                Text(
                    details.joinToString(" · "),
                    style = BaseText.copy(fontSize = 14.sp, color = EcranColors.TextSecondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Sea, post-it, verse

@Composable
fun SeaTemperatureLine(celsius: Double, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(LineIcons.Wave, null, tint = EcranColors.TextSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text("Mer : ", style = BaseText.copy(fontSize = 17.sp, color = EcranColors.TextSecondary))
        Text(
            FrenchFormat.temperature(celsius),
            style = TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = EcranColors.TextPrimary,
            ),
        )
    }
}

@Composable
fun PostItNote(message: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomEnd = 14.dp, bottomStart = 2.dp)
    Box(
        modifier = modifier
            .rotate(-2.5f)
            .shadow(6.dp, shape)
            .background(EcranColors.PostItPaper, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = message,
            style = BaseText.copy(
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Medium,
                color = EcranColors.PostItInk,
            ),
            maxLines = 6,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VerseLine(text: String, reference: String, modifier: Modifier = Modifier) {
    // Most verses fit on one line; the longest ones (up to 160 characters) use two smaller lines.
    val long = text.length > LONG_VERSE
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            text = "« $text »",
            modifier = Modifier.weight(1f, fill = false),
            style = BaseText.copy(
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Light,
                color = EcranColors.TextSecondary,
                lineHeight = 1.25.em,
            ),
            maxLines = if (long) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = if (long) {
                TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 15.sp, stepSize = 0.5.sp)
            } else {
                TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 17.sp, stepSize = 0.5.sp)
            },
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = reference,
            style = BaseText.copy(fontSize = 14.sp, color = EcranColors.TextMuted),
            maxLines = 1,
        )
    }
}

private const val LONG_VERSE = 115

@Composable
fun OfflineIndicator(modifier: Modifier = Modifier) {
    Row(modifier.alpha(0.8f), verticalAlignment = Alignment.CenterVertically) {
        Icon(LineIcons.CloudOff, null, tint = EcranColors.TextMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("hors ligne", style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted))
    }
}
