package io.github.cmsong111.structured_output

import io.github.cmsong111.structured_output.dto.ReadingLevel
import io.github.cmsong111.structured_output.service.StructuredOutputService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.GoogleGenAiChatOptions

/**
 * 프롬프트 기반 방식과 Provider-Native 방식이 Gemini에 보내는 요청이 어떻게 다른지 검증합니다.
 */
class StructuredOutputServiceTests {

    private val curationJson = """
        {"theme": "테스트", "targetLevel": "BEGINNER", "curatorComment": "좋습니다",
         "books": [{"title": "Refactoring", "author": "Martin Fowler", "publishedYear": 1999,
                    "level": "INTERMEDIATE", "category": "PROGRAMMING", "keyTakeaways": ["a", "b", "c"]}]}
    """.trimIndent()

    @Test
    fun `프롬프트 기반 방식은 사용자 메시지에 포맷 지시문을 덧붙인다`() {
        val chatModel = FakeChatModel(curationJson)
        val service = StructuredOutputService(ChatClient.create(chatModel))

        val result = service.curate("테스트")

        assertThat(result?.targetLevel).isEqualTo(ReadingLevel.BEGINNER)
        val prompt = chatModel.prompts.single()
        assertThat(prompt.userMessage.text).contains("JSON Schema")
        assertThat((prompt.options as GoogleGenAiChatOptions).responseSchema).isNull()
    }

    @Test
    fun `네이티브 방식은 포맷 지시문 대신 Gemini responseSchema 옵션을 설정한다`() {
        val chatModel = FakeChatModel(curationJson)
        val service = StructuredOutputService(ChatClient.create(chatModel))

        val result = service.curateNative("테스트")

        assertThat(result?.books?.single()?.title).isEqualTo("Refactoring")
        val prompt = chatModel.prompts.single()
        val options = prompt.options as GoogleGenAiChatOptions
        assertThat(prompt.userMessage.text).doesNotContain("JSON Schema")
        assertThat(options.responseMimeType).isEqualTo("application/json")
        assertThat(options.responseSchema).contains("targetLevel")
    }

    @Test
    fun `Gemini 옵션 직접 지정 방식도 responseSchema를 전달한다`() {
        val chatModel = FakeChatModel(curationJson)
        val service = StructuredOutputService(ChatClient.create(chatModel))

        val result = service.curateWithGeminiOptions("테스트")

        assertThat(result?.curatorComment).isEqualTo("좋습니다")
        val options = chatModel.prompts.single().options as GoogleGenAiChatOptions
        assertThat(options.responseMimeType).isEqualTo("application/json")
        assertThat(options.responseSchema).contains("curatorComment")
    }

    @Test
    fun `제네릭 리스트 응답을 매핑한다`() {
        val chatModel = FakeChatModel(
            """[{"title": "Refactoring", "author": "Martin Fowler", "publishedYear": 1999,
                 "level": "INTERMEDIATE", "category": "PROGRAMMING", "keyTakeaways": ["a"]}]"""
        )
        val service = StructuredOutputService(ChatClient.create(chatModel))

        val books = service.recommendBooks("리팩터링", 1)

        assertThat(books).hasSize(1)
        assertThat(books[0].author).isEqualTo("Martin Fowler")
    }
}
