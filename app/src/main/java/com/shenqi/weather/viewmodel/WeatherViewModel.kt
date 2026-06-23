package com.shenqi.weather.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.local.WeatherCacheStore
import com.shenqi.weather.data.model.CityResult
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.data.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(
        val weatherList: List<WeatherState>,
        val selectedIndex: Int,
        val isCacheStale: Boolean = false
    ) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

sealed interface SearchUiState {
    object Idle : SearchUiState
    object Searching : SearchUiState
    data class Results(val cities: List<CityResult>) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class WeatherViewModel(
    private val repository: WeatherRepository,
    private val settingsStore: SettingsStore,
    private val cacheStore: WeatherCacheStore
) : ViewModel() {

    private val _selectedIndex = MutableStateFlow(0)
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState: StateFlow<SearchUiState> = _searchUiState.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<CityResult>>(emptyList())
    val searchHistory: StateFlow<List<CityResult>> = _searchHistory.asStateFlow()

    private val _lastUpdated = MutableStateFlow(0L)
    val lastUpdated: StateFlow<Long> = _lastUpdated.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _refreshEvent = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    init {
        viewModelScope.launch {
            _selectedIndex.value = settingsStore.settings.first().selectedCityIndex
        }
        loadSearchHistory()
    }

    val weatherUiState: StateFlow<WeatherUiState> = combine(
        repository.savedCities.distinctUntilChanged { old, new ->
            old.map { it.id } == new.map { it.id }
        },
        _refreshEvent
    ) { cities, _ -> cities }
        .flatMapLatest { cities ->
            if (cities.isEmpty()) {
                flowOf<WeatherUiState>(WeatherUiState.Error("目前还没有收藏的城市"))
            } else {
                flow {
                    val cached = repository.loadCache()
                    val cityIds = cities.map { it.id }.toSet()
                    val cachedMatched = cached?.first
                        ?.filter { it.city.id in cityIds }
                        ?.sortedBy { cities.indexOfFirst { c -> c.id == it.city.id } }
                    val stale = cached?.second?.let { cacheStore.isStale(it) } ?: false

                    if (cachedMatched != null && cachedMatched.map { it.city.id } == cities.map { it.id }) {
                        _lastUpdated.value = cached.second
                        emit(
                            WeatherUiState.Success(
                                cachedMatched,
                                _selectedIndex.value.coerceIn(0, cities.size - 1),
                                isCacheStale = stale
                            )
                        )
                    } else {
                        emit(WeatherUiState.Loading)
                    }

                    try {
                        val weatherStates = fetchAllCities(cities)
                        val now = System.currentTimeMillis()
                        repository.saveCache(weatherStates, now)
                        _lastUpdated.value = now
                        emit(
                            WeatherUiState.Success(
                                weatherStates,
                                _selectedIndex.value.coerceIn(0, cities.size - 1),
                                isCacheStale = false
                            )
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                        if (cachedMatched == null) {
                            emit(WeatherUiState.Error("气象数据获取失败: ${e.localizedMessage ?: "网络异常"}"))
                        }
                    } finally {
                        _isRefreshing.value = false
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = WeatherUiState.Loading
        )

    fun selectCity(index: Int) {
        _selectedIndex.value = index
        viewModelScope.launch { settingsStore.setSelectedCityIndex(index) }
    }

    fun searchCities(query: String) {
        if (query.isBlank()) {
            _searchUiState.value = SearchUiState.Idle
            return
        }
        viewModelScope.launch {
            _searchUiState.value = SearchUiState.Searching
            try {
                val results = repository.searchCity(query)
                _searchUiState.value = SearchUiState.Results(results)
            } catch (e: Exception) {
                _searchUiState.value = SearchUiState.Error("搜索城市失败: ${e.localizedMessage}")
            }
        }
    }

    fun addCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            if (currentCities.none { it.id == city.id }) {
                val newList = currentCities + city
                repository.saveCities(newList)
                _selectedIndex.value = newList.size - 1
                settingsStore.setSelectedCityIndex(newList.size - 1)
            }
            repository.recordSearchCity(city)
            loadSearchHistory()
            _searchUiState.value = SearchUiState.Idle
        }
    }

    fun addOrUpdateLocatedCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            val without = currentCities.filterNot { it.id == city.id }
            val newList = listOf(city) + without
            repository.saveCities(newList)
            _selectedIndex.value = 0
            settingsStore.setSelectedCityIndex(0)
            repository.recordSearchCity(city)
            loadSearchHistory()
        }
    }

    fun deleteCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            val newList = currentCities.filterNot { it.id == city.id }
            repository.saveCities(newList)
            val oldIndex = _selectedIndex.value
            if (oldIndex >= newList.size) {
                val newIndex = (newList.size - 1).coerceAtLeast(0)
                _selectedIndex.value = newIndex
                settingsStore.setSelectedCityIndex(newIndex)
            }
        }
    }

    fun moveCityUp(city: CityResult) {
        reorderCity(city, -1)
    }

    fun moveCityDown(city: CityResult) {
        reorderCity(city, +1)
    }

    fun reorderCities(fromIndex: Int, toIndex: Int) {
        if (fromIndex == toIndex) return
        viewModelScope.launch {
            val list = repository.savedCities.first().toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@launch
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            repository.saveCities(list)
            val selectedCityId = when (val s = weatherUiState.value) {
                is WeatherUiState.Success -> s.weatherList.getOrNull(_selectedIndex.value)?.city?.id
                else -> null
            }
            selectedCityId?.let { id ->
                val newIdx = list.indexOfFirst { it.id == id }.coerceAtLeast(0)
                selectCity(newIdx)
            }
            refreshWeather()
        }
    }

    private fun reorderCity(city: CityResult, delta: Int) {
        viewModelScope.launch {
            val list = repository.savedCities.first().toMutableList()
            val index = list.indexOfFirst { it.id == city.id }
            if (index < 0) return@launch
            val target = index + delta
            if (target !in list.indices) return@launch
            val item = list.removeAt(index)
            list.add(target, item)
            repository.saveCities(list)
            when (val state = weatherUiState.value) {
                is WeatherUiState.Success -> {
                    val selectedId = state.weatherList.getOrNull(_selectedIndex.value)?.city?.id
                    val newIndex = list.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
                    selectCity(newIndex)
                }
                else -> Unit
            }
            refreshWeather()
        }
    }

    fun retryCity(city: CityResult) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val fresh = repository.getWeatherState(city)
                val current = when (val s = weatherUiState.value) {
                    is WeatherUiState.Success -> s.weatherList.toMutableList()
                    else -> return@launch
                }
                val idx = current.indexOfFirst { it.city.id == city.id }
                if (idx >= 0) {
                    current[idx] = fresh
                    val now = System.currentTimeMillis()
                    repository.saveCache(current, now)
                    _lastUpdated.value = now
                    _refreshEvent.emit(Unit)
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun refreshWeather() {
        _isRefreshing.value = true
        _refreshEvent.tryEmit(Unit)
    }

    fun loadSearchHistory() {
        viewModelScope.launch {
            _searchHistory.value = repository.getSearchHistory()
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            repository.clearSearchHistory()
            _searchHistory.value = emptyList()
        }
    }

    private suspend fun fetchAllCities(cities: List<CityResult>): List<WeatherState> {
        val useCaiyun = settingsStore.settings.first().useCaiyun
        return if (useCaiyun) {
            buildList {
                cities.forEachIndexed { index, city ->
                    if (index > 0) delay(500)
                    add(repository.getWeatherState(city))
                }
            }
        } else {
            supervisorScope {
                cities.map { city ->
                    async(Dispatchers.IO) { repository.getWeatherState(city) }
                }.awaitAll()
            }
        }
    }
}
