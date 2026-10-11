package io.github.cmsong111.search_grounding.service

import com.google.genai.Client
import com.google.genai.types.Content
import com.google.genai.types.GenerateContentConfig
import com.google.genai.types.GoogleSearch
import com.google.genai.types.Part
import com.google.genai.types.Tool
import io.github.cmsong111.search_grounding.dto.GroundedAnswer
import io.github.cmsong111.search_grounding.dto.SpringAiGroundedAnswer
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

@Service
class SearchGroundingService(
    private val chatClient: ChatClient,
    /** Spring AI Google GenAI 자동 구성이 등록한 Google GenAI SDK 클라이언트 */
    private val genAiClient: Client,
    @Value("\${spring.ai.google.genai.chat.model:gemini-3.5-flash-lite}")
    private val model: String
) {

    /**
     * ① Spring AI ChatClient 방식
     *
     * - `GoogleGenAiChatOptions.googleSearchRetrieval(true)`를 지정하면 요청에 Google Search 도구가 추가됩니다.
     * - Spring AI 2.0.1의 GoogleGenAiChatModel은 응답의 groundingMetadata(출처 URL, 검색 쿼리)를 ChatResponse로 매핑하지 않습니다.
     * - 대신 `includeServerSideToolInvocations(true)`를 지정하면 서버 측 도구 호출 내역이 AssistantMessage 메타데이터("serverSideToolInvocations")로 노출됩니다. (Gemini Developer API 전용)
     */
    fun askWithChatClient(question: String, includeToolInvocations: Boolean): SpringAiGroundedAnswer {
        val options = GoogleGenAiChatOptions.builder()
            .googleSearchRetrieval(true)
            .includeServerSideToolInvocations(includeToolInvocations)

        val chatResponse = chatClient.prompt()
            .user(question)
            .options(options)
            .call()
            .chatResponse()

        val generations = chatResponse?.results.orEmpty()
        val answer = generations.joinToString("") { it.output.text ?: "" }

        @Suppress("UNCHECKED_CAST")
        val invocations = generations
            .flatMap { (it.output.metadata["serverSideToolInvocations"] as? List<Map<String, Any?>>).orEmpty() }
            .distinct()

        return SpringAiGroundedAnswer(answer, invocations)
    }

    /**
     * ② Google GenAI SDK 직접 호출 방식 (출처 메타데이터 추출)
     *
     * - 출처 웹사이트 제목/URL, 실행된 검색 쿼리, 문장별 인용 정보(groundingSupports)가 필요할 때 사용합니다.
     * - strict=true이면 출처가 하나도 연결되지 않은 답변은 "근거 없는 답변"으로 간주하고 안내 문구로 대체합니다.
     */
    fun askWithGrounding(question: String, strict: Boolean): GroundedAnswer {
        val config = GenerateContentConfig.builder()
            .systemInstruction(Content.fromParts(Part.fromText(SYSTEM_INSTRUCTION)))
            .tools(Tool.builder().googleSearch(GoogleSearch.builder().build()).build())
            .build()

        val response = genAiClient.models.generateContent(model, question, config)
        val groundedAnswer = GroundingMetadataMapper.toGroundedAnswer(response)

        return applyGroundingPolicy(groundedAnswer, strict)
    }

    companion object {
        private const val SYSTEM_INSTRUCTION = "당신은 최신 정보를 정확하게 전달하는 AI 어시스턴트입니다. 반드시 Google 검색 결과를 근거로 한국어로 답변하세요."

        const val UNGROUNDED_MESSAGE = "검색 출처를 확인할 수 없어 답변을 제공하지 않습니다. 질문을 더 구체적으로 작성해 주세요."

        /**
         * 환각(Hallucination) 방지 정책: 출처가 없는 답변을 걸러냅니다.
         */
        fun applyGroundingPolicy(answer: GroundedAnswer, strict: Boolean): GroundedAnswer {
            if (!strict || answer.grounded) return answer
            return answer.copy(answer = UNGROUNDED_MESSAGE)
        }
    }
}
