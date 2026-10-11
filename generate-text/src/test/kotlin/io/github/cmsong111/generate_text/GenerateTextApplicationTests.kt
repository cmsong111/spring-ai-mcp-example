package io.github.cmsong111.generate_text

import io.github.cmsong111.generate_text.service.TextGenerationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.ai.chat.client.ChatClient

@SpringBootTest
class GenerateTextApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var textGenerationService: TextGenerationService

    @Test
    fun contextLoads() {
        assertThat(textGenerationService).isNotNull
    }
}
