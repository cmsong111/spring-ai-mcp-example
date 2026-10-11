package io.github.cmsong111.mcp_server_webmvc.tool

import io.github.cmsong111.mcp_server_webmvc.domain.Order
import io.github.cmsong111.mcp_server_webmvc.domain.OrderRepository
import io.github.cmsong111.mcp_server_webmvc.domain.OrderStatus
import org.springframework.ai.mcp.annotation.McpTool
import org.springframework.ai.mcp.annotation.McpToolParam
import org.springframework.stereotype.Component

/**
 * MCP 클라이언트(Claude Desktop, Cursor, Spring AI MCP Client 등)에 노출되는 주문 도구 모음
 *
 * - `@McpTool`이 붙은 메서드는 MCP 서버 자동 구성의 어노테이션 스캐너가 찾아 `tools/list`에 등록합니다.
 * - `@McpToolParam`의 description은 JSON Schema의 파라미터 설명으로 전달되어 LLM이 인자를 채우는 근거가 됩니다.
 */
@Component
class OrderTools(
    private val orderRepository: OrderRepository
) {

    @McpTool(
        name = "get_order_status",
        description = "주문번호로 주문 상세와 현재 배송 상태를 조회합니다.",
        annotations = McpTool.McpAnnotations(readOnlyHint = true)
    )
    fun getOrderStatus(
        @McpToolParam(description = "조회할 주문번호 (예: ORD-1002)", required = true) orderId: String
    ): Order {
        return orderRepository.findById(orderId)
            ?: throw IllegalArgumentException("주문번호 '$orderId'에 해당하는 주문이 없습니다.")
    }

    @McpTool(
        name = "list_orders_by_customer",
        description = "고객 이름으로 해당 고객의 전체 주문 목록을 조회합니다.",
        annotations = McpTool.McpAnnotations(readOnlyHint = true)
    )
    fun listOrdersByCustomer(
        @McpToolParam(description = "주문자 이름 (예: 김남주)", required = true) customerName: String
    ): List<Order> {
        return orderRepository.findByCustomerName(customerName)
    }

    @McpTool(
        name = "cancel_order",
        description = "주문을 취소합니다. 결제 완료(PAID) 또는 상품 준비 중(PREPARING) 상태의 주문만 취소할 수 있습니다.",
        annotations = McpTool.McpAnnotations(destructiveHint = true, idempotentHint = true)
    )
    fun cancelOrder(
        @McpToolParam(description = "취소할 주문번호 (예: ORD-1004)", required = true) orderId: String
    ): Order {
        val order = getOrderStatus(orderId)
        require(order.status == OrderStatus.PAID || order.status == OrderStatus.PREPARING) {
            "'${order.status.description}' 상태의 주문은 취소할 수 없습니다."
        }
        return orderRepository.save(order.copy(status = OrderStatus.CANCELLED))
    }
}
