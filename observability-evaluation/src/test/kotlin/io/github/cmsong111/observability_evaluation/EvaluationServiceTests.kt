package io.github.cmsong111.observability_evaluation

import io.github.cmsong111.observability_evaluation.knowledge.KnowledgeBase
import io.github.cmsong111.observability_evaluation.service.AssistantService
import io.github.cmsong111.observability_evaluation.service.EvaluationService
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * API 키 없이 실행되는 단위 테스트
 * - 답변 생성 모델과 심사(Judge) 모델을 각각 Mock ChatModel로 대체합니다.
 */
class EvaluationServiceTests {

    private val knowledgeBase = KnowledgeBase()
    private val meterRegistry = SimpleMeterRegistry()

    private fun mockModel(reply: String): ChatModel {
        val model = mock(ChatModel::class.java)
        `when`(model.options).thenReturn(GoogleGenAiChatOptions.builder().model("gemini-3.5-flash-lite").build())
        `when`(model.call(any(Prompt::class.java)))
            .thenReturn(ChatResponse(listOf(Generation(AssistantMessage(reply)))))
        return model
    }

    private fun evaluationService(answer: String, judgeReply: String): EvaluationService {
        val assistantService = AssistantService(ChatClient.builder(mockModel(answer)).build(), knowledgeBase)
        return EvaluationService(
            assistantService = assistantService,
            knowledgeBase = knowledgeBase,
            judgeChatClientBuilder = ChatClient.builder(mockModel(judgeReply)),
            meterRegistry = meterRegistry
        )
    }

    @Test
    fun `지식 베이스 검색은 질문 키워드와 관련된 문서를 반환한다`() {
        val documents = knowledgeBase.search("미사용 연차는 며칠까지 이월할 수 있나요?")

        assertThat(documents).isNotEmpty
        assertThat(documents.first().id).isEqualTo("policy-annual-leave")
    }

    @Test
    fun `심사 모델이 YES로 판정하면 Relevancy 평가를 통과하고 메트릭이 기록된다`() {
        val result = evaluationService(answer = "최대 5일까지 이월할 수 있습니다.", judgeReply = "YES")
            .evaluateRelevancy("미사용 연차는 며칠까지 이월할 수 있나요?")

        assertThat(result.pass).isTrue()
        assertThat(result.score).isEqualTo(1.0f)
        assertThat(result.sourceDocumentIds).contains("policy-annual-leave")
        assertThat(
            meterRegistry.counter("ai.evaluation.result", "evaluator", "relevancy", "pass", "true").count()
        ).isEqualTo(1.0)
    }

    @Test
    fun `심사 모델이 no로 판정하면 FactChecking 평가에 실패한다`() {
        val result = evaluationService(answer = "", judgeReply = "no")
            .factCheck("미사용 연차는 10일까지 이월할 수 있다.")

        assertThat(result.pass).isFalse()
        assertThat(
            meterRegistry.counter("ai.evaluation.result", "evaluator", "fact-checking", "pass", "false").count()
        ).isEqualTo(1.0)
    }
}
