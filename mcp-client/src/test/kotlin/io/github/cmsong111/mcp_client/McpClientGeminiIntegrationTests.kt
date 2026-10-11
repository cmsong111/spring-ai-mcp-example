package io.github.cmsong111.mcp_client

import io.github.cmsong111.mcp_client.service.McpChatService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

/**
 * Gemini가 STDIO MCP 서버의 도구를 스스로 호출해 답변하는 End-to-End 시나리오
 */
@SpringBootTest
@ActiveProfiles("stdio")
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class McpClientGeminiIntegrationTests {

    @Autowired
    private lateinit var mcpChatService: McpChatService

    @Test
    fun `Gemini가 MCP 도구로 게시글을 작성하고 목록을 조회한다`() {
        val answer = mcpChatService.chat(
            "제목은 'MCP 연동 테스트', 내용은 'Spring AI MCP Client로 작성한 글', 작성자는 'Gemini'로 게시글을 작성한 뒤 " +
                "전체 게시글 목록의 제목을 알려줘."
        )

        println("=== [MCP Client] Answer ===")
        println(answer)
        println("===========================")

        assertThat(answer).contains("MCP 연동 테스트")
    }
}
