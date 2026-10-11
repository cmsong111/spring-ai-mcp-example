package io.github.cmsong111.mcp_client

import io.github.cmsong111.mcp_client.config.McpToolSecurityProperties
import io.github.cmsong111.mcp_client.service.McpChatService
import io.modelcontextprotocol.spec.McpSchema
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.mcp.McpConnectionInfo
import org.springframework.ai.mcp.McpToolFilter
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

/**
 * MCP 자동 연결을 끈 상태(spring.ai.mcp.client.enabled=false)에서 컨텍스트 로드와 도구 필터 동작을 검증합니다.
 * MCP 서버나 Gemini API 키 없이 실행됩니다.
 */
@SpringBootTest(properties = ["spring.ai.mcp.client.enabled=false"])
class McpClientApplicationTests {

    @Autowired
    private lateinit var mcpChatService: McpChatService

    @Autowired
    private lateinit var mcpToolFilter: McpToolFilter

    @Autowired
    private lateinit var properties: McpToolSecurityProperties

    @Test
    fun `MCP 연결이 없으면 서버와 도구 목록이 비어 있다`() {
        assertThat(mcpChatService.connectedServers()).isEmpty()
        assertThat(mcpChatService.exposedTools()).isEmpty()
    }

    @Test
    fun `허용 목록 설정이 바인딩된다`() {
        assertThat(properties.allowedTools["order-server"])
            .contains("get_order_status")
            .doesNotContain("cancel_order")
    }

    @Test
    fun `허용 목록에 있는 도구만 통과한다`() {
        val orderServer = connectionInfo("order-server")

        assertThat(mcpToolFilter.test(orderServer, tool("get_order_status"))).isTrue()
        assertThat(mcpToolFilter.test(orderServer, tool("cancel_order"))).isFalse()
        assertThat(mcpToolFilter.test(connectionInfo("unknown-server"), tool("get_order_status"))).isFalse()
    }

    private fun connectionInfo(serverName: String): McpConnectionInfo {
        val initializeResult = McpSchema.InitializeResult(
            "2025-06-18",
            McpSchema.ServerCapabilities.builder().tools(true).build(),
            McpSchema.Implementation(serverName, "0.1.0"),
            null
        )
        return McpConnectionInfo.builder()
            .clientCapabilities(McpSchema.ClientCapabilities.builder().build())
            .clientInfo(McpSchema.Implementation("test-client", "0.1.0"))
            .initializeResult(initializeResult)
            .build()
    }

    private fun tool(name: String): McpSchema.Tool =
        McpSchema.Tool.builder().name(name).description(name).inputSchema(
            McpSchema.JsonSchema("object", emptyMap(), emptyList(), null, null, null)
        ).build()
}
