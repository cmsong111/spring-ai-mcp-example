package io.github.cmsong111.chat_sse

import io.github.cmsong111.chat_sse.service.ChatSseService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class ChatSseApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var chatSseService: ChatSseService

    @Test
    fun contextLoads() {
        assertThat(chatSseService).isNotNull
    }
}
