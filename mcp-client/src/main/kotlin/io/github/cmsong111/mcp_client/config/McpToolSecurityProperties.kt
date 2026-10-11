package io.github.cmsong111.mcp_client.config

import org.springframework.boot.context.properties.ConfigurationProperties

/**
 * MCP 도구 노출 허용 목록(allowlist) 설정
 *
 * @property allowedTools 연결 이름(=서버 이름)별로 Gemini에게 노출할 도구 이름 목록.
 *                        목록에 없는 서버나 도구는 ChatClient에 전달되지 않습니다.
 */
@ConfigurationProperties(prefix = "app.mcp")
data class McpToolSecurityProperties(
    val allowedTools: Map<String, Set<String>> = emptyMap()
)
