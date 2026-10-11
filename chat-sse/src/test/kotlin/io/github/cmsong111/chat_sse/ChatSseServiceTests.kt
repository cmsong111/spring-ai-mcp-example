package io.github.cmsong111.chat_sse

import io.github.cmsong111.chat_sse.service.ChatSseService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor
import org.springframework.ai.chat.memory.MessageWindowChatMemory
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.MessageType
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import reactor.core.publisher.Flux
import reactor.test.StepVerifier
import java.time.Duration
import java.util.concurrent.atomic.AtomicBoolean

/**
 * API 키 없이 실행되는 리액티브 스트림 단위 테스트
 *
 * ChatModel.stream()을 모의 Flux로 대체하고, 실제 ChatClient + MessageChatMemoryAdvisor를 구성하여
 * 토큰 순서, 업스트림 취소 전파, 대화 메모리 누적을 StepVerifier로 검증합니다.
 */
class ChatSseServiceTests {

    private lateinit var chatModel: ChatModel
    private lateinit var service: ChatSseService

    @BeforeEach
    fun setUp() {
        chatModel = mock(ChatModel::class.java)
        `when`(chatModel.options).thenReturn(GoogleGenAiChatOptions.builder().build())

        val chatMemory = MessageWindowChatMemory.builder().maxMessages(20).build()
        val chatClient = ChatClient.builder(chatModel)
            .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
            .build()

        service = ChatSseService(chatClient)
    }

    @Test
    fun `토큰이 생성 순서대로 스트리밍된다`() {
        `when`(chatModel.stream(any(Prompt::class.java))).thenReturn(chunks("스프링", " AI", "입니다."))

        StepVerifier.create(service.streamChat("안녕"))
            .expectNext("스프링", " AI", "입니다.")
            .verifyComplete()
    }

    @Test
    fun `구독을 취소하면 업스트림 모델 스트림까지 취소가 전파된다`() {
        val upstreamCancelled = AtomicBoolean(false)
        `when`(chatModel.stream(any(Prompt::class.java))).thenReturn(
            Flux.interval(Duration.ofMillis(50))
                .map { response("토큰$it") }
                .doOnCancel { upstreamCancelled.set(true) }
        )

        StepVerifier.create(service.streamChatWithConversation("cancel-session", "긴 답변을 해줘"))
            .expectNext("토큰0")
            .thenCancel() // 브라우저 닫기/새로고침과 동일한 상황
            .verify(Duration.ofSeconds(5))

        assertThat(upstreamCancelled).isTrue
    }

    @Test
    fun `같은 conversationId의 두 번째 요청에는 이전 대화가 함께 전달된다`() {
        `when`(chatModel.stream(any(Prompt::class.java)))
            .thenReturn(chunks("반가워요, ", "김남주님!"))
            .thenReturn(chunks("김남주님이라고 하셨어요."))

        StepVerifier.create(service.streamChatWithConversation("memory-session", "내 이름은 김남주야."))
            .thenConsumeWhile { true }
            .verifyComplete()
        StepVerifier.create(service.streamChatWithConversation("memory-session", "내 이름이 뭐라고?"))
            .thenConsumeWhile { true }
            .verifyComplete()

        val captor = ArgumentCaptor.forClass(Prompt::class.java)
        verify(chatModel, times(2)).stream(captor.capture())
        val secondPrompt = captor.allValues[1]

        assertThat(secondPrompt.instructions.map { it.messageType })
            .containsExactly(MessageType.USER, MessageType.ASSISTANT, MessageType.USER)
        assertThat(secondPrompt.instructions[0].text).isEqualTo("내 이름은 김남주야.")
        assertThat(secondPrompt.instructions[1].text).isEqualTo("반가워요, 김남주님!")
    }

    private fun chunks(vararg tokens: String): Flux<ChatResponse> = Flux.fromArray(tokens).map { response(it) }

    private fun response(token: String) = ChatResponse(listOf(Generation(AssistantMessage(token))))
}
