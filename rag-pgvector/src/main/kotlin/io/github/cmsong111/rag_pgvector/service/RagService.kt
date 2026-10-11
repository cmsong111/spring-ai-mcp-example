package io.github.cmsong111.rag_pgvector.service

import io.github.cmsong111.rag_pgvector.dto.AskRequest
import io.github.cmsong111.rag_pgvector.dto.AskResponse
import io.github.cmsong111.rag_pgvector.dto.DocumentRequest
import io.github.cmsong111.rag_pgvector.dto.SearchResult
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor
import org.springframework.ai.chat.prompt.PromptTemplate
import org.springframework.ai.document.Document
import org.springframework.ai.vectorstore.SearchRequest
import org.springframework.ai.vectorstore.VectorStore
import org.springframework.stereotype.Service

@Service
class RagService(
    private val chatClient: ChatClient,
    private val vectorStore: VectorStore,
) {

    /**
     * 문서를 임베딩(gemini-embedding-001, 768차원)하여 pgvector의 vector_store 테이블에 저장합니다.
     */
    fun addDocuments(requests: List<DocumentRequest>): List<String> {
        val documents = requests.map { Document(it.text, it.metadata) }
        vectorStore.add(documents)
        return documents.map { it.id }
    }

    /**
     * 질문과 코사인 유사도가 높은 청크를 검색합니다. (LLM 호출 없음, 임베딩 1회)
     */
    fun search(request: AskRequest): List<SearchResult> {
        return vectorStore.similaritySearch(request.toSearchRequest())
            .map { it.toResult() }
    }

    /**
     * QuestionAnswerAdvisor가 검색된 청크를 프롬프트에 자동 주입하고, 응답과 함께 출처 문서를 반환합니다.
     */
    fun ask(request: AskRequest): AskResponse {
        val qaAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
            .searchRequest(request.toSearchRequest())
            .promptTemplate(PROMPT_TEMPLATE)
            .build()

        val chatResponse = chatClient.prompt()
            .user(request.question)
            .advisors(qaAdvisor)
            .call()
            .chatResponse()

        val answer = chatResponse?.result?.output?.text.orEmpty()
        val sources = chatResponse?.metadata
            ?.get<List<Document>>(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS)
            .orEmpty()
            .map { it.toResult() }

        return AskResponse(answer = answer, sources = sources)
    }

    /**
     * 메타데이터 필터 표현식에 해당하는 문서를 삭제합니다. (예: "file_name == 'handbook-2024.pdf'")
     */
    fun deleteByFilter(filterExpression: String) {
        vectorStore.delete(filterExpression)
    }

    private fun AskRequest.toSearchRequest(): SearchRequest {
        val builder = SearchRequest.builder()
            .query(question)
            .topK(topK)
            .similarityThreshold(similarityThreshold)
        if (!filterExpression.isNullOrBlank()) {
            builder.filterExpression(filterExpression)
        }
        return builder.build()
    }

    private fun Document.toResult() = SearchResult(
        id = id,
        score = score,
        text = text.orEmpty(),
        metadata = metadata,
    )

    companion object {
        /**
         * QuestionAnswerAdvisor용 한국어 프롬프트 템플릿.
         * {query}와 {question_answer_context} 플레이스홀더는 반드시 포함해야 합니다.
         */
        private val PROMPT_TEMPLATE = PromptTemplate(
            """
            {query}

            아래 구분선 사이에 사내 문서에서 검색된 참고 정보가 있습니다.
            ---------------------
            {question_answer_context}
            ---------------------

            사전 지식이 아닌 참고 정보만 근거로 답변하세요.
            참고 정보에 답이 없으면 "제공된 문서에서 해당 내용을 찾을 수 없습니다."라고 답변하세요.
            """.trimIndent()
        )
    }
}
