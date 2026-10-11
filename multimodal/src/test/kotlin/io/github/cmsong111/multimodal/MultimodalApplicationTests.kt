package io.github.cmsong111.multimodal

import io.github.cmsong111.multimodal.service.MultimodalService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class MultimodalApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var multimodalService: MultimodalService

    @Test
    fun contextLoads() {
        assertThat(multimodalService).isNotNull
    }
}
