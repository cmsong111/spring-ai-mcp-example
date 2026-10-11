package io.github.cmsong111.tool_calling.tools

import io.github.cmsong111.tool_calling.dto.DeliveryStatus
import io.github.cmsong111.tool_calling.dto.OrderStatus
import org.slf4j.LoggerFactory
import org.springframework.ai.tool.annotation.Tool
import org.springframework.ai.tool.annotation.ToolParam
import org.springframework.stereotype.Component
import java.time.LocalDate

/**
 * 주문/배송 조회 도구
 *
 * - 실제 서비스에서는 OrderRepository 등을 주입받아 DB를 조회하지만, 예제에서는 인메모리 데이터를 사용합니다.
 * - `@Tool`의 description과 `@ToolParam`의 description은 JSON Schema로 변환되어 Gemini에게 전달되므로, 모델이 "언제, 어떻게" 호출할지 판단하는 근거가 됩니다.
 */
@Component
class OrderTools {

    private val log = LoggerFactory.getLogger(javaClass)

    private val orders: Map<String, OrderStatus> = listOf(
        OrderStatus("ORD-1001", "김남주", "기계식 키보드", DeliveryStatus.DELIVERED, "CJ대한통운", "6894-1234-0001", LocalDate.of(2026, 10, 8)),
        OrderStatus("ORD-1002", "김남주", "27인치 모니터", DeliveryStatus.SHIPPED, "한진택배", "4021-5678-0002", LocalDate.of(2026, 10, 13)),
        OrderStatus("ORD-1003", "이영희", "무선 마우스", DeliveryStatus.PREPARING, null, null, LocalDate.of(2026, 10, 15)),
        OrderStatus("ORD-1004", "박철수", "USB-C 허브", DeliveryStatus.CANCELLED, null, null, null),
    ).associateBy { it.orderId }

    @Tool(description = "주문번호로 주문의 상품명, 배송 상태, 택배사, 운송장 번호, 도착 예정일을 조회합니다. 주문번호 형식은 'ORD-' 뒤에 숫자 4자리입니다.")
    fun getOrderStatus(
        @ToolParam(description = "조회할 주문번호 (예: ORD-1002)") orderId: String
    ): OrderStatus {
        log.info("[Tool] getOrderStatus(orderId={})", orderId)

        val normalized = orderId.trim().uppercase()
        require(ORDER_ID_PATTERN.matches(normalized)) {
            "주문번호 형식이 올바르지 않습니다: '$orderId'. 'ORD-' 뒤에 숫자 4자리 형식이어야 합니다 (예: ORD-1002)."
        }

        return orders[normalized] ?: throw OrderNotFoundException(normalized)
    }

    @Tool(description = "고객 이름으로 해당 고객의 전체 주문 목록을 조회합니다.")
    fun findOrdersByCustomer(
        @ToolParam(description = "고객 이름 (예: 김남주)") customerName: String
    ): List<OrderStatus> {
        log.info("[Tool] findOrdersByCustomer(customerName={})", customerName)
        require(customerName.isNotBlank()) { "고객 이름은 비어 있을 수 없습니다." }

        return orders.values.filter { it.customerName == customerName.trim() }
    }

    /**
     * 컨트롤러에서 예제 데이터를 확인하기 위한 일반 메서드 (도구로 노출되지 않음)
     */
    fun findAll(): Collection<OrderStatus> = orders.values

    companion object {
        private val ORDER_ID_PATTERN = Regex("^ORD-\\d{4}$")
    }
}
