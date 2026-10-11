package io.github.cmsong111.chat_memory_redis

import io.github.cmsong111.chat_memory_redis.config.ChatMemoryProperties
import io.github.cmsong111.chat_memory_redis.service.ChatMemoryService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * API 키와 Redis 없이 실행되는 단위 테스트
 *
 * 인메모리 리포지토리로 슬라이딩 윈도우, 세션 격리, 이력 삭제 동작을 검증합니다.
 */
class ChatMemoryServiceTests {

    private val maxMessages = 4
    private lateinit var service: ChatMemoryService

    @BeforeEach
    fun setUp() {
        val chatModel = mock(ChatModel::class.java)
        `when`(chatModel.options).thenReturn(GoogleGenAiChatOptions.builder().build())
        `when`(chatModel.call(any(Prompt::class.java))).thenAnswer { invocation ->
            val prompt = invocation.getArgument<Prompt>(0)
            ChatResponse(listOf(Generation(AssistantMessage("응답: ${prompt.userMessage.text}"))))
        }

        val repository = InMemoryChatMemoryRepository()
        val chatMemory = MessageWindowChatMemory.builder()
            .chatMemoryRepository(repository)
            .maxMessages(maxMessages)
            .build()
        val chatClient = ChatClient.builder(chatModel)
            .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
            .build()

        service = ChatMemoryService(chatClient, chatMemory, repository, ChatMemoryProperties(maxMessages))
    }

    @Test
    fun `윈도우 크기를 넘으면 오래된 메시지부터 정리된다`() {
        (1..3).forEach { service.chat("window", "질문$it") }

        val history = service.history("window")

        // 질문 3개 + 응답 3개 = 6개 중 최근 4개만 유지
        assertThat(history).hasSize(maxMessages)
        assertThat(history.map { it.text })
            .containsExactly("질문2", "응답: 질문2", "질문3", "응답: 질문3")
    }

    @Test
    fun `conversationId가 다르면 대화가 격리된다`() {
        service.chat("user-a", "나는 A야")
        service.chat("user-b", "나는 B야")

        assertThat(service.history("user-a").map { it.text }).containsExactly("나는 A야", "응답: 나는 A야")
        assertThat(service.history("user-b").map { it.text }).containsExactly("나는 B야", "응답: 나는 B야")
        assertThat(service.conversationIds()).containsExactlyInAnyOrder("user-a", "user-b")
    }

    @Test
    fun `이력을 삭제하면 해당 세션만 비워진다`() {
        service.chat("user-a", "안녕")
        service.chat("user-b", "안녕")

        service.clear("user-a")

        assertThat(service.history("user-a")).isEmpty()
        assertThat(service.history("user-b")).hasSize(2)
    }
}
