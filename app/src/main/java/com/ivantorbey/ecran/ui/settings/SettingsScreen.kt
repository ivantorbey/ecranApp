package com.ivantorbey.ecran.ui.settings

import androidx.activity.compose.BackHandler
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ivantorbey.ecran.BuildConfig
import com.ivantorbey.ecran.data.ACCENT_CHOICES
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.domain.Place
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.PostItRules
import com.ivantorbey.ecran.ui.icons.LineIcons
import com.ivantorbey.ecran.ui.theme.BaseText
import com.ivantorbey.ecran.ui.theme.EcranColors
import com.ivantorbey.ecran.ui.theme.EcranTheme
import com.ivantorbey.ecran.ui.theme.LocalAccent
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsRoute(
    onClose: () -> Unit,
    onOpened: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showHelp by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { onOpened() }
    BackHandler(onBack = onClose)
    if (showHelp) {
        HelpScreen(onClose = { showHelp = false })
        return
    }
    SettingsScreen(
        state = state,
        onClose = onClose,
        onOpenHelp = { showHelp = true },
        onToggle = viewModel::toggle,
        onReset = viewModel::resetCalendars,
        postItActions = PostItActions(
            publish = viewModel::publishPostIt,
            clear = viewModel::clearPostIt,
            publishTest = viewModel::publishTestPostIt,
            setLifetime = viewModel::setPostItLifetime,
        ),
        weatherActions = WeatherActions(
            search = viewModel::searchPlace,
            choose = viewModel::setWeatherPlace,
        ),
        screenActions = ScreenActions(
            setNightStart = { viewModel.setNightStart(it) },
            setNightEnd = { viewModel.setNightEnd(it) },
            setAccent = { viewModel.setAccentColor(it) },
            setShowVerse = { viewModel.setShowVerse(it) },
            setShowSea = { viewModel.setShowSea(it) },
            setShowPostIt = { viewModel.setShowPostIt(it) },
            testRain = viewModel::testRain,
            testBirthday = viewModel::testBirthday,
            stopTests = viewModel::stopTests,
        ),
    )
}

class ScreenActions(
    val setNightStart: (LocalTime) -> Unit = {},
    val setNightEnd: (LocalTime) -> Unit = {},
    val setAccent: (Int) -> Unit = {},
    val setShowVerse: (Boolean) -> Unit = {},
    val setShowSea: (Boolean) -> Unit = {},
    val setShowPostIt: (Boolean) -> Unit = {},
    val testRain: () -> Unit = {},
    val testBirthday: () -> Unit = {},
    val stopTests: () -> Unit = {},
)

class WeatherActions(
    val search: (String) -> Unit = {},
    val choose: (Place) -> Unit = {},
)

class PostItActions(
    val publish: (String) -> Unit = {},
    val clear: () -> Unit = {},
    val publishTest: () -> Unit = {},
    val setLifetime: (Duration) -> Unit = {},
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onClose: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onToggle: (CalendarRole, CalendarInfo, Boolean) -> Unit,
    onReset: () -> Unit,
    postItActions: PostItActions = PostItActions(),
    screenActions: ScreenActions = ScreenActions(),
    weatherActions: WeatherActions = WeatherActions(),
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(EcranColors.Background)
            .windowInsetsPadding(WindowInsets.displayCutout)
            .windowInsetsPadding(WindowInsets.ime)
            .padding(horizontal = 28.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Réglages",
                style = BaseText.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            Text(
                "Version ${BuildConfig.VERSION_NAME}",
                style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted),
            )
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = onOpenHelp) {
                Text("Guide", style = BaseText.copy(fontSize = 16.sp, color = LocalAccent.current))
            }
            IconButton(onClick = onClose) {
                Icon(LineIcons.Close, contentDescription = "Fermer", tint = EcranColors.TextPrimary)
            }
        }
        Spacer(Modifier.height(8.dp))

        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            PostItSection(state, postItActions)
            WeatherSection(state, weatherActions)
            ScreenSection(state, screenActions)
            CalendarsSection(state, onToggle, onReset)
            TestsSection(state, screenActions)
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column {
        Text(title, style = BaseText.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold))
        if (subtitle != null) {
            Text(subtitle, style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted))
        }
    }
}

// ---------------------------------------------------------------- Post-it

private val expiryFormatter = DateTimeFormatter.ofPattern("EEEE HH:mm", Locale.FRENCH)

private fun lifetimeLabel(lifetime: Duration): String =
    if (lifetime.toHours() % 24 == 0L && lifetime.toHours() >= 72) "${lifetime.toDays()} j" else "${lifetime.toHours()} h"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostItSection(state: SettingsUiState, actions: PostItActions) {
    val accent = LocalAccent.current
    // The field edits the local message; a calendar post-it is shown but not edited here.
    val current = state.postIt?.takeUnless { state.postItFromCalendar }?.message.orEmpty()
    var draft by rememberSaveable(current) { mutableStateOf(current) }
    val keyboard = LocalSoftwareKeyboardController.current

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(
            "Post-it familial",
            when {
                state.postIt == null -> "Aucun message affiché · on peut aussi créer un événement dans l'agenda « Post-it »"
                state.postItFromCalendar ->
                    "« ${state.postIt.message} » vient de l'agenda « Post-it », jusqu'à ${state.postItExpiresAt?.format(expiryFormatter)} · supprimer l'événement pour l'effacer"
                else -> "Affiché jusqu'à ${state.postItExpiresAt?.format(expiryFormatter)}"
            },
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.replace("\n", " ").take(PostItRules.MAX_LENGTH) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ex. : Penser à sortir les poubelles ce soir") },
                supportingText = { Text("${draft.length} / ${PostItRules.MAX_LENGTH}") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = {
                    actions.publish(draft)
                    keyboard?.hide()
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    cursorColor = accent,
                    focusedTextColor = EcranColors.TextPrimary,
                    unfocusedTextColor = EcranColors.TextPrimary,
                ),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(
                    onClick = {
                        actions.publish(draft)
                        keyboard?.hide()
                    },
                    enabled = draft.isNotBlank() && draft.trim() != current,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = EcranColors.Background),
                ) { Text("Afficher") }
                OutlinedButton(
                    onClick = {
                        draft = ""
                        actions.clear()
                    },
                    enabled = state.postIt != null && !state.postItFromCalendar,
                ) { Text("Effacer", color = EcranColors.TextSecondary) }
            }
        }
        Spacer(Modifier.height(4.dp))
        FlowRow(
            verticalArrangement = Arrangement.Center,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                "Disparaît après",
                style = BaseText.copy(fontSize = 14.sp, color = EcranColors.TextSecondary),
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            PostItRules.LIFETIME_CHOICES.forEach { lifetime ->
                FilterChip(
                    selected = lifetime == state.postItLifetime,
                    onClick = { actions.setLifetime(lifetime) },
                    label = { Text(lifetimeLabel(lifetime)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.2f),
                        selectedLabelColor = accent,
                        labelColor = EcranColors.TextSecondary,
                    ),
                )
            }
            Spacer(Modifier.width(12.dp))
            TextButton(onClick = actions.publishTest) {
                Text("Message de test", color = EcranColors.TextSecondary)
            }
        }
    }
}

// ---------------------------------------------------------------- Weather

@Composable
private fun WeatherSection(state: SettingsUiState, actions: WeatherActions) {
    val accent = LocalAccent.current
    val place = state.settings.weatherPlace
    var query by rememberSaveable { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    fun choose(chosen: Place) {
        actions.choose(chosen)
        query = ""
        keyboard?.hide()
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(
            "Météo",
            listOf(place.name, place.details).filter { it.isNotBlank() }.joinToString(", ") +
                " · température, ciel et pluie (la mer et les trains restent à Golfe-Juan)",
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it.replace("\n", " ")
                    actions.search(query)
                },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Chercher une autre ville") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Search,
                ),
                // Already searched while typing; hiding the keyboard makes room for the results.
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    cursorColor = accent,
                    focusedTextColor = EcranColors.TextPrimary,
                    unfocusedTextColor = EcranColors.TextPrimary,
                ),
            )
            if (place != Place.GolfeJuan) {
                Spacer(Modifier.width(12.dp))
                OutlinedButton(onClick = { choose(Place.GolfeJuan) }) {
                    Text("Revenir à Golfe-Juan", color = EcranColors.TextSecondary)
                }
            }
        }
        Column(Modifier.fillMaxWidth()) {
            when (val search = state.placeSearch) {
                PlaceSearch.Idle -> Unit
                PlaceSearch.Loading -> SearchMessage("Recherche…")
                PlaceSearch.Failed -> SearchMessage("Recherche impossible : vérifier la connexion internet")
                is PlaceSearch.Found -> {
                    if (search.places.isEmpty()) SearchMessage("Aucune ville trouvée")
                    search.places.forEach { found -> PlaceRow(found, onClick = { choose(found) }) }
                }
            }
        }
    }
}

@Composable
private fun SearchMessage(text: String) {
    Text(
        text,
        style = BaseText.copy(fontSize = 15.sp, color = EcranColors.TextSecondary),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
    )
}

@Composable
private fun PlaceRow(place: Place, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(place.name, style = BaseText.copy(fontSize = 16.sp), maxLines = 1)
        Spacer(Modifier.width(10.dp))
        Text(
            place.details,
            style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// ---------------------------------------------------------------- Screen & night mode

private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun ScreenSection(state: SettingsUiState, actions: ScreenActions) {
    val settings = state.settings
    val context = LocalContext.current
    fun pickTime(initial: LocalTime, onPicked: (LocalTime) -> Unit) {
        TimePickerDialog(
            context,
            android.R.style.Theme_DeviceDefault_Dialog_Alert,
            { _, h, m -> onPicked(LocalTime.of(h, m)) },
            initial.hour,
            initial.minute,
            true,
        ).show()
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Écran")
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingLabel("Mode nuit", Modifier.width(170.dp))
            Text("de", style = BaseText.copy(fontSize = 15.sp, color = EcranColors.TextSecondary))
            TextButton(onClick = { pickTime(settings.nightSchedule.start, actions.setNightStart) }) {
                Text(settings.nightSchedule.start.format(hourFormatter), style = BaseText.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            }
            Text("à", style = BaseText.copy(fontSize = 15.sp, color = EcranColors.TextSecondary))
            TextButton(onClick = { pickTime(settings.nightSchedule.end, actions.setNightEnd) }) {
                Text(settings.nightSchedule.end.format(hourFormatter), style = BaseText.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            }
            Text(
                "heure seule, luminosité minimale",
                style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingLabel("Couleur d'accent", Modifier.width(170.dp))
            ACCENT_CHOICES.forEach { argb ->
                val selected = argb == settings.accentColor
                Box(
                    Modifier
                        .padding(end = 12.dp)
                        .size(34.dp)
                        .border(2.dp, if (selected) EcranColors.TextPrimary else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(Color(argb), CircleShape)
                        .clickable { actions.setAccent(argb) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            LabeledSwitch("Verset du jour", settings.showVerse, actions.setShowVerse)
            LabeledSwitch("Température de la mer", settings.showSeaTemperature, actions.setShowSea)
            LabeledSwitch("Post-it", settings.showPostIt, actions.setShowPostIt)
        }
    }
}

@Composable
private fun SettingLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = BaseText.copy(fontSize = 16.sp))
}

@Composable
private fun LabeledSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val accent = LocalAccent.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = accent,
                checkedThumbColor = EcranColors.Background,
                uncheckedTrackColor = EcranColors.Surface,
            ),
        )
        Spacer(Modifier.width(10.dp))
        SettingLabel(label)
    }
}

// ---------------------------------------------------------------- Tests

@Composable
private fun TestsSection(state: SettingsUiState, actions: ScreenActions) {
    val now = Instant.now()
    Column(Modifier.fillMaxWidth()) {
        SectionTitle("Tests", "Affiche des données fictives pendant 5 minutes, pour vérifier l'écran")
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = actions.testRain) {
                Text(if (state.demo.rainActive(now)) "Pluie affichée (5 min)" else "Tester la pluie", color = EcranColors.TextPrimary)
            }
            OutlinedButton(onClick = actions.testBirthday) {
                Text(if (state.demo.birthdayActive(now)) "Anniversaire affiché (5 min)" else "Tester un anniversaire", color = EcranColors.TextPrimary)
            }
            if (state.demo.rainActive(now) || state.demo.birthdayActive(now)) {
                TextButton(onClick = actions.stopTests) { Text("Arrêter", color = EcranColors.TextSecondary) }
            }
        }
    }
}

// ---------------------------------------------------------------- Calendars

@Composable
private fun CalendarsSection(
    state: SettingsUiState,
    onToggle: (CalendarRole, CalendarInfo, Boolean) -> Unit,
    onReset: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        SectionTitle("Agendas")
        Spacer(Modifier.height(10.dp))
        if (state.permissionMissing) {
            Text(
                "L'accès à l'agenda n'est pas autorisé : Paramètres › Applications › Écran familial › Autorisations.",
                style = BaseText.copy(fontSize = 16.sp, color = EcranColors.TextSecondary),
            )
            return@Column
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CalendarColumn(
                title = "Agendas famille",
                subtitle = if (state.familyIsAutomatic) "Automatique : tous sauf anniversaires" else "Événements du jour",
                calendars = state.calendars,
                checkedIds = state.familyIds,
                onToggle = { calendar, checked -> onToggle(CalendarRole.Family, calendar, checked) },
                modifier = Modifier.weight(1f),
            )
            CalendarColumn(
                title = "Agendas anniversaires",
                subtitle = if (state.birthdaysAreAutomatic) "Automatique : nom contenant « anniversaire »" else "Événements « toute la journée »",
                calendars = state.calendars,
                checkedIds = state.birthdayIds,
                onToggle = { calendar, checked -> onToggle(CalendarRole.Birthdays, calendar, checked) },
                modifier = Modifier.weight(1f),
            )
            CalendarColumn(
                title = "Agenda post-it",
                subtitle = if (state.postItCalendarsAreAutomatic) "Automatique : nom contenant « post-it »" else "Titre de l'événement = message",
                calendars = state.calendars,
                checkedIds = state.postItCalendarIds,
                onToggle = { calendar, checked -> onToggle(CalendarRole.PostIt, calendar, checked) },
                modifier = Modifier.weight(1f),
            )
        }
        if (!state.familyIsAutomatic || !state.birthdaysAreAutomatic || !state.postItCalendarsAreAutomatic) {
            TextButton(onClick = onReset) {
                Text("Revenir au choix automatique", color = EcranColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun CalendarColumn(
    title: String,
    subtitle: String,
    calendars: List<CalendarInfo>,
    checkedIds: Set<Long>,
    onToggle: (CalendarInfo, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .background(EcranColors.Surface, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp),
    ) {
        Text(
            title,
            style = BaseText.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            subtitle,
            style = BaseText.copy(fontSize = 13.sp, color = EcranColors.TextMuted),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(4.dp))
        if (calendars.isEmpty()) {
            Text(
                "Aucun agenda sur ce téléphone",
                style = BaseText.copy(fontSize = 15.sp, color = EcranColors.TextSecondary),
                modifier = Modifier.padding(16.dp),
            )
        }
        calendars.forEach { calendar ->
            val checked = calendar.id in checkedIds
            CalendarRow(calendar, checked, onCheckedChange = { onToggle(calendar, it) })
        }
    }
}

@Composable
private fun CalendarRow(calendar: CalendarInfo, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val accent = LocalAccent.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(10.dp)
                .background(Color(calendar.color).copy(alpha = 1f), CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                calendar.name,
                style = BaseText.copy(fontSize = 16.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                calendar.accountName,
                style = BaseText.copy(fontSize = 12.sp, color = EcranColors.TextMuted),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = accent,
                checkmarkColor = EcranColors.Background,
                uncheckedColor = EcranColors.TextMuted,
            ),
        )
    }
}

@Preview(widthDp = 915, heightDp = 412)
@Composable
private fun SettingsPreview() {
    val calendars = listOf(
        CalendarInfo(1, "Famille", "nous@gmail.com", true, 0xFF4285F4.toInt()),
        CalendarInfo(2, "Anniversaires", "nous@gmail.com", true, 0xFFF4B400.toInt()),
        CalendarInfo(3, "Travail", "moi@entreprise.fr", true, 0xFF0F9D58.toInt()),
        CalendarInfo(4, "Jours fériés en France", "nous@gmail.com", true, 0xFFDB4437.toInt()),
    )
    EcranTheme {
        SettingsScreen(
            state = SettingsUiState(
                calendars,
                familyIds = setOf(1, 4),
                birthdayIds = setOf(2),
                familyIsAutomatic = false,
                postIt = PostIt("Penser à sortir les poubelles ce soir", Instant.now()),
                postItExpiresAt = java.time.LocalDateTime.now().plusHours(24),
            ),
            onClose = {},
            onToggle = { _, _, _ -> },
            onReset = {},
        )
    }
}
