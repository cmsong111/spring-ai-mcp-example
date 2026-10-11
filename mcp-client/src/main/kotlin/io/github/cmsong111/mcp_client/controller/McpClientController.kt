package io.github.cmsong111.mcp_client.controller

import io.github.cmsong111.mcp_client.dto.ChatRequest
import io.github.cmsong111.mcp_client.dto.ChatResponse
import io.github.cmsong111.mcp_client.dto.ExposedTool
import io.github.cmsong111.mcp_client.dto.McpServerInfo
import io.github.cmsong111.mcp_client.service.McpChatService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/mcp")
class McpClientController(
    private val mcpChatService: McpChatService
) {

    /**
     * MCP 도구를 활용한 자연어 질의
     * 예시: POST /api/mcp/chat { "message": "ORD-1002 주문 배송 상태 알려줘" }
     */
    @PostMapping("/chat")
    fun chat(@RequestBody request: ChatRequest): ChatResponse {
        return ChatResponse(mcpChatService.chat(request.message))
    }

    /**
     * 연결된 MCP 서버와 각 서버가 제공하는 원본 도구 목록
     * 예시: GET /api/mcp/servers
     */
    @GetMapping("/servers")
    fun servers(): List<McpServerInfo> = mcpChatService.connectedServers()

    /**
     * 허용 목록 필터를 통과해 Gemini에게 실제로 노출되는 도구 목록
     * 예시: GET /api/mcp/tools
     */
    @GetMapping("/tools")
    fun tools(): List<ExposedTool> = mcpChatService.exposedTools()
}
