package io.github.cmsong111.mcp_client

import io.github.cmsong111.mcp_client.service.McpChatService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles

/**
 * mcp-server-stdio jar를 실제 자식 프로세스로 실행해 STDIO 핸드셰이크와 도구 필터링을 검증합니다.
 * (Gradle test 태스크가 bootJar를 먼저 빌드하고 MCP_STDIO_SERVER_JAR 시스템 프로퍼티로 경로를 넘겨줍니다. Gemini API 키 불필요)
 */
@SpringBootTest
@ActiveProfiles("stdio")
class McpClientStdioIntegrationTests {

    @Autowired
    private lateinit var mcpChatService: McpChatService

    @Test
    fun `STDIO로 article-server에 연결되어 전체 도구 목록을 조회한다`() {
        val servers = mcpChatService.connectedServers()

        assertThat(servers).hasSize(1)
        assertThat(servers.first().serverName).isEqualTo("article-server")
        assertThat(servers.first().tools).contains("createArticle", "listArticles", "deleteArticle")
    }

    @Test
    fun `허용 목록에 없는 deleteArticle 도구는 ChatClient에 노출되지 않는다`() {
        val exposed = mcpChatService.exposedTools().map { it.name }

        assertThat(exposed).contains("createArticle", "getArticle", "listArticles", "updateArticle")
        assertThat(exposed).doesNotContain("deleteArticle")
    }
}
