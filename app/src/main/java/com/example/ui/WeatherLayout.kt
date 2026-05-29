package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CurrentWeather
import com.example.data.DailyForecast
import com.example.data.HourlyForecast
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.text.SimpleDateFormat
import java.util.*

fun getWeatherInfo(code: Int): WeatherCondition {
    return when (code) {
        0 -> WeatherCondition("Soleil", Icons.Rounded.WbSunny, Color(0xFFFFB300), Color(0xFFFFF9C4))
        1, 2, 3 -> WeatherCondition("Nuageux", Icons.Rounded.Cloud, Color(0xFF90A4AE), Color(0xFFECEFF1))
        45, 48 -> WeatherCondition("Brouillard", Icons.Rounded.FilterDrama, Color(0xFF78909C), Color(0xFFCFD8DC))
        51, 53, 55 -> WeatherCondition("Bruine", Icons.Rounded.Grain, Color(0xFF4FC3F7), Color(0xFFE1F5FE))
        56, 57 -> WeatherCondition("Bruine Verglaçante", Icons.Rounded.AcUnit, Color(0xFF00B0FF), Color(0xFFE0F7FA))
        61, 63, 65 -> WeatherCondition("Pluie", Icons.Rounded.Water, Color(0xFF1E88E5), Color(0xFFBBDEFB))
        66, 67 -> WeatherCondition("Pluie Verglaçante", Icons.Rounded.AcUnit, Color(0xFF0091EA), Color(0xFFE0F7FA))
        71, 73, 75 -> WeatherCondition("Neige", Icons.Rounded.AcUnit, Color(0xFF4FC3F7), Color(0xFFE1F5FE))
        77 -> WeatherCondition("Grêle", Icons.Rounded.AcUnit, Color(0xFF0288D1), Color(0xFFB3E5FC))
        80, 81, 82 -> WeatherCondition("Averses", Icons.Rounded.WaterDrop, Color(0xFF1976D2), Color(0xFFE3F2FD))
        85, 86 -> WeatherCondition("Averses de Neige", Icons.Rounded.AcUnit, Color(0xFF00BCD4), Color(0xFFE0F7FA))
        95, 96, 99 -> WeatherCondition("Orage", Icons.Rounded.FlashOn, Color(0xFFD84315), Color(0xFFFFCCBC))
        else -> WeatherCondition("Inconnu", Icons.Rounded.Help, Color(0xFF757575), Color(0xFFEEEEEE))
    }
}

data class WeatherCondition(
    val description: String,
    val icon: ImageVector,
    val primaryColor: Color,
    val containerColor: Color
)

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WeatherLayout(
    viewModel: WeatherViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    // Location Permission state via Accompanist
    val locationPermissionState = rememberPermissionState(
        android.Manifest.permission.ACCESS_FINE_LOCATION
    )

    val isPermissionGranted = locationPermissionState.status.isGranted

    // Fetch the weather whenever the permission status is updated
    LaunchedEffect(isPermissionGranted) {
        viewModel.refreshWeather(context, isPermissionGranted)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Climat Local",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                ),
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshWeather(context, isPermissionGranted) },
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh weather"
                        )
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                is WeatherUiState.Loading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 4.dp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Chargement de la météo...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                    }
                }
                is WeatherUiState.Success -> {
                    WeatherDetailsContent(
                        state = state,
                        isPermissionGranted = isPermissionGranted,
                        onGrantPermissionClick = {
                            locationPermissionState.launchPermissionRequest()
                        },
                        onRefreshClick = {
                            viewModel.refreshWeather(context, isPermissionGranted)
                        }
                    )
                }
                is WeatherUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Error icon",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Une erreur est survenue",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.refreshWeather(context, isPermissionGranted) },
                            modifier = Modifier.testTag("retry_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Réessayer")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeatherDetailsContent(
    state: WeatherUiState.Success,
    isPermissionGranted: Boolean,
    onGrantPermissionClick: () -> Unit,
    onRefreshClick: () -> Unit
) {
    val current = state.weather.current
    val daily = state.weather.daily
    val hourly = state.weather.hourly

    val condition = current?.let { getWeatherInfo(it.weatherCode) } ?: WeatherCondition("Inconnu", Icons.Rounded.Help, Color(0xFF757575), Color(0xFFEEEEEE))

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("weather_content_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Permission notification banner
        if (!isPermissionGranted) {
            item {
                PermissionBannerCard(onGrantPermissionClick)
            }
        } else if (state.isFallback) {
            item {
                FallbackBannerCard(onRefreshClick)
            }
        }

        // Hero Weather Card
        item {
            MainWeatherCard(state, condition)
        }

        // Secondary weather stats (Apparent feel, humidity, wind)
        if (current != null) {
            item {
                CurrentDetailsGrid(current)
            }
        }

        // Daily 24H Hourly Scroll
        if (hourly != null) {
            item {
                HourlyForecastSection(hourly)
            }
        }

        // Forecast Row Blocks
        if (daily != null) {
            item {
                DailyForecastSection(daily)
            }
        }
    }
}

@Composable
fun PermissionBannerCard(onGrantClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("permission_banner_card"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Météo de votre position",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Autorisez la localisation pour afficher la météo locale exacte.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.testTag("grant_permission_button")
            ) {
                Text("Autoriser", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun FallbackBannerCard(onRefreshClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.LocationSearching,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(28.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Localisation indisponible",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    "Affichage de la météo par défaut. Cliquez pour réessayer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                )
            }
            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier.testTag("retry_location_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retry location",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}

@Composable
fun MainWeatherCard(state: WeatherUiState.Success, condition: WeatherCondition) {
    val current = state.weather.current
    val temp = current?.temperature ?: 0.0

    // Sky gradient matches light day/dark night
    val isDay = current?.isDay ?: 1
    val startGradient = if (isDay == 1) Color(0xFF1E88E5) else Color(0xFF1A237E)
    val endGradient = if (isDay == 1) Color(0xFF64B5F6) else Color(0xFF3F51B5)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("main_weather_card"),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(startGradient, endGradient)
                    )
                )
                .padding(24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = state.cityName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Actuellement",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = condition.icon,
                    contentDescription = condition.description,
                    tint = condition.primaryColor,
                    modifier = Modifier
                        .size(80.dp)
                        .padding(end = 12.dp)
                )
                Column {
                    Text(
                        text = "${temp.toInt()}°C",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 64.sp
                        ),
                        color = Color.White
                    )
                    Text(
                        text = condition.description,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dailyForecast = state.weather.daily
                if (dailyForecast != null && dailyForecast.maxTemperatures.isNotEmpty()) {
                    Text(
                        text = "Max: ${dailyForecast.maxTemperatures[0].toInt()}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = "•",
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "Min: ${dailyForecast.minTemperatures[0].toInt()}°",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
fun CurrentDetailsGrid(current: CurrentWeather) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Conditions en Détail",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DetailItem(
                    icon = Icons.Rounded.Thermostat,
                    label = "Ressenti",
                    value = "${current.apparentTemperature.toInt()}°C",
                    modifier = Modifier.weight(1f)
                )
                DetailItem(
                    icon = Icons.Rounded.WaterDrop,
                    label = "Humidité",
                    value = "${current.humidity}%",
                    modifier = Modifier.weight(1f)
                )
                DetailItem(
                    icon = Icons.Rounded.Air,
                    label = "Vent",
                    value = "${current.windSpeed.toInt()} km/h",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun DetailItem(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
    }
}

@Composable
fun HourlyForecastSection(hourly: HourlyForecast) {
    val limit = minOf(hourly.time.size, 12)
    val timeFormatIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.getDefault())
    val timeFormatOut = SimpleDateFormat("HH:mm", Locale.getDefault())

    Column {
        Text(
            text = "Évolution par Heure",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items((0 until limit).toList()) { index ->
                val timeStr = hourly.time[index]
                val hourLabel = try {
                    val date = timeFormatIn.parse(timeStr)
                    if (date != null) timeFormatOut.format(date) else timeStr.substring(11, 16)
                } catch (e: Exception) {
                    timeStr.substring(11, 16)
                }

                val temp = hourly.temperatures[index]
                val code = hourly.weatherCodes[index]
                val itemCondition = getWeatherInfo(code)

                Card(
                    modifier = Modifier.width(75.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(vertical = 12.dp, horizontal = 8.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hourLabel,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Icon(
                            imageVector = itemCondition.icon,
                            contentDescription = itemCondition.description,
                            tint = itemCondition.primaryColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "${temp.toInt()}°",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DailyForecastSection(daily: DailyForecast) {
    val size = daily.time.size
    val dayFormatIn = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val dayFormatOut = SimpleDateFormat("EEEE d MMM", Locale.FRANCE)

    Column {
        Text(
            text = "Prévisions sur 7 Jours",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
            ),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                (0 until size).forEach { index ->
                    val dayStr = daily.time[index]
                    val dayLabel = try {
                        val date = dayFormatIn.parse(dayStr)
                        if (date != null) {
                            val formatted = dayFormatOut.format(date)
                            formatted.replaceFirstChar { it.lowercase() }
                        } else dayStr
                    } catch (e: Exception) {
                        dayStr
                    }

                    val tempMax = daily.maxTemperatures[index]
                    val tempMin = daily.minTemperatures[index]
                    val code = daily.weatherCodes[index]
                    val prSum = daily.precipitationSum.getOrNull(index) ?: 0.0
                    val itemCondition = getWeatherInfo(code)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1.5f),
                            maxLines = 1
                        )

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = itemCondition.icon,
                                contentDescription = itemCondition.description,
                                tint = itemCondition.primaryColor,
                                modifier = Modifier.size(24.dp)
                            )
                            if (prSum > 0.0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${prSum.toInt()}mm",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = "${tempMax.toInt()}°",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${tempMin.toInt()}°",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                    }

                    if (index < size - 1) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
