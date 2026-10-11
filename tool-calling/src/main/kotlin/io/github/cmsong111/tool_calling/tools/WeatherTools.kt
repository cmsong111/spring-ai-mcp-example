package io.github.cmsong111.tool_calling.tools

import io.github.cmsong111.tool_calling.dto.WeatherInfo
import org.slf4j.LoggerFactory
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * 외부 API 연동 도구 (날씨 API와 시각 조회를 모사)
 *
 * - 실제 서비스에서는 RestClient로 외부 날씨 API를 호출하는 자리입니다.
 * - 예제에서는 API 키 없이 실행할 수 있도록 고정된 응답을 반환합니다.
 */
@Component
class WeatherTools {

    private val log = LoggerFactory.getLogger(javaClass)

    private val weatherByCity = mapOf(
        "서울" to WeatherInfo("서울", 18.5, "맑음", 45),
        "부산" to WeatherInfo("부산", 21.0, "구름 조금", 60),
        "제주" to WeatherInfo("제주", 22.3, "비", 85),
    )

    @Tool(description = "도시의 현재 날씨(기온, 날씨 상태, 습도)를 조회합니다. 지원 도시: 서울, 부산, 제주")
    fun getCurrentWeather(
        @ToolParam(description = "날씨를 조회할 도시 이름 (예: 서울)") city: String
    ): WeatherInfo {
        log.info("[Tool] getCurrentWeather(city={})", city)

        return weatherByCity[city.trim()]
            ?: throw IllegalArgumentException("'$city'는 지원하지 않는 도시입니다. 지원 도시: ${weatherByCity.keys.joinToString()}")
    }

    @Tool(description = "한국 표준시(Asia/Seoul) 기준 현재 날짜와 시각을 조회합니다. '오늘', '내일' 같은 상대적 날짜를 계산할 때 사용합니다.")
    fun getCurrentDateTime(): String {
        log.info("[Tool] getCurrentDateTime()")
        return ZonedDateTime.now(ZoneId.of("Asia/Seoul")).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }
}
