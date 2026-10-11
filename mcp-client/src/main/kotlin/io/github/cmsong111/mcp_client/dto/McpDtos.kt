package io.github.cmsong111.mcp_client.dto

data class ChatRequest(
    val message: String
)

data class ChatResponse(
    val answer: String
)

/**
 * 연결된 MCP 서버 정보와 서버가 제공하는 전체 도구 목록
 */
data class McpServerInfo(
    val serverName: String,
    val serverVersion: String,
    val tools: List<String>
)

/**
 * 허용 목록 필터를 통과해 실제로 Gemini에게 전달되는 도구
 */
data class ExposedTool(
    val name: String,
    val description: String
)
