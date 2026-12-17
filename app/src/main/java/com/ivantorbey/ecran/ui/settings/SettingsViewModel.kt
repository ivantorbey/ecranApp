package com.ivantorbey.ecran.ui.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.ivantorbey.ecran.EcranApp
import com.ivantorbey.ecran.data.AppSettings
import com.ivantorbey.ecran.data.DemoRepository
import com.ivantorbey.ecran.data.DemoState
import com.ivantorbey.ecran.data.SettingsRepository
import com.ivantorbey.ecran.data.calendar.CalendarRepository
import com.ivantorbey.ecran.data.postit.PostItRepository
import com.ivantorbey.ecran.data.weather.GeocodingApi
import com.ivantorbey.ecran.domain.CalendarInfo
import com.ivantorbey.ecran.domain.Place
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.PostItRules
import com.ivantorbey.ecran.domain.resolveCalendars
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class CalendarRole { Family, Birthdays, PostIt }

/** Town search of the weather section. */
sealed interface PlaceSearch {
    data object Idle : PlaceSearch
    data object Loading : PlaceSearch
    data object Failed : PlaceSearch
    /** Empty when no town matches. */
    data class Found(val places: List<Place>) : PlaceSearch
}

data class SettingsUiState(
    val calendars: List<CalendarInfo> = emptyList(),
    val permissionMissing: Boolean = false,
    /** Checked calendar ids per role (the automatic choice is shown as checked too). */
    val familyIds: Set<Long> = emptySet(),
    val birthdayIds: Set<Long> = emptySet(),
    val postItCalendarIds: Set<Long> = emptySet(),
    val familyIsAutomatic: Boolean = true,
    val birthdaysAreAutomatic: Boolean = true,
    val postItCalendarsAreAutomatic: Boolean = true,
    /** Current post-it, null when none or expired. */
    val postIt: PostIt? = null,
    val postItExpiresAt: LocalDateTime? = null,
    /** The shown post-it comes from the post-it calendar (delete the event to remove it). */
    val postItFromCalendar: Boolean = false,
    val postItLifetime: Duration = PostItRules.DEFAULT_LIFETIME,
    val settings: AppSettings = AppSettings(),
    val demo: DemoState = DemoState(),
    val placeSearch: PlaceSearch = PlaceSearch.Idle,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val calendarRepository: CalendarRepository,
    private val postItRepository: PostItRepository,
    private val demoRepository: DemoRepository,
    private val geocodingApi: GeocodingApi,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ViewModel() {

    private val calendars = MutableStateFlow<List<CalendarInfo>>(emptyList())
    private val permissionMissing = MutableStateFlow(false)
    private val placeSearch = MutableStateFlow<PlaceSearch>(PlaceSearch.Idle)
    private var searchJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val calendarPostIts: Flow<List<PostIt>> = settingsRepository.settings
        .map { it.calendarSelection }
        .distinctUntilChanged()
        .flatMapLatest { calendarRepository.observe(LocalDate.now(clock), it) }
        .map { it.postIts }

    private val calendarState = combine(calendars, permissionMissing, ::Pair)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            calendarState,
            settingsRepository.settings,
            postItRepository.postIt,
            calendarPostIts,
            combine(demoRepository.demo, placeSearch, ::Pair),
        ) { (list, missing), settings, stored, fromCalendar, (demo, search) ->
            val resolved = resolveCalendars(list, settings.calendarSelection)
            val postIt = PostItRules.current(stored, fromCalendar, settings.postItLifetime, clock.instant())
            SettingsUiState(
                calendars = list,
                permissionMissing = missing,
                familyIds = resolved.familyIds,
                birthdayIds = resolved.birthdayIds,
                postItCalendarIds = resolved.postItIds,
                familyIsAutomatic = settings.familyCalendars == null,
                birthdaysAreAutomatic = settings.birthdayCalendars == null,
                postItCalendarsAreAutomatic = settings.postItCalendars == null,
                postIt = postIt,
                postItExpiresAt = postIt?.let {
                    LocalDateTime.ofInstant(PostItRules.expiresAt(it, settings.postItLifetime), clock.zone)
                },
                postItLifetime = settings.postItLifetime,
                postItFromCalendar = postIt != null && postIt != stored,
                settings = settings,
                demo = demo,
                placeSearch = search,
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
            val currentIds = when (role) {
                CalendarRole.Family -> state.familyIds
                CalendarRole.Birthdays -> state.birthdayIds
                CalendarRole.PostIt -> state.postItCalendarIds
            }
            val currentNames = list.filter { it.id in currentIds }.map { it.name }.toSet()
            val names = if (checked) currentNames + calendar.name else currentNames - calendar.name
            when (role) {
                CalendarRole.Family -> settingsRepository.setFamilyCalendars(names)
                CalendarRole.Birthdays -> settingsRepository.setBirthdayCalendars(names)
                CalendarRole.PostIt -> settingsRepository.setPostItCalendars(names)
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

    // ------------------------------------------------------------------ Weather

    /** Called at each keystroke: the search starts once typing pauses. */
    fun searchPlace(query: String) {
        searchJob?.cancel()
        val name = query.trim()
        if (name.length < MIN_SEARCH_LENGTH) {
            placeSearch.value = PlaceSearch.Idle
            return
        }
        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MS)
            placeSearch.value = PlaceSearch.Loading
            placeSearch.value = try {
                PlaceSearch.Found(geocodingApi.search(name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SettingsViewModel", "Town search failed", e)
                PlaceSearch.Failed
            }
        }
    }

    fun setWeatherPlace(place: Place) {
        searchJob?.cancel()
        placeSearch.value = PlaceSearch.Idle
        viewModelScope.launch { settingsRepository.setWeatherPlace(place) }
    }

    // ------------------------------------------------------------------ Screen & night

    fun setNightStart(time: LocalTime) = viewModelScope.launch {
        val current = uiState.value.settings.nightSchedule
        settingsRepository.setNightSchedule(current.copy(start = time))
    }

    fun setNightEnd(time: LocalTime) = viewModelScope.launch {
        val current = uiState.value.settings.nightSchedule
        settingsRepository.setNightSchedule(current.copy(end = time))
    }

    fun setAccentColor(argb: Int) = viewModelScope.launch { settingsRepository.setAccentColor(argb) }
    fun setShowVerse(show: Boolean) = viewModelScope.launch { settingsRepository.setShowVerse(show) }
    fun setShowSea(show: Boolean) = viewModelScope.launch { settingsRepository.setShowSeaTemperature(show) }
    fun setShowPostIt(show: Boolean) = viewModelScope.launch { settingsRepository.setShowPostIt(show) }

    // ------------------------------------------------------------------ Tests

    fun testRain() = demoRepository.showRain()
    fun testBirthday() = demoRepository.showBirthday()
    fun stopTests() = demoRepository.stop()

    /** Back to the automatic choice for all roles. */
    fun resetCalendars() {
        viewModelScope.launch {
            settingsRepository.clearCalendarSelection()
            calendarRepository.refresh()
        }
    }

    companion object {
        private const val MIN_SEARCH_LENGTH = 2
        private const val SEARCH_DELAY_MS = 400L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as EcranApp
                SettingsViewModel(
                    app.container.settingsRepository,
                    app.container.calendarRepository,
                    app.container.postItRepository,
                    app.container.demoRepository,
                    app.container.geocodingApi,
                )
            }
        }
    }
}
