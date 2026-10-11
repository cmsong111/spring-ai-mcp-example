package io.github.cmsong111.structured_output

import io.github.cmsong111.structured_output.service.StructuredOutputService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class StructuredOutputApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var structuredOutputService: StructuredOutputService

    @Test
    fun contextLoads() {
        assertThat(structuredOutputService).isNotNull
    }
}
