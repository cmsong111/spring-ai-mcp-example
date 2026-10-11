package io.github.cmsong111.tool_calling.dto

import java.time.LocalDate

/**
 * 주문 배송 상태 정보 (도구 호출 결과로 모델에게 JSON 직렬화되어 전달됩니다)
 */
data class OrderStatus(
    val orderId: String,
    val customerName: String,
    val productName: String,
    val status: DeliveryStatus,
    val courier: String?,
    val trackingNumber: String?,
    val estimatedDeliveryDate: LocalDate?
)

enum class DeliveryStatus {
    PAYMENT_COMPLETED,
    PREPARING,
    SHIPPED,
    DELIVERED,
    CANCELLED
}
