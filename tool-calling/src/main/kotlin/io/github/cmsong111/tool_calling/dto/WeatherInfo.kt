package io.github.cmsong111.tool_calling.dto

/**
 * 외부 날씨 API 응답을 모사한 DTO
 */
data class WeatherInfo(
    val city: String,
    val temperatureCelsius: Double,
    val condition: String,
    val humidityPercent: Int
)
