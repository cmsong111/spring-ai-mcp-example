package io.github.cmsong111.context_caching.service

import io.github.cmsong111.context_caching.dto.AnswerResponse
import io.github.cmsong111.context_caching.dto.CacheCreateRequest
import io.github.cmsong111.context_caching.dto.CacheInfo
import io.github.cmsong111.context_caching.dto.TokenUsage
import com.google.genai.types.Content
import com.google.genai.types.Part
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.metadata.Usage
import org.springframework.ai.google.genai.GoogleGenAiChatOptions
import org.springframework.ai.google.genai.cache.CachedContentRequest
import org.springframework.ai.google.genai.cache.CachedContentUpdateRequest
import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContentService
import org.springframework.ai.google.genai.metadata.GoogleGenAiUsage
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Duration

@Service
class ContextCachingService(
    private val chatClient: ChatClient,
    private val cachedContentService: GoogleGenAiCachedContentService,
    @Value("\${spring.ai.google.genai.chat.model}") private val model: String
) {

    /**
     * 대용량 문서를 Gemini 서버 측 캐시(cachedContents)로 업로드합니다.
     * 캐시는 생성 시 지정한 모델에서만 사용할 수 있습니다.
     *
     * 주의: Spring AI 2.0.1의 `CachedContentRequest.Builder.addTextContent()`는 role 없이 Content를 만들어
     * Gemini가 `400 Cached content is required to have content.role set.`으로 거부합니다.
     * 그래서 role을 "user"로 지정한 Content를 직접 만들어 전달합니다.
     */
    fun createCache(request: CacheCreateRequest): CacheInfo {
        val document = Content.builder()
            .role("user")
            .parts(Part.fromText(request.content))
            .build()

        val builder = CachedContentRequest.builder()
            .model(model)
            .displayName(request.displayName)
            .contents(listOf(document))
            .ttl(Duration.ofMinutes(request.ttlMinutes))

        request.systemInstruction?.let { builder.systemInstruction(it) }

        val cachedContent = cachedContentService.create(builder.build())
            ?: throw IllegalStateException("캐시 생성 결과가 비어 있습니다.")
        return CacheInfo.from(cachedContent)
    }

    /**
     * 캐시 이름(cachedContents/xxx)을 지정하여 질의합니다.
     * 문서 본문은 다시 전송하지 않고 질문만 전송합니다.
     */
    fun askWithCache(cacheName: String, question: String): AnswerResponse {
        val options = GoogleGenAiChatOptions.builder()
            .cachedContentName(cacheName)
            .useCachedContent(true)
            .includeExtendedUsageMetadata(true)

        return timed {
            chatClient.prompt()
                .user(question)
                .options(options)
                .call()
                .chatResponse()
        }
    }

    /**
     * 비교용: 캐시 없이 문서 전체를 매 요청마다 프롬프트에 담아 전송합니다.
     */
    fun askWithoutCache(content: String, question: String): AnswerResponse {
        val options = GoogleGenAiChatOptions.builder()
            .includeExtendedUsageMetadata(true)

        return timed {
            chatClient.prompt()
                .user { spec ->
                    spec.text("다음 문서를 참고하여 질문에 답하세요.\n\n[문서]\n{content}\n\n[질문]\n{question}")
                        .param("content", content)
                        .param("question", question)
                }
                .options(options)
                .call()
                .chatResponse()
        }
    }

    fun listCaches(): List<CacheInfo> {
        return cachedContentService.listAll().map { CacheInfo.from(it) }
    }

    fun getCache(cacheName: String): CacheInfo? {
        return cachedContentService.get(cacheName)?.let { CacheInfo.from(it) }
    }

    /**
     * 캐시 TTL을 갱신합니다. (자주 조회되는 문서의 캐시 수명 연장)
     */
    fun updateTtl(cacheName: String, ttlMinutes: Long): CacheInfo? {
        val request = CachedContentUpdateRequest.builder()
            .ttl(Duration.ofMinutes(ttlMinutes))
            .build()
        return cachedContentService.update(cacheName, request)?.let { CacheInfo.from(it) }
    }

    /**
     * 원본 문서가 수정되었을 때 기존 캐시를 무효화(삭제)합니다.
     */
    fun deleteCache(cacheName: String): Boolean {
        return cachedContentService.delete(cacheName)
    }

    /**
     * 문서가 변경되었을 때: 기존 캐시 삭제 후 새 내용으로 재생성
     */
    fun refreshCache(cacheName: String, request: CacheCreateRequest): CacheInfo {
        cachedContentService.delete(cacheName)
        return createCache(request)
    }

    private fun timed(call: () -> org.springframework.ai.chat.model.ChatResponse?): AnswerResponse {
        val start = System.currentTimeMillis()
        val response = call()
        val elapsed = System.currentTimeMillis() - start

        val answer = response?.result?.output?.text ?: ""
        val usage = response?.metadata?.usage
        return AnswerResponse(answer = answer, usage = toTokenUsage(usage), elapsedMillis = elapsed)
    }

    private fun toTokenUsage(usage: Usage?): TokenUsage {
        return TokenUsage(
            promptTokens = usage?.promptTokens,
            completionTokens = usage?.completionTokens,
            totalTokens = usage?.totalTokens,
            cachedContentTokenCount = (usage as? GoogleGenAiUsage)?.cachedContentTokenCount
        )
    }
}
