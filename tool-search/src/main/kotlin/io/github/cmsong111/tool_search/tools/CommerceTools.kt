package io.github.cmsong111.tool_search.tools

import org.slf4j.LoggerFactory
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component

/**
 * 주문 · 배송 · 결제 · 쿠폰 도메인 도구 (예제용 고정 응답)
 */
@Component
class CommerceTools {

    private val log = LoggerFactory.getLogger(javaClass)

    @Tool(description = "주문번호로 주문 상태(결제완료, 배송중, 배송완료 등)를 조회합니다.")
    fun getOrderStatus(@ToolParam(description = "주문번호 (예: ORD-1002)") orderId: String): String {
        log.info("[Tool] getOrderStatus({})", orderId)
        return "주문 $orderId: 배송중 (27인치 모니터)"
    }

    @Tool(description = "주문을 취소합니다. 배송 시작 전 주문만 취소할 수 있습니다.")
    fun cancelOrder(@ToolParam(description = "취소할 주문번호") orderId: String): String {
        log.info("[Tool] cancelOrder({})", orderId)
        return "주문 $orderId 은(는) 이미 배송이 시작되어 취소할 수 없습니다. 반품을 신청해 주세요."
    }

    @Tool(description = "배송 완료된 주문의 반품 및 환불을 신청합니다.")
    fun requestRefund(
        @ToolParam(description = "환불할 주문번호") orderId: String,
        @ToolParam(description = "환불 사유") reason: String
    ): String {
        log.info("[Tool] requestRefund({}, {})", orderId, reason)
        return "주문 $orderId 환불 신청 완료 (접수번호 RF-20261011-001, 사유: $reason)"
    }

    @Tool(description = "운송장 번호로 택배 배송 위치와 이동 이력을 추적합니다.")
    fun trackParcel(@ToolParam(description = "운송장 번호") trackingNumber: String): String {
        log.info("[Tool] trackParcel({})", trackingNumber)
        return "운송장 $trackingNumber: 대전 허브 터미널 도착 (2026-10-11 09:12), 내일 도착 예정"
    }

    @Tool(description = "배송지 우편번호와 상품 무게로 배송비를 계산합니다. 도서산간 지역은 추가 요금이 붙습니다.")
    fun estimateShippingFee(
        @ToolParam(description = "배송지 우편번호 5자리") zipCode: String,
        @ToolParam(description = "상품 무게(kg)") weightKg: Double
    ): String {
        log.info("[Tool] estimateShippingFee({}, {})", zipCode, weightKg)
        val base = if (weightKg <= 5) 3000 else 5000
        val extra = if (zipCode.startsWith("63")) 3000 else 0
        return "배송비: ${base + extra}원 (기본 ${base}원 + 도서산간 ${extra}원)"
    }

    @Tool(description = "상품 코드로 창고별 재고 수량을 확인합니다.")
    fun checkStock(@ToolParam(description = "상품 코드 (예: P-100)") productCode: String): String {
        log.info("[Tool] checkStock({})", productCode)
        return "상품 $productCode 재고: 수도권 창고 12개, 영남 창고 3개"
    }

    @Tool(description = "고객의 최근 결제 내역(결제일, 금액, 결제수단)을 조회합니다.")
    fun getPaymentHistory(@ToolParam(description = "고객 ID") customerId: String): String {
        log.info("[Tool] getPaymentHistory({})", customerId)
        return "고객 $customerId 최근 결제: 2026-10-05 329,000원(신용카드), 2026-09-21 89,000원(카카오페이)"
    }

    @Tool(description = "주문번호로 현금영수증 또는 카드 매출전표를 발급합니다.")
    fun issueReceipt(@ToolParam(description = "주문번호") orderId: String): String {
        log.info("[Tool] issueReceipt({})", orderId)
        return "주문 $orderId 영수증 발급 완료: https://example.com/receipts/$orderId"
    }

    @Tool(description = "고객이 보유한 사용 가능한 할인 쿠폰 목록을 조회합니다.")
    fun listCoupons(@ToolParam(description = "고객 ID") customerId: String): String {
        log.info("[Tool] listCoupons({})", customerId)
        return "고객 $customerId 보유 쿠폰: [WELCOME10] 10% 할인, [FREESHIP] 무료배송"
    }
}
