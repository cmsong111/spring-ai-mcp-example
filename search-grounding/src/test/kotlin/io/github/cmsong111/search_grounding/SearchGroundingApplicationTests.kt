package io.github.cmsong111.search_grounding

import io.github.cmsong111.search_grounding.service.SearchGroundingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean

@SpringBootTest
class SearchGroundingApplicationTests {

    @MockitoBean
    private lateinit var chatClient: ChatClient

    @Autowired
    private lateinit var searchGroundingService: SearchGroundingService

    @Test
    fun contextLoads() {
        assertThat(searchGroundingService).isNotNull
    }
}
