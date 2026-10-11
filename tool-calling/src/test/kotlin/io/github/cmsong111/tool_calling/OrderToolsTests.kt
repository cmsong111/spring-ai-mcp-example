package io.github.cmsong111.tool_calling

import io.github.cmsong111.tool_calling.dto.DeliveryStatus
import io.github.cmsong111.tool_calling.tools.OrderNotFoundException
import io.github.cmsong111.tool_calling.tools.OrderTools
import io.github.cmsong111.tool_calling.tools.WeatherTools
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.ai.support.ToolCallbacks
import org.springframework.ai.tool.execution.DefaultToolExecutionExceptionProcessor
import org.springframework.ai.tool.execution.ToolExecutionException

/**
 * LLM 없이 도구 메서드와 도구 정의(JSON Schema)를 직접 검증하는 단위 테스트
 */
class OrderToolsTests {

    private val orderTools = OrderTools()
    private val weatherTools = WeatherTools()

    @Test
    fun `주문번호로 배송 상태를 조회한다`() {
        val status = orderTools.getOrderStatus("ord-1002")

        assertThat(status.orderId).isEqualTo("ORD-1002")
        assertThat(status.status).isEqualTo(DeliveryStatus.SHIPPED)
        assertThat(status.courier).isEqualTo("한진택배")
    }

    @Test
    fun `잘못된 형식의 주문번호는 IllegalArgumentException을 던진다`() {
        assertThatThrownBy { orderTools.getOrderStatus("1002") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("형식이 올바르지 않습니다")
    }

    @Test
    fun `존재하지 않는 주문은 OrderNotFoundException을 던진다`() {
        assertThatThrownBy { orderTools.getOrderStatus("ORD-9999") }
            .isInstanceOf(OrderNotFoundException::class.java)
    }

    @Test
    fun `고객 이름으로 주문 목록을 조회한다`() {
        assertThat(orderTools.findOrdersByCustomer("김남주"))
            .extracting("orderId")
            .containsExactlyInAnyOrder("ORD-1001", "ORD-1002")
    }

    @Test
    fun `@Tool 메서드가 파라미터 이름과 설명을 포함한 JSON Schema 도구 정의로 변환된다`() {
        val callbacks = ToolCallbacks.from(orderTools, weatherTools)
        val definitions = callbacks.associate { it.toolDefinition.name() to it.toolDefinition }

        assertThat(definitions.keys).containsExactlyInAnyOrder(
            "getOrderStatus", "findOrdersByCustomer", "getCurrentWeather", "getCurrentDateTime"
        )
        assertThat(definitions.getValue("getOrderStatus").inputSchema())
            .contains("\"orderId\"")
            .contains("조회할 주문번호")
    }

    @Test
    fun `도구 실행 예외는 ToolExecutionException으로 감싸지고, 기본 처리기는 이를 모델에게 돌려줄 메시지로 변환한다`() {
        val callback = ToolCallbacks.from(orderTools).first { it.toolDefinition.name() == "getOrderStatus" }

        val exception = org.junit.jupiter.api.assertThrows<ToolExecutionException> {
            callback.call("""{"orderId":"ORD-9999"}""")
        }

        // spring.ai.tools.throw-exception-on-error=false (기본값)일 때의 동작
        val messageForModel = DefaultToolExecutionExceptionProcessor.builder().build().process(exception)
        assertThat(messageForModel).contains("ORD-9999").contains("찾을 수 없습니다")
    }

    @Test
    fun `커스텀 처리기는 Gemini가 파싱할 수 있도록 예외 메시지를 JSON으로 감싼다`() {
        val callback = ToolCallbacks.from(orderTools).first { it.toolDefinition.name() == "getOrderStatus" }
        val exception = org.junit.jupiter.api.assertThrows<ToolExecutionException> {
            callback.call("""{"orderId":"ORD-9999"}""")
        }

        val processor = ToolCallingApplication().toolExecutionExceptionProcessor()
        val json = processor.process(exception)

        val parsed: Map<String, String>? = org.springframework.ai.util.json.JsonParser.fromJson(
            json, object : tools.jackson.core.type.TypeReference<Map<String, String>>() {}
        )
        assertThat(parsed!!["error"]).contains("ORD-9999").contains("찾을 수 없습니다")
    }

    @Test
    fun `도구 콜백을 JSON 입력으로 호출하면 결과가 JSON 문자열로 직렬화된다`() {
        val callback = ToolCallbacks.from(orderTools).first { it.toolDefinition.name() == "getOrderStatus" }

        val result = callback.call("""{"orderId":"ORD-1002"}""")

        assertThat(result).contains("\"status\":\"SHIPPED\"").contains("4021-5678-0002")
    }
}
