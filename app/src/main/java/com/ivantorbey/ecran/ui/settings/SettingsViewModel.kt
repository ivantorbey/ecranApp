package com.ivantorbey.ecran.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivantorbey.ecran.EcranApp
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.domain.resolveCalendars
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CalendarRole { Family, Birthdays }

data class SettingsUiState(
    val calendars: List<CalendarInfo> = emptyList(),
    val permissionMissing: Boolean = false,
    /** Checked calendar ids per role (the automatic choice is shown as checked too). */
    val familyIds: Set<Long> = emptySet(),
    val birthdayIds: Set<Long> = emptySet(),
    val familyIsAutomatic: Boolean = true,
    val birthdaysAreAutomatic: Boolean = true,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val calendarRepository: CalendarRepository,
) : ViewModel() {

    private val calendars = MutableStateFlow<List<CalendarInfo>>(emptyList())
    private val permissionMissing = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> =
        combine(calendars, permissionMissing, settingsRepository.settings) { list, missing, settings ->
            val resolved = resolveCalendars(list, settings.familyCalendars, settings.birthdayCalendars)
            SettingsUiState(
                calendars = list,
                permissionMissing = missing,
                familyIds = resolved.familyIds,
                birthdayIds = resolved.birthdayIds,
                familyIsAutomatic = settings.familyCalendars == null,
                birthdaysAreAutomatic = settings.birthdayCalendars == null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            permissionMissing.value = !calendarRepository.hasPermission()
            calendars.value = calendarRepository.calendars()
        }
    }

    /**
     * Checks or unchecks a calendar. The selection is stored by name; the first change turns
     * the automatic choice into an explicit one, starting from what was shown as checked.
     */
    fun toggle(role: CalendarRole, calendar: CalendarInfo, checked: Boolean) {
        viewModelScope.launch {
            val state = uiState.value
            val list = calendars.value
            val currentIds = if (role == CalendarRole.Family) state.familyIds else state.birthdayIds
            val currentNames = list.filter { it.id in currentIds }.map { it.name }.toSet()
            val names = if (checked) currentNames + calendar.name else currentNames - calendar.name
            when (role) {
                CalendarRole.Family -> settingsRepository.setFamilyCalendars(names)
                CalendarRole.Birthdays -> settingsRepository.setBirthdayCalendars(names)
            }
            calendarRepository.refresh()
        }
    }

    /** Back to the automatic choice for both roles. */
    fun resetCalendars() {
        viewModelScope.launch {
            settingsRepository.clearCalendarSelection()
            calendarRepository.refresh()
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcranApp
                SettingsViewModel(app.container.settingsRepository, app.container.calendarRepository)
            }
        }
    }
}
