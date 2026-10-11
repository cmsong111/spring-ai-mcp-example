package io.github.cmsong111.search_grounding

import io.github.cmsong111.search_grounding.service.SearchGroundingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class SearchGroundingIntegrationTests {

    @Autowired
    private lateinit var searchGroundingService: SearchGroundingService

    @Test
    fun `최신 정보 질문에 대해 출처 메타데이터와 함께 답변한다`() {
        val result = searchGroundingService.askWithGrounding("이번 주 IT 업계 주요 뉴스 3가지를 알려줘", strict = false)

        println("=== [SearchGrounding] Grounded Answer ===")
        println(result.answer)
        println("Queries: ${result.webSearchQueries}")
        result.sources.forEach { println("[${it.index}] ${it.title} - ${it.uri}") }
        println("=========================================")

        assertThat(result.answer).isNotBlank()
        assertThat(result.grounded).isTrue()
        assertThat(result.sources).isNotEmpty()
    }

    @Test
    fun `ChatClient 옵션으로 Grounding을 활성화해 답변한다`() {
        val result = searchGroundingService.askWithChatClient("오늘 서울 날씨 알려줘", includeToolInvocations = false)

        println("=== [SearchGrounding] ChatClient Answer ===")
        println(result.answer)
        println("===========================================")

        assertThat(result.answer).isNotBlank()
    }
}
