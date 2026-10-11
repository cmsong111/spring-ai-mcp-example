package io.github.cmsong111.chat_sse

import io.github.cmsong111.chat_sse.service.ChatSseService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import reactor.test.StepVerifier

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "SPRING_AI_GOOGLE_GENAI_API_KEY", matches = ".+")
class ChatSseIntegrationTests {

    @Autowired
    private lateinit var chatSseService: ChatSseService

    @Test
    fun `실시간 SSE 스트리밍 토큰 수신 검증`() {
        val message = "자바와 코틀린의 차이점을 짧게 3단어로 표현해줘."
        val tokenFlux = chatSseService.streamChat(message)

        val receivedTokens = mutableListOf<String>()

        StepVerifier.create(
            tokenFlux.doOnNext { token ->
                receivedTokens.add(token)
                print(token)
            }
        )
            .thenConsumeWhile { true }
            .verifyComplete()

        println("\n=== [ChatSSE] Total Tokens Received: ${receivedTokens.size} ===")
        val fullResponse = receivedTokens.joinToString("")
        println("Full Response: $fullResponse")
        println("==================================================")

        assertThat(receivedTokens).isNotEmpty
        assertThat(fullResponse).isNotBlank()
    }

    @Test
    fun `대화 세션 ID 기반 멀티턴 스트리밍 대화 검증`() {
        val conversationId = "test-session-123"

        // 1번째 질문: 이름 소개
        val firstFlux = chatSseService.streamChatWithConversation(conversationId, "내 이름은 김남주야. 기억해둬.")
        StepVerifier.create(firstFlux).thenConsumeWhile { true }.verifyComplete()

        // 2번째 질문: 이름 확인
        val secondFlux = chatSseService.streamChatWithConversation(conversationId, "내 이름이 뭐라고?")
        val secondTokens = mutableListOf<String>()

        StepVerifier.create(secondFlux.doOnNext { secondTokens.add(it) })
            .thenConsumeWhile { true }
            .verifyComplete()

        val answer = secondTokens.joinToString("")
        println("=== [ChatSSE] Multi-turn Memory Recall ===")
        println("Answer: $answer")
        println("==========================================")

        assertThat(answer).contains("김남주")
    }
}
