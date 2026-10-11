package io.github.cmsong111.tool_search.tools

import org.slf4j.LoggerFactory
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component

/**
 * 고객 · 멤버십 · 알림 도메인 도구 (예제용 고정 응답)
 */
@Component
class CustomerTools {

    private val log = LoggerFactory.getLogger(javaClass)

    @Tool(description = "고객 ID로 이름, 등급, 가입일 등 고객 프로필을 조회합니다.")
    fun getCustomerProfile(@ToolParam(description = "고객 ID (예: C-001)") customerId: String): String {
        log.info("[Tool] getCustomerProfile({})", customerId)
        return "고객 $customerId: 김남주, VIP 등급, 가입일 2023-03-01"
    }

    @Tool(description = "고객의 멤버십 적립 포인트 잔액과 소멸 예정 포인트를 조회합니다.")
    fun getLoyaltyPoints(@ToolParam(description = "고객 ID") customerId: String): String {
        log.info("[Tool] getLoyaltyPoints({})", customerId)
        return "고객 $customerId 포인트: 12,500P (이번 달 소멸 예정 1,000P)"
    }

    @Tool(description = "고객의 기본 배송지 주소를 변경합니다.")
    fun updateShippingAddress(
        @ToolParam(description = "고객 ID") customerId: String,
        @ToolParam(description = "새 배송지 주소") address: String
    ): String {
        log.info("[Tool] updateShippingAddress({}, {})", customerId, address)
        return "고객 $customerId 기본 배송지가 '$address'(으)로 변경되었습니다."
    }

    @Tool(description = "고객에게 SMS 문자 알림을 발송합니다.")
    fun sendSmsNotification(
        @ToolParam(description = "고객 ID") customerId: String,
        @ToolParam(description = "발송할 문자 내용") message: String
    ): String {
        log.info("[Tool] sendSmsNotification({}, {})", customerId, message)
        return "고객 $customerId 에게 SMS 발송 완료"
    }

    @Tool(description = "고객 문의(1:1 상담) 티켓을 생성하여 상담원에게 연결합니다.")
    fun createSupportTicket(
        @ToolParam(description = "고객 ID") customerId: String,
        @ToolParam(description = "문의 내용 요약") summary: String
    ): String {
        log.info("[Tool] createSupportTicket({}, {})", customerId, summary)
        return "상담 티켓 TK-7781 생성 완료. 평균 응답 시간 2시간"
    }
}
