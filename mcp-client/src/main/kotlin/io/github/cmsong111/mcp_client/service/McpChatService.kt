package io.github.cmsong111.mcp_client.service

import io.github.cmsong111.mcp_client.dto.ExposedTool
import io.github.cmsong111.mcp_client.dto.McpServerInfo
import io.modelcontextprotocol.client.McpSyncClient
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider
import org.springframework.beans.factory.ObjectProvider
import org.springframework.stereotype.Service

@Service
class McpChatService(
    private val chatClient: ChatClient,
    private val mcpSyncClients: ObjectProvider<List<McpSyncClient>>,
    private val mcpToolCallbacks: ObjectProvider<SyncMcpToolCallbackProvider>
) {

    /**
     * 자연어 질의 — Gemini가 필요하다고 판단하면 MCP 서버의 도구를 호출해 결과를 바탕으로 답변합니다.
     */
    fun chat(message: String): String {
        return chatClient.prompt()
            .user(message)
            .call()
            .content() ?: ""
    }

    /**
     * 연결된 MCP 서버별 원본 도구 목록 (허용 목록 필터 적용 전)
     */
    fun connectedServers(): List<McpServerInfo> {
        return mcpSyncClients.getIfAvailable { emptyList() }.map { client ->
            McpServerInfo(
                serverName = client.serverInfo.name(),
                serverVersion = client.serverInfo.version(),
                tools = client.listTools().tools().map { it.name() }
            )
        }
    }

    /**
     * 허용 목록 필터를 통과해 ChatClient에 실제로 등록된 도구 목록
     */
    fun exposedTools(): List<ExposedTool> {
        val provider = mcpToolCallbacks.ifAvailable ?: return emptyList()
        return provider.toolCallbacks.map {
            ExposedTool(name = it.toolDefinition.name(), description = it.toolDefinition.description())
        }
    }
}
