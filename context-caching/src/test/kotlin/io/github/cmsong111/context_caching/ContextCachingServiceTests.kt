package io.github.cmsong111.context_caching

import com.google.genai.types.GenerateContentResponseUsageMetadata
import io.github.cmsong111.context_caching.dto.CacheCreateRequest
import io.github.cmsong111.context_caching.service.ContextCachingService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.metadata.ChatResponseMetadata
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.google.genai.cache.CachedContentRequest
import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContent
import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContentService
import org.springframework.ai.google.genai.metadata.GoogleGenAiUsage
import java.time.Duration

/**
 * API 키 없이 실행되는 단위 테스트
 * - ChatModel / GoogleGenAiCachedContentService를 Mock으로 대체합니다.
 */
class ContextCachingServiceTests {

    private val chatModel: ChatModel = mock(ChatModel::class.java)
    private val cachedContentService: GoogleGenAiCachedContentService = mock(GoogleGenAiCachedContentService::class.java)
    private val service = ContextCachingService(
        chatClient = ChatClient.builder(chatModel).build(),
        cachedContentService = cachedContentService,
        model = "gemini-3.5-flash-lite"
    )

    @Test
    fun `캐시 질의 시 cachedContentName 옵션이 전달되고 캐시 토큰 수가 반환된다`() {
        val usageMetadata = GenerateContentResponseUsageMetadata.builder()
            .promptTokenCount(5_010)
            .candidatesTokenCount(120)
            .totalTokenCount(5_130)
            .cachedContentTokenCount(5_000)
            .build()
        val response = ChatResponse.builder()
            .generations(listOf(Generation(AssistantMessage("캐시된 문서 기반 답변"))))
            .metadata(ChatResponseMetadata.builder().usage(GoogleGenAiUsage.from(usageMetadata)).build())
            .build()
        `when`(chatModel.options).thenReturn(GoogleGenAiChatOptions.builder().model("gemini-3.5-flash-lite").build())
        `when`(chatModel.call(any(Prompt::class.java))).thenReturn(response)

        val answer = service.askWithCache("cachedContents/abc123", "요약해줘")

        val captor = ArgumentCaptor.forClass(Prompt::class.java)
        verify(chatModel).call(captor.capture())
        val options = captor.value.options as GoogleGenAiChatOptions
        assertThat(options.cachedContentName).isEqualTo("cachedContents/abc123")
        assertThat(options.useCachedContent).isTrue()

        assertThat(answer.answer).isEqualTo("캐시된 문서 기반 답변")
        assertThat(answer.usage.cachedContentTokenCount).isEqualTo(5_000)
        assertThat(answer.usage.promptTokens).isEqualTo(5_010)
    }

    @Test
    fun `캐시 생성 요청이 모델·TTL·시스템 지시문과 함께 전달된다`() {
        `when`(cachedContentService.create(any(CachedContentRequest::class.java))).thenReturn(
            GoogleGenAiCachedContent.builder()
                .name("cachedContents/abc123")
                .model("models/gemini-3.5-flash-lite")
                .displayName("manual")
                .build()
        )

        val info = service.createCache(
            CacheCreateRequest(
                displayName = "manual",
                content = "대용량 문서 본문",
                systemInstruction = "당신은 사내 매뉴얼 전문가입니다.",
                ttlMinutes = 30
            )
        )

        val captor = ArgumentCaptor.forClass(CachedContentRequest::class.java)
        verify(cachedContentService).create(captor.capture())
        assertThat(captor.value.model).isEqualTo("gemini-3.5-flash-lite")
        assertThat(captor.value.ttl).isEqualTo(Duration.ofMinutes(30))
        assertThat(captor.value.systemInstruction).isNotNull
        assertThat(info.name).isEqualTo("cachedContents/abc123")
    }
}
