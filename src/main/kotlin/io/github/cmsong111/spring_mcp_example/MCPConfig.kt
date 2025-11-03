package io.github.cmsong111.spring_mcp_example

import org.springframework.ai.tool.ToolCallbackProvider
import org.springframework.ai.tool.method.MethodToolCallbackProvider
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class MCPConfig(
    private val articleService: ArticleService
) {
    @Bean
    fun myTools(): ToolCallbackProvider {
        return MethodToolCallbackProvider.builder().toolObjects(articleService).build()
    }
}
