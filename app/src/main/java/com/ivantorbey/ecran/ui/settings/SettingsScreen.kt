package com.ivantorbey.ecran.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.ui.icons.LineIcons
import com.ivantorbey.ecran.ui.theme.BaseText
import com.ivantorbey.ecran.ui.theme.EcranColors
import com.ivantorbey.ecran.ui.theme.EcranTheme
import com.ivantorbey.ecran.ui.theme.LocalAccent

@Composable
fun SettingsRoute(
    onClose: () -> Unit,
    onOpened: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { onOpened() }
    BackHandler(onBack = onClose)
    SettingsScreen(
        state = state,
        onClose = onClose,
        onToggle = viewModel::toggle,
        onReset = viewModel::resetCalendars,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onClose: () -> Unit,
    onToggle: (CalendarRole, CalendarInfo, Boolean) -> Unit,
    onReset: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(EcranColors.Background)
            .windowInsetsPadding(WindowInsets.displayCutout)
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
            IconButton(onClick = onClose) {
                Icon(LineIcons.Close, contentDescription = "Fermer", tint = EcranColors.TextPrimary)
            }
        }
        Spacer(Modifier.height(8.dp))

        if (state.permissionMissing) {
            Text(
                "L'accès à l'agenda n'est pas autorisé : Paramètres › Applications › Écran familial › Autorisations.",
                style = BaseText.copy(fontSize = 16.sp, color = EcranColors.TextSecondary),
            )
            return@Column
        }

        Row(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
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
                subtitle = if (state.birthdaysAreAutomatic) "Automatique : nom contenant « anniversaire »" else "Événements « toute la journée » = prénoms",
                calendars = state.calendars,
                checkedIds = state.birthdayIds,
                onToggle = { calendar, checked -> onToggle(CalendarRole.Birthdays, calendar, checked) },
                modifier = Modifier.weight(1f),
            )
        }
        if (!state.familyIsAutomatic || !state.birthdaysAreAutomatic) {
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
        LazyColumn {
            items(calendars, key = { it.id }) { calendar ->
                val checked = calendar.id in checkedIds
                CalendarRow(calendar, checked, onCheckedChange = { onToggle(calendar, it) })
            }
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
            state = SettingsUiState(calendars, familyIds = setOf(1, 4), birthdayIds = setOf(2), familyIsAutomatic = false),
            onClose = {},
            onToggle = { _, _, _ -> },
            onReset = {},
        )
    }
}
