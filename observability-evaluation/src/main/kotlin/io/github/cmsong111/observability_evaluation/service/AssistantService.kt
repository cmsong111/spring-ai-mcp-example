package io.github.cmsong111.observability_evaluation.service

import io.github.cmsong111.observability_evaluation.dto.RagAnswer
import io.github.cmsong111.observability_evaluation.knowledge.KnowledgeBase
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.document.Document
import org.springframework.stereotype.Service

@Service
class AssistantService(
    private val chatClient: ChatClient,
    private val knowledgeBase: KnowledgeBase
) {

    /**
     * 지식 베이스에서 문서를 검색한 뒤, 문맥(Context)으로 주입하여 답변을 생성합니다.
     * 검색(retrieve) → 프롬프트 합성 → 모델 호출 각 단계는 Zipkin 트레이스의 스팬으로 확인할 수 있습니다.
     */
    fun ask(question: String): Pair<RagAnswer, List<Document>> {
        val documents = knowledgeBase.search(question)
        val context = documents.joinToString("\n\n") { "[${it.id}] ${it.text}" }
            .ifBlank { "(관련 문서 없음)" }

        val answer = chatClient.prompt()
            .user { spec ->
                spec.text("Context:\n{context}\n\n질문: {question}")
                    .param("context", context)
                    .param("question", question)
            }
            .call()
            .content() ?: ""

        return RagAnswer(question, answer, documents.map { it.id }) to documents
    }
}
