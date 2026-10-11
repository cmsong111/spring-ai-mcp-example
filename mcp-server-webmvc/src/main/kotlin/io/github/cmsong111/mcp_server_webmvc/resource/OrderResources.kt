package io.github.cmsong111.mcp_server_webmvc.resource

import io.github.cmsong111.mcp_server_webmvc.domain.OrderRepository
import io.github.cmsong111.mcp_server_webmvc.domain.OrderStatus
import org.springframework.ai.mcp.annotation.McpResource
import org.springframework.stereotype.Component

/**
 * MCP 리소스(Resource) 노출 예제
 *
 * 도구(Tool)가 "모델이 실행하는 함수"라면, 리소스는 "클라이언트가 읽어 가는 읽기 전용 컨텍스트"입니다.
 * URI 템플릿의 `{orderId}` 변수는 같은 이름의 메서드 파라미터로 바인딩됩니다.
 */
@Component
class OrderResources(
    private val orderRepository: OrderRepository
) {

    @McpResource(
        uri = "order://{orderId}",
        name = "order-detail",
        description = "주문번호에 해당하는 주문 상세를 텍스트로 제공합니다.",
        mimeType = "text/plain"
    )
    fun orderDetail(orderId: String): String {
        val order = orderRepository.findById(orderId)
            ?: return "주문번호 '$orderId'에 해당하는 주문이 없습니다."
        return """
            주문번호: ${order.orderId}
            주문자: ${order.customerName}
            상품: ${order.productName} x ${order.quantity}
            결제 금액: ${"%,d".format(order.totalPrice)}원
            주문일: ${order.orderedAt}
            상태: ${order.status.description}
        """.trimIndent()
    }

    @McpResource(
        uri = "order-status://codes",
        name = "order-status-codes",
        description = "주문 상태 코드와 한글 설명 목록입니다.",
        mimeType = "text/plain"
    )
    fun orderStatusCodes(): String {
        return OrderStatus.entries.joinToString("\n") { "${it.name}: ${it.description}" }
    }
}
