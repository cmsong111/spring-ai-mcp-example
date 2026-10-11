package io.github.cmsong111.rag_pgvector

import io.github.cmsong111.rag_pgvector.dto.AskRequest
import io.github.cmsong111.rag_pgvector.dto.DocumentRequest
import io.github.cmsong111.rag_pgvector.service.RagService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.document.Document
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore

/**
 * Gemini·PostgreSQL 없이 실행되는 RagService 단위 테스트
 *
 * - VectorStore는 Mockito mock
 * - ChatModel은 전달받은 프롬프트를 기록하는 가짜 구현체 (실제 QuestionAnswerAdvisor 동작을 검증)
 */
class RagServiceTests {

    private val vectorStore: VectorStore = mock(VectorStore::class.java)
    private val fakeChatModel = RecordingChatModel("연차는 다음 해로 이월되지 않습니다.")
    private val ragService = RagService(ChatClient.create(fakeChatModel), vectorStore)

    private val retrieved = listOf(
        Document.builder()
            .id("doc-1")
            .text("미사용 연차는 다음 해로 이월되지 않습니다.")
            .metadata(mapOf("department" to "HR", "file_name" to "employee-handbook.pdf"))
            .score(0.87)
            .build()
    )

    @Test
    fun `문서 적재 시 텍스트와 메타데이터가 Document로 변환되어 VectorStore에 저장된다`() {
        val ids = ragService.addDocuments(
            listOf(DocumentRequest("재택근무 시 VPN을 사용합니다.", mapOf("department" to "SECURITY")))
        )

        @Suppress("UNCHECKED_CAST")
        val captor = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<Document>>
        verify(vectorStore).add(captor.capture())
        assertThat(captor.value).hasSize(1)
        assertThat(captor.value[0].metadata["department"]).isEqualTo("SECURITY")
        assertThat(ids).containsExactly(captor.value[0].id)
    }

    @Test
    fun `검색 조건(topK, 임계값, 필터)이 SearchRequest로 전달된다`() {
        `when`(vectorStore.similaritySearch(any(SearchRequest::class.java))).thenReturn(retrieved)

        val results = ragService.search(AskRequest("연차 이월", topK = 5, similarityThreshold = 0.7, filterExpression = "department == 'HR'"))

        val captor = ArgumentCaptor.forClass(SearchRequest::class.java)
        verify(vectorStore).similaritySearch(captor.capture())
        assertThat(captor.value.query).isEqualTo("연차 이월")
        assertThat(captor.value.topK).isEqualTo(5)
        assertThat(captor.value.similarityThreshold).isEqualTo(0.7)
        assertThat(captor.value.hasFilterExpression()).isTrue()
        assertThat(results.single().score).isEqualTo(0.87)
    }

    @Test
    fun `QuestionAnswerAdvisor가 검색 결과를 프롬프트에 주입하고 출처 문서를 반환한다`() {
        `when`(vectorStore.similaritySearch(any(SearchRequest::class.java))).thenReturn(retrieved)

        val response = ragService.ask(AskRequest("남은 연차는 내년에 쓸 수 있나요?"))

        assertThat(response.answer).isEqualTo("연차는 다음 해로 이월되지 않습니다.")
        assertThat(response.sources.map { it.id }).containsExactly("doc-1")
        assertThat(fakeChatModel.lastPrompt!!.contents)
            .contains("남은 연차는 내년에 쓸 수 있나요?")
            .contains("미사용 연차는 다음 해로 이월되지 않습니다.")
            .contains("참고 정보만 근거로 답변하세요")
    }

    private class RecordingChatModel(private val answer: String) : ChatModel {
        var lastPrompt: Prompt? = null

        override fun call(prompt: Prompt): ChatResponse {
            lastPrompt = prompt
            return ChatResponse(listOf(Generation(AssistantMessage(answer))))
        }
    }
}
