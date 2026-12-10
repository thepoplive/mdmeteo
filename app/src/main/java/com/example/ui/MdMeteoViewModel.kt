package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.WeatherCloudRepository
import com.example.data.local.FallbackLocation
import com.example.data.local.LocalCityEntity
import com.example.data.local.LocalPreferencesStore
import com.example.data.local.LocalSettingsEntity
import com.example.data.local.WeatherLocalDao
import com.example.data.remote.LocationTracker
import com.example.data.repository.WeatherRepository
import com.example.model.AccentColorOption
import com.example.model.AppLanguage
import com.example.model.CitySearchResult
import com.example.model.PressureUnit
import com.example.model.SavedCity
import com.example.model.TempUnit
import com.example.model.ThemeMode
import com.example.model.UserSettings
import com.example.model.WeatherData
import com.example.model.WindUnit
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrimaryWeatherUiState(
    val weather: WeatherData? = null,
    val isLoading: Boolean = true,
    val isUsingFallback: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val errorMessage: String? = null,
)

data class CityCardWeatherState(
    val city: SavedCity,
    val weather: WeatherData? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
)

data class CityDetailTarget(
    val name: String,
    val regionLabel: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = "",
    val admin1: String = "",
    val isPrimaryLocation: Boolean = false,
)

data class CityDetailUiState(
    val target: CityDetailTarget? = null,
    val weather: WeatherData? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

class MdMeteoViewModel(
    private val currentUserId: String?,
    private val localDao: WeatherLocalDao,
    private val localPrefs: LocalPreferencesStore,
    private val cloudRepo: WeatherCloudRepository,
    private val weatherRepo: WeatherRepository,
    private val locationTracker: LocationTracker,
) : ViewModel() {

    private val isCloudMode: Boolean = !currentUserId.isNullOrBlank()

    private val _statusBannerError = MutableStateFlow<String?>(null)
    val statusBannerError: StateFlow<String?> = _statusBannerError.asStateFlow()

    val settings: StateFlow<UserSettings> = if (isCloudMode) {
        cloudRepo.observeSettings(currentUserId!!)
            .map { it ?: UserSettings() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Cloud settings stream error", root)
                _statusBannerError.value = root.localizedMessage
                emit(UserSettings())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())
    } else {
        localDao.observeSettings()
            .map { it?.toDomain() ?: UserSettings() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserSettings())
    }

    val savedCities: StateFlow<List<SavedCity>> = if (isCloudMode) {
        cloudRepo.observeCities(currentUserId!!)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Cloud cities stream error", root)
                _statusBannerError.value = root.localizedMessage
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        localDao.observeCities()
            .map { list -> list.map { it.toDomain() } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    private val _primaryState = MutableStateFlow(
        PrimaryWeatherUiState(hasLocationPermission = locationTracker.hasLocationPermission())
    )
    val primaryState: StateFlow<PrimaryWeatherUiState> = _primaryState.asStateFlow()

    private val _cityWeatherCards = MutableStateFlow<Map<String, CityCardWeatherState>>(emptyMap())
    val cityWeatherCards: StateFlow<Map<String, CityCardWeatherState>> = _cityWeatherCards.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val searchResults: StateFlow<List<CitySearchResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private val _detailState = MutableStateFlow(CityDetailUiState())
    val detailState: StateFlow<CityDetailUiState> = _detailState.asStateFlow()

    private var searchJob: Job? = null

    init {
        if (isCloudMode) {
            migrateLocalCitiesToCloudIfNeeded()
        }
        refreshPrimaryWeather(forceRefresh = false)
        viewModelScope.launch {
            savedCities.collect { cities ->
                syncSavedCityWeatherCards(cities, forceRefresh = false)
            }
        }
    }

    private fun migrateLocalCitiesToCloudIfNeeded() {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            try {
                val localCities = localDao.getCitiesOnce()
                localCities.forEach { entity ->
                    cloudRepo.saveCity(uid, entity.toDomain())
                }
                val localSettings = localDao.getSettingsOnce()
                if (localSettings != null) {
                    val existingCloud = cloudRepo.observeSettings(uid).first()
                    if (existingCloud == null) {
                        cloudRepo.saveSettings(uid, localSettings.toDomain())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Local-to-cloud migration skipped", e)
            }
        }
    }

    fun onLocationPermissionResult() {
        val granted = locationTracker.hasLocationPermission()
        _primaryState.update { it.copy(hasLocationPermission = granted) }
        refreshPrimaryWeather(forceRefresh = true)
    }

    fun refreshAll() {
        refreshPrimaryWeather(forceRefresh = true)
        viewModelScope.launch {
            syncSavedCityWeatherCards(savedCities.value, forceRefresh = true)
        }
        _detailState.value.target?.let { loadDetail(it, forceRefresh = true) }
    }

    fun refreshPrimaryWeather(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            val hasPerm = locationTracker.hasLocationPermission()
            _primaryState.update { it.copy(isLoading = true, hasLocationPermission = hasPerm, errorMessage = null) }

            val lang = settings.value.language
            val deviceCoords = if (hasPerm) locationTracker.getCurrentLocation(lang) else null
            val fallback = localPrefs.fallbackLocation.first()

            val targetName: String
            val targetRegion: String
            val targetLat: Double
            val targetLon: Double
            val usingFallback: Boolean

            if (deviceCoords != null) {
                targetName = deviceCoords.cityName
                targetRegion = deviceCoords.regionLabel
                targetLat = deviceCoords.latitude
                targetLon = deviceCoords.longitude
                usingFallback = false
            } else {
                targetName = fallback.name
                targetRegion = fallback.region
                targetLat = fallback.latitude
                targetLon = fallback.longitude
                usingFallback = true
            }

            val result = weatherRepo.getWeather(
                cityName = targetName,
                regionLabel = targetRegion,
                latitude = targetLat,
                longitude = targetLon,
                forceRefresh = forceRefresh,
            )

            result.fold(
                onSuccess = { data ->
                    _primaryState.value = PrimaryWeatherUiState(
                        weather = data,
                        isLoading = false,
                        isUsingFallback = usingFallback,
                        hasLocationPermission = hasPerm,
                        errorMessage = null,
                    )
                },
                onFailure = { err ->
                    _primaryState.update {
                        it.copy(
                            isLoading = false,
                            isUsingFallback = usingFallback,
                            hasLocationPermission = hasPerm,
                            errorMessage = err.localizedMessage ?: "Network error",
                        )
                    }
                },
            )
        }
    }

    private fun syncSavedCityWeatherCards(cities: List<SavedCity>, forceRefresh: Boolean) {
        // Drop removed cities from map
        val validIds = cities.map { it.id }.toSet()
        _cityWeatherCards.update { map -> map.filterKeys { it in validIds } }

        cities.forEach { city ->
            val existing = _cityWeatherCards.value[city.id]
            if (!forceRefresh && existing?.weather != null) return@forEach

            _cityWeatherCards.update { map ->
                map + (city.id to (existing?.copy(city = city, isLoading = true, error = null)
                    ?: CityCardWeatherState(city = city, isLoading = true)))
            }

            viewModelScope.launch {
                val region = listOf(city.admin1, city.country).filter { it.isNotBlank() }.distinct().joinToString(", ")
                val res = weatherRepo.getWeather(
                    cityName = city.name,
                    regionLabel = region,
                    latitude = city.latitude,
                    longitude = city.longitude,
                    forceRefresh = forceRefresh,
                )
                res.fold(
                    onSuccess = { data ->
                        _cityWeatherCards.update { map ->
                            map + (city.id to CityCardWeatherState(city = city, weather = data, isLoading = false))
                        }
                    },
                    onFailure = { err ->
                        _cityWeatherCards.update { map ->
                            map + (city.id to CityCardWeatherState(
                                city = city,
                                weather = map[city.id]?.weather,
                                isLoading = false,
                                error = err.localizedMessage,
                            ))
                        }
                    },
                )
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            _searchError.value = null
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L)
            _isSearching.value = true
            _searchError.value = null
            val res = weatherRepo.searchCities(query, settings.value.language)
            res.fold(
                onSuccess = { items ->
                    _searchResults.value = items
                    _isSearching.value = false
                },
                onFailure = { err ->
                    _searchError.value = err.localizedMessage ?: "Search error"
                    _isSearching.value = false
                },
            )
        }
    }

    fun toggleSaveCity(result: CitySearchResult) {
        val cityId = result.stableCityId()
        val alreadySaved = savedCities.value.any { it.id == cityId }
        if (alreadySaved) {
            removeSavedCity(cityId)
        } else {
            val nextOrder = (savedCities.value.maxOfOrNull { it.sortOrder } ?: -1) + 1
            val city = SavedCity(
                id = cityId,
                name = result.name,
                country = result.country,
                admin1 = result.admin1,
                latitude = result.latitude,
                longitude = result.longitude,
                sortOrder = nextOrder,
            )
            saveCity(city)
        }
    }

    fun saveCity(city: SavedCity) {
        viewModelScope.launch {
            if (isCloudMode) {
                val res = cloudRepo.saveCity(currentUserId!!, city)
                res.onFailure { _statusBannerError.value = it.localizedMessage }
            } else {
                localDao.upsertCity(LocalCityEntity.fromDomain(city))
            }
        }
    }

    fun removeSavedCity(cityId: String) {
        viewModelScope.launch {
            if (isCloudMode) {
                val res = cloudRepo.deleteCity(currentUserId!!, cityId)
                res.onFailure { _statusBannerError.value = it.localizedMessage }
            } else {
                localDao.deleteCityById(cityId)
            }
        }
    }

    fun setFallbackCity(name: String, region: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            localPrefs.setFallbackLocation(
                FallbackLocation(
                    name = name,
                    region = region,
                    latitude = latitude,
                    longitude = longitude,
                )
            )
            refreshPrimaryWeather(forceRefresh = true)
        }
    }

    fun loadDetail(target: CityDetailTarget, forceRefresh: Boolean = false) {
        _detailState.value = CityDetailUiState(target = target, isLoading = true)
        viewModelScope.launch {
            val res = weatherRepo.getWeather(
                cityName = target.name,
                regionLabel = target.regionLabel,
                latitude = target.latitude,
                longitude = target.longitude,
                forceRefresh = forceRefresh,
            )
            res.fold(
                onSuccess = { data ->
                    _detailState.value = CityDetailUiState(target = target, weather = data, isLoading = false)
                },
                onFailure = { err ->
                    _detailState.value = CityDetailUiState(
                        target = target,
                        weather = null,
                        isLoading = false,
                        errorMessage = err.localizedMessage,
                    )
                },
            )
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        val updated = transform(settings.value)
        viewModelScope.launch {
            if (isCloudMode) {
                val res = cloudRepo.saveSettings(currentUserId!!, updated)
                res.onFailure { _statusBannerError.value = it.localizedMessage }
            } else {
                localDao.upsertSettings(LocalSettingsEntity.fromDomain(updated))
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setAccentColor(accent: AccentColorOption) = updateSettings { it.copy(accentColor = accent) }
    fun setTempUnit(unit: TempUnit) = updateSettings { it.copy(tempUnit = unit) }
    fun setWindUnit(unit: WindUnit) = updateSettings { it.copy(windUnit = unit) }
    fun setPressureUnit(unit: PressureUnit) = updateSettings { it.copy(pressureUnit = unit) }
    fun setAnimationsEnabled(enabled: Boolean) = updateSettings { it.copy(animationsEnabled = enabled) }
    fun setLanguage(lang: AppLanguage) {
        updateSettings { it.copy(language = lang) }
        if (_searchQuery.value.trim().length >= 2) {
            onSearchQueryChanged(_searchQuery.value)
        }
    }

    fun dismissBannerError() {
        _statusBannerError.value = null
    }

    private companion object {
        const val TAG = "MdMeteoVM"
    }
}
