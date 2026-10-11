package io.github.cmsong111.tool_search.tools

import org.slf4j.LoggerFactory
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component

/**
 * 날씨 · 환율 · 공휴일 · 사내 업무 등 범용 도구 (예제용 고정 응답)
 */
@Component
class UtilityTools {

    private val log = LoggerFactory.getLogger(javaClass)

    @Tool(description = "도시의 현재 날씨와 기온을 조회합니다.")
    fun getWeather(@ToolParam(description = "도시 이름 (예: 서울)") city: String): String {
        log.info("[Tool] getWeather({})", city)
        return "$city 현재 날씨: 맑음, 18.5도"
    }

    @Tool(description = "통화 코드 간 실시간 환율을 조회합니다.")
    fun getExchangeRate(
        @ToolParam(description = "기준 통화 코드 (예: USD)") from: String,
        @ToolParam(description = "대상 통화 코드 (예: KRW)") to: String
    ): String {
        log.info("[Tool] getExchangeRate({}, {})", from, to)
        return "1 $from = 1,385.20 $to"
    }

    @Tool(description = "연도와 월을 입력받아 한국의 공휴일 목록을 조회합니다.")
    fun getPublicHolidays(
        @ToolParam(description = "연도 (예: 2026)") year: Int,
        @ToolParam(description = "월 (1~12)") month: Int
    ): String {
        log.info("[Tool] getPublicHolidays({}, {})", year, month)
        return "$year-$month 공휴일: 10월 3일 개천절, 10월 9일 한글날"
    }

    @Tool(description = "직원 사번으로 남은 연차 휴가 일수를 조회합니다.")
    fun getVacationBalance(@ToolParam(description = "직원 사번") employeeId: String): String {
        log.info("[Tool] getVacationBalance({})", employeeId)
        return "사번 $employeeId 잔여 연차: 7.5일"
    }

    @Tool(description = "회의실 이름과 시간으로 사내 회의실을 예약합니다.")
    fun reserveMeetingRoom(
        @ToolParam(description = "회의실 이름") room: String,
        @ToolParam(description = "예약 시작 시각 (ISO-8601)") startAt: String
    ): String {
        log.info("[Tool] reserveMeetingRoom({}, {})", room, startAt)
        return "회의실 $room 예약 완료 ($startAt, 1시간)"
    }

    @Tool(description = "두 도시 사이의 직선 거리(km)를 계산합니다.")
    fun calculateDistance(
        @ToolParam(description = "출발 도시") from: String,
        @ToolParam(description = "도착 도시") to: String
    ): String {
        log.info("[Tool] calculateDistance({}, {})", from, to)
        return "$from → $to 직선 거리: 약 325km"
    }
}
