package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocationHelper
import com.example.data.OpenMeteoResponse
import com.example.data.WeatherApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    object Loading : WeatherUiState
    data class Success(
        val weather: OpenMeteoResponse,
        val cityName: String,
        val isFallback: Boolean,
        val latitude: Double,
        val longitude: Double
    ) : WeatherUiState
    data class Error(val message: String) : WeatherUiState
}

class WeatherViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    // Default Fallback: Paris, France
    private val defaultLat = 48.8566
    private val defaultLon = 2.3522
    private val defaultCity = "Paris, Île-de-France"

    fun refreshWeather(context: Context, hasPermission: Boolean) {
        viewModelScope.launch {
            _uiState.value = WeatherUiState.Loading
            try {
                if (hasPermission) {
                    val location = LocationHelper.getCurrentLocation(context)
                    if (location != null) {
                        val lat = location.latitude
                        val lon = location.longitude
                        val city = LocationHelper.getCityName(context, lat, lon)
                        val response = WeatherApi.service.getForecast(lat, lon)
                        _uiState.value = WeatherUiState.Success(
                            weather = response,
                            cityName = city,
                            isFallback = false,
                            latitude = lat,
                            longitude = lon
                        )
                    } else {
                        // Fallback: Location was null (e.g. permissions granted block but emulator doesn't set location)
                        val response = WeatherApi.service.getForecast(defaultLat, defaultLon)
                        _uiState.value = WeatherUiState.Success(
                            weather = response,
                            cityName = "$defaultCity (Fallback)",
                            isFallback = true,
                            latitude = defaultLat,
                            longitude = defaultLon
                        )
                    }
                } else {
                    // Fallback: No permission granted
                    val response = WeatherApi.service.getForecast(defaultLat, defaultLon)
                    _uiState.value = WeatherUiState.Success(
                        weather = response,
                        cityName = defaultCity,
                        isFallback = true,
                        latitude = defaultLat,
                        longitude = defaultLon
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _uiState.value = WeatherUiState.Error(
                    e.localizedMessage ?: "Failed to retrieve weather details. Please check your internet connection."
                )
            }
        }
    }
}
