package com.shenqi.weather.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shenqi.weather.data.model.CityResult
import com.shenqi.weather.data.model.WeatherState
import com.shenqi.weather.data.local.SettingsStore
import com.shenqi.weather.data.repository.WeatherRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(
        val weatherList: List<WeatherState>,
        val selectedIndex: Int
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
    private val settingsStore: SettingsStore
) : ViewModel() {

    private val _selectedIndex = MutableStateFlow(0)
    val selectedIndex: StateFlow<Int> = _selectedIndex.asStateFlow()

    private val _searchUiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val searchUiState: StateFlow<SearchUiState> = _searchUiState.asStateFlow()

    // 最近更新时间（毫秒），0 表示尚未更新
    private val _lastUpdated = MutableStateFlow(0L)
    val lastUpdated: StateFlow<Long> = _lastUpdated.asStateFlow()

    // 下拉刷新进行中标记
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // 内存刷新触发事件，支持下拉刷新/点击重试时强制发起网络抓取
    private val _refreshEvent = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    /**
     * 合成天气主状态流。当本地收藏城市列表变化时，自动并发拉取各个城市的气象数据。
     * 联网前先展示本地缓存（离线可看 + 冷启动秒开），联网成功后写入缓存。
     */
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
                    // 1. 先尝试展示与当前城市匹配的缓存，避免白屏
                    val cached = repository.loadCache()
                    val cityIds = cities.map { it.id }.toSet()
                    val cachedMatched = cached?.first
                        ?.filter { it.city.id in cityIds }
                        ?.sortedBy { cities.indexOfFirst { c -> c.id == it.city.id } }
                    if (cachedMatched != null && cachedMatched.map { it.city.id } == cities.map { it.id }) {
                        _lastUpdated.value = cached.second
                        emit(WeatherUiState.Success(cachedMatched, _selectedIndex.value.coerceIn(0, cities.size - 1)))
                    } else {
                        emit(WeatherUiState.Loading)
                    }

                    // 2. 联网拉取最新数据
                    try {
                        val weatherStates = fetchAllCities(cities)
                        val now = System.currentTimeMillis()
                        repository.saveCache(weatherStates, now)
                        _lastUpdated.value = now
                        emit(WeatherUiState.Success(weatherStates, _selectedIndex.value.coerceIn(0, cities.size - 1)))
                    } catch (e: Exception) {
                        e.printStackTrace()
                        // 若已有缓存在展示，则保留缓存；否则报错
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

    /**
     * 选择当前查看的城市索引
     */
    fun selectCity(index: Int) {
        _selectedIndex.value = index
    }

    /**
     * 输入关键字查询城市
     */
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

    /**
     * 添加城市到本地 DataStore 收藏列表
     */
    fun addCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            if (currentCities.none { it.id == city.id }) {
                val newList = currentCities + city
                repository.saveCities(newList)
                _selectedIndex.value = newList.size - 1 // 添加后默认切到新城市
            }
            _searchUiState.value = SearchUiState.Idle
        }
    }

    /**
     * 添加或更新"当前定位"城市：若已存在同 id 则替换其坐标，并切换到该城市
     */
    fun addOrUpdateLocatedCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            val without = currentCities.filterNot { it.id == city.id }
            val newList = listOf(city) + without
            repository.saveCities(newList)
            _selectedIndex.value = 0
        }
    }

    /**
     * 在本地 DataStore 收藏列表中删除指定城市
     */
    fun deleteCity(city: CityResult) {
        viewModelScope.launch {
            val currentCities = repository.savedCities.first()
            val newList = currentCities.filterNot { it.id == city.id }
            repository.saveCities(newList)
            
            // 校正当前选中的城市索引
            val oldIndex = _selectedIndex.value
            if (oldIndex >= newList.size) {
                _selectedIndex.value = (newList.size - 1).coerceAtLeast(0)
            }
        }
    }

    /**
     * 刷新天气数据
     */
    fun refreshWeather() {
        _isRefreshing.value = true
        _refreshEvent.tryEmit(Unit)
    }

    /**
     * 彩云 API 有严格频率限制，多城市并行请求会触发 Rate limit。
     * 使用彩云时改为串行拉取并间隔；Open-Meteo 仍可并行。
     */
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
