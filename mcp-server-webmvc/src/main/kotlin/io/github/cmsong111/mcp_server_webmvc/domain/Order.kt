package io.github.cmsong111.mcp_server_webmvc.domain

import java.time.LocalDate

/**
 * 주문 정보
 */
data class Order(
    val orderId: String,
    val customerName: String,
    val productName: String,
    val quantity: Int,
    val totalPrice: Long,
    val status: OrderStatus,
    val orderedAt: LocalDate,
)

/**
 * 주문 상태
 */
enum class OrderStatus(val description: String) {
    PAID("결제 완료"),
    PREPARING("상품 준비 중"),
    SHIPPING("배송 중"),
    DELIVERED("배송 완료"),
    CANCELLED("주문 취소"),
}
