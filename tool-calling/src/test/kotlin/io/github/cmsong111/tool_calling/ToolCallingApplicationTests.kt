package io.github.cmsong111.tool_calling

import io.github.cmsong111.tool_calling.service.ToolCallingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class ToolCallingApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var toolCallingService: ToolCallingService

    @Test
    fun contextLoads() {
        assertThat(toolCallingService).isNotNull
    }
}
