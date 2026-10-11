package io.github.cmsong111.mcp_server_webmvc.domain

import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * 예제용 인메모리 주문 저장소
 *
 * 실제 서비스라면 JPA Repository나 사내 주문 API 클라이언트가 이 자리에 들어갑니다.
 */
@Repository
class OrderRepository {

    private val orders = ConcurrentHashMap<String, Order>()

    init {
        listOf(
            Order("ORD-1001", "김남주", "기계식 키보드", 1, 159_000, OrderStatus.DELIVERED, LocalDate.of(2026, 9, 28)),
            Order("ORD-1002", "김남주", "27인치 모니터", 1, 389_000, OrderStatus.SHIPPING, LocalDate.of(2026, 10, 7)),
            Order("ORD-1003", "이영희", "USB-C 허브", 2, 78_000, OrderStatus.PREPARING, LocalDate.of(2026, 10, 9)),
            Order("ORD-1004", "박철수", "노이즈 캔슬링 헤드폰", 1, 429_000, OrderStatus.PAID, LocalDate.of(2026, 10, 10)),
        ).forEach { orders[it.orderId] = it }
    }

    fun findById(orderId: String): Order? = orders[orderId.uppercase()]

    fun findByCustomerName(customerName: String): List<Order> =
        orders.values.filter { it.customerName == customerName }.sortedBy { it.orderId }

    fun findAll(): List<Order> = orders.values.sortedBy { it.orderId }

    fun save(order: Order): Order {
        orders[order.orderId] = order
        return order
    }
}
