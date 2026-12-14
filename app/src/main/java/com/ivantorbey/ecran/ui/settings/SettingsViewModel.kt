package com.ivantorbey.ecran.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivantorbey.ecran.EcranApp
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.postit.PostItRepository
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.PostItRules
import com.ivantorbey.ecran.domain.resolveCalendars
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime

enum class CalendarRole { Family, Birthdays }

data class SettingsUiState(
    val calendars: List<CalendarInfo> = emptyList(),
    val permissionMissing: Boolean = false,
    /** Checked calendar ids per role (the automatic choice is shown as checked too). */
    val familyIds: Set<Long> = emptySet(),
    val birthdayIds: Set<Long> = emptySet(),
    val familyIsAutomatic: Boolean = true,
    val birthdaysAreAutomatic: Boolean = true,
    /** Current post-it, null when none or expired. */
    val postIt: PostIt? = null,
    val postItExpiresAt: LocalDateTime? = null,
    val postItLifetime: Duration = PostItRules.DEFAULT_LIFETIME,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val calendarRepository: CalendarRepository,
    private val postItRepository: PostItRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val calendars = MutableStateFlow<List<CalendarInfo>>(emptyList())
    private val permissionMissing = MutableStateFlow(false)

    val uiState: StateFlow<SettingsUiState> =
        combine(calendars, permissionMissing, settingsRepository.settings, postItRepository.postIt) { list, missing, settings, stored ->
            val resolved = resolveCalendars(list, settings.familyCalendars, settings.birthdayCalendars)
            val postIt = PostItRules.visible(stored, settings.postItLifetime, clock.instant())
            SettingsUiState(
                calendars = list,
                permissionMissing = missing,
                familyIds = resolved.familyIds,
                birthdayIds = resolved.birthdayIds,
                familyIsAutomatic = settings.familyCalendars == null,
                birthdaysAreAutomatic = settings.birthdayCalendars == null,
                postIt = postIt,
                postItExpiresAt = postIt?.let {
                    LocalDateTime.ofInstant(PostItRules.expiresAt(it, settings.postItLifetime), clock.zone)
                },
                postItLifetime = settings.postItLifetime,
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

    // ------------------------------------------------------------------ Post-it

    fun publishPostIt(message: String) {
        viewModelScope.launch { postItRepository.publish(message) }
    }

    fun clearPostIt() {
        viewModelScope.launch { postItRepository.clear() }
    }

    fun publishTestPostIt() = publishPostIt("Message de test : le post-it fonctionne !")

    fun setPostItLifetime(lifetime: Duration) {
        viewModelScope.launch { settingsRepository.setPostItLifetime(lifetime) }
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
                SettingsViewModel(
                    app.container.settingsRepository,
                    app.container.calendarRepository,
                    app.container.postItRepository,
                )
            }
        }
    }
}
