package io.github.cmsong111.tool_search

import io.github.cmsong111.tool_search.service.ToolSearchService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ToolSearchIntegrationTests {

    @Autowired
    private lateinit var toolSearchService: ToolSearchService

    @Test
    fun `정적 등록과 동적 검색의 토큰 사용량을 비교한다`() {
        val result = toolSearchService.compare("운송장 번호 4021-5678-0002 택배가 지금 어디쯤인지 추적해줘")

        println("=== [ToolSearch] Static vs Dynamic ===")
        listOf(result.static, result.dynamic).forEach { r ->
            println("[${r.mode}] promptTokens=${r.totalPromptTokens}, totalTokens=${r.totalTokens}")
            r.iterations.forEachIndexed { i, it -> println("  #${i + 1} tools(${it.toolsSentToModel.size})=${it.toolsSentToModel}") }
            println("  answer=${r.answer}")
        }
        println("======================================")

        assertThat(result.static.answer).contains("대전")
        assertThat(result.dynamic.answer).contains("대전")
        assertThat(result.dynamic.iterations.first().toolsSentToModel).containsExactly("toolSearchTool")
    }
}
