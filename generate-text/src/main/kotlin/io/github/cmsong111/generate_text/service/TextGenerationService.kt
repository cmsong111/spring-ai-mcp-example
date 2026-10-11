package io.github.cmsong111.generate_text.service

import io.github.cmsong111.generate_text.config.ModelProperties
import io.github.cmsong111.generate_text.dto.BookRecommendation
import io.github.cmsong111.generate_text.dto.ModelGenerationResponse
import io.github.cmsong111.generate_text.dto.ModelTier
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.google.genai.common.GoogleGenAiThinkingLevel
import org.springframework.stereotype.Service

@Service
class TextGenerationService(
    private val chatClient: ChatClient,
    private val modelProperties: ModelProperties
) {

    /**
     * 단순 텍스트 생성 (User 프롬프트 단독)
     */
    fun generateSimple(prompt: String): String {
        return chatClient.prompt()
            .user(prompt)
            .call()
            .content() ?: ""
    }

    /**
     * 시스템 프롬프트(페르소나 지정)와 사용자 입력을 함께 사용하는 생성
     */
    fun generateWithSystem(systemPrompt: String, userPrompt: String): String {
        return chatClient.prompt()
            .system(systemPrompt)
            .user(userPrompt)
            .call()
            .content() ?: ""
    }

    /**
     * 요청 단위 모델 스위칭
     *
     * `.options()`로 전달한 옵션은 ChatClient의 defaultOptions와 병합되며, 같은 항목은 요청 옵션이 우선합니다.
     * - FAST: 경량 모델로 빠르게 응답
     * - REASONING: 추론 모델 + Thinking Level HIGH로 복합 추론
     */
    fun generateWithModel(tier: ModelTier, prompt: String): ModelGenerationResponse {
        val options = when (tier) {
            ModelTier.FAST -> GoogleGenAiChatOptions.builder()
                .model(modelProperties.fast)

            ModelTier.REASONING -> GoogleGenAiChatOptions.builder()
                .model(modelProperties.reasoning)
                .thinkingLevel(GoogleGenAiThinkingLevel.HIGH)
        }

        val startedAt = System.currentTimeMillis()
        val chatResponse = chatClient.prompt()
            .user(prompt)
            .options(options)
            .call()
            .chatResponse()

        return ModelGenerationResponse(
            tier = tier,
            model = chatResponse?.metadata?.model?.takeIf { it.isNotBlank() } ?: options.build().model,
            result = chatResponse?.result?.output?.text ?: "",
            elapsedMillis = System.currentTimeMillis() - startedAt
        )
    }

    /**
     * 구조화된 출력 (Structured Output) 반환 예제
     * LLM의 응답을 Kotlin 객체(DTO)로 직접 파싱
     */
    fun recommendBook(topic: String): BookRecommendation? {
        return chatClient.prompt()
            .system("당신은 전문 북 큐레이터입니다. 추천 도서 정보를 지정된 JSON 형식에 맞추어 제공하세요.")
            .user("다음 주제나 관심사에 어울리는 최고의 도서 1권을 추천해주세요: '$topic'")
            .call()
            .entity(BookRecommendation::class.java)
    }
}
