package io.github.cmsong111.tool_calling

import io.github.cmsong111.tool_calling.service.ToolCallingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ToolCallingIntegrationTests {

    @Autowired
    private lateinit var toolCallingService: ToolCallingService

    @Test
    fun `Gemini가 주문 조회 도구를 호출해 운송장 번호를 답변한다`() {
        val answer = toolCallingService.chat("주문번호 ORD-1002 배송 상태와 운송장 번호 알려줘")

        println("=== [ToolCalling] Order Status ===")
        println(answer)
        println("==================================")

        assertThat(answer).contains("4021-5678-0002")
    }

    @Test
    fun `여러 도구를 조합해 답변한다`() {
        val answer = toolCallingService.chat("김남주 고객의 주문 중 배송 중인 상품이 뭐야? 그리고 지금 서울 날씨도 알려줘.")

        println("=== [ToolCalling] Multi Tools ===")
        println(answer)
        println("=================================")

        assertThat(answer).contains("모니터")
        assertThat(answer).contains("18.5")
    }

    @Test
    fun `존재하지 않는 주문은 도구 오류 메시지를 바탕으로 정중하게 안내한다`() {
        val answer = toolCallingService.chat("주문번호 ORD-9999 배송 상태 알려줘")

        println("=== [ToolCalling] Not Found ===")
        println(answer)
        println("===============================")

        assertThat(answer).isNotBlank()
    }
}
