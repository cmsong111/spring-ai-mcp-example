package io.github.cmsong111.tool_calling.tools

/**
 * 존재하지 않는 주문을 조회했을 때 발생하는 예외
 *
 * - RuntimeException 이므로 DefaultToolExecutionExceptionProcessor가 예외 메시지를 도구 결과로 변환해 모델에게 돌려줍니다.
 */
class OrderNotFoundException(orderId: String) : RuntimeException("주문번호 '$orderId'에 해당하는 주문을 찾을 수 없습니다.")
