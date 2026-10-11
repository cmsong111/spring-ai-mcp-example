package io.github.cmsong111.mcp_client.config

import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor
import org.springframework.ai.mcp.McpToolFilter
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider
import org.springframework.beans.factory.ObjectProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class McpClientConfig {

    private val log = LoggerFactory.getLogger(javaClass)

    /**
     * 원격 MCP 서버가 제공하는 도구 중 허용 목록에 있는 것만 통과시키는 필터
     *
     * MCP 클라이언트 자동 구성은 이 빈을 감지해 `SyncMcpToolCallbackProvider`를 만들 때 적용합니다.
     * 삭제·취소처럼 파괴적인 도구를 LLM이 임의로 호출하지 못하도록 막는 1차 방어선입니다.
     */
    @Bean
    fun mcpToolFilter(properties: McpToolSecurityProperties): McpToolFilter {
        return McpToolFilter { connectionInfo, tool ->
            val serverName = connectionInfo.initializeResult()?.serverInfo()?.name()
            val allowed = properties.allowedTools[serverName]?.contains(tool.name()) == true
            if (!allowed) {
                log.info("MCP 도구 차단: server={}, tool={}", serverName, tool.name())
            }
            allowed
        }
    }

    /**
     * MCP 도구를 기본 도구로 등록한 Gemini ChatClient
     *
     * `SyncMcpToolCallbackProvider`는 MCP 클라이언트가 연결된 경우에만 등록되므로 ObjectProvider로 주입받습니다.
     */
    @Bean
    fun chatClient(
        builder: ChatClient.Builder,
        mcpToolCallbacks: ObjectProvider<SyncMcpToolCallbackProvider>
    ): ChatClient {
        builder
            .defaultSystem(
                """
                당신은 사내 시스템과 연결된 업무 비서입니다.
                주어진 도구로 확인한 사실만 근거로 한국어로 간결하게 답변하세요.
                도구로 확인할 수 없는 정보는 추측하지 말고 확인할 수 없다고 답하세요.
                """.trimIndent()
            )
            .defaultAdvisors(SimpleLoggerAdvisor())
        mcpToolCallbacks.ifAvailable { builder.defaultToolCallbacks(it) }
        return builder.build()
    }
}
