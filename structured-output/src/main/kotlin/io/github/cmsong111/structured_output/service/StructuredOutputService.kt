package io.github.cmsong111.structured_output.service

import io.github.cmsong111.structured_output.converter.GeminiBeanOutputConverter
import io.github.cmsong111.structured_output.dto.BookRecommendation
import io.github.cmsong111.structured_output.dto.CuratedBook
import io.github.cmsong111.structured_output.dto.OutputSchemaResponse
import io.github.cmsong111.structured_output.dto.ReadingCuration
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.converter.BeanOutputConverter
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service

@Service
class StructuredOutputService(
    private val chatClient: ChatClient
) {

    /**
     * BeanOutputConverter의 동작 원리 확인
     * DTO 클래스를 분석해 만든 포맷 지시문과 JSON Schema를 그대로 반환합니다.
     */
    fun describeSchema(): OutputSchemaResponse {
        val converter = BeanOutputConverter(ReadingCuration::class.java)
        return OutputSchemaResponse(
            format = converter.format,
            jsonSchema = converter.jsonSchema
        )
    }

    /**
     * 평면 DTO 매핑 (프롬프트 기반 기본 방식)
     * `.entity()`가 내부적으로 BeanOutputConverter를 만들어 포맷 지시문을 사용자 메시지에 덧붙입니다.
     */
    fun recommendBook(topic: String): BookRecommendation? {
        return chatClient.prompt()
            .user("다음 주제에 어울리는 도서 1권을 추천해주세요: '$topic'")
            .call()
            .entity(BookRecommendation::class.java)
    }

    /**
     * 중첩 객체 + Enum DTO 매핑 (프롬프트 기반 기본 방식)
     */
    fun curate(theme: String): ReadingCuration? {
        return chatClient.prompt()
            .user("'$theme' 주제로 읽는 순서를 고려한 도서 3권 큐레이션을 만들어주세요.")
            .call()
            .entity(ReadingCuration::class.java)
    }

    /**
     * 중첩 객체 + Enum DTO 매핑 (Provider-Native 방식)
     *
     * `useProviderStructuredOutput()`을 켜면 포맷 지시문을 프롬프트에 붙이는 대신
     * JSON Schema를 `GoogleGenAiChatOptions.outputSchema`로 전달합니다.
     * 결과적으로 Gemini 요청에 `responseMimeType=application/json`과 `responseJsonSchema`가 설정되어
     * 모델 디코딩 단계에서 스키마가 강제됩니다.
     *
     * 주의: `.entity(ReadingCuration::class.java)`가 내부에서 만드는 기본 BeanOutputConverter는
     * 재사용 타입을 `$ref`로 표현하는데, Spring AI 2.0.1은 Gemini로 변환할 때 `$ref`를 버립니다.
     * 그래서 `$ref`를 펼친 스키마를 반환하는 [GeminiBeanOutputConverter]를 직접 넘깁니다.
     */
    fun curateNative(theme: String): ReadingCuration? {
        return chatClient.prompt()
            .user("'$theme' 주제로 읽는 순서를 고려한 도서 3권 큐레이션을 만들어주세요.")
            .call()
            .entity(GeminiBeanOutputConverter(ReadingCuration::class.java)) { spec -> spec.useProviderStructuredOutput() }
    }

    /**
     * Gemini 옵션을 직접 지정하는 방식
     *
     * Spring AI의 자동 처리 없이 BeanOutputConverter로 스키마를 만들고,
     * `responseMimeType`/`responseSchema`를 명시적으로 넣은 뒤 응답 문자열을 직접 변환합니다.
     */
    fun curateWithGeminiOptions(theme: String): ReadingCuration? {
        val converter = GeminiBeanOutputConverter(ReadingCuration::class.java)

        val content = chatClient.prompt()
            .user("'$theme' 주제로 읽는 순서를 고려한 도서 3권 큐레이션을 만들어주세요.")
            .options(
                GoogleGenAiChatOptions.builder()
                    .responseMimeType("application/json")
                    .responseSchema(converter.jsonSchema)
            )
            .call()
            .content() ?: return null

        return converter.convert(content)
    }

    /**
     * 제네릭 컬렉션 매핑
     * `List<CuratedBook>`처럼 타입 소거되는 제네릭은 ParameterizedTypeReference로 타입 정보를 전달합니다.
     */
    fun recommendBooks(topic: String, count: Int): List<CuratedBook> {
        return chatClient.prompt()
            .user("'$topic' 주제의 도서 ${count}권을 추천해주세요.")
            .call()
            .entity(object : ParameterizedTypeReference<List<CuratedBook>>() {})
            ?: emptyList()
    }
}
