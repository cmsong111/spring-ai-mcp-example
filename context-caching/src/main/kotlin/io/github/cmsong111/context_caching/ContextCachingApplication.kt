package io.github.cmsong111.context_caching

import com.google.genai.Client
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.google.genai.cache.GoogleGenAiCachedContentService
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.context.annotation.Bean

@SpringBootApplication
class ContextCachingApplication {

    /**
     * 캐시를 사용하는 요청에는 system instruction을 함께 보낼 수 없습니다.
     * (Gemini API 제약: system instruction은 캐시 생성 시점에 캐시 안에 포함시켜야 합니다.)
     * 따라서 이 예제의 ChatClient에는 defaultSystem을 지정하지 않습니다.
     */
    @Bean
    fun chatClient(builder: ChatClient.Builder): ChatClient {
        return builder.build()
    }

    /**
     * 캐시 생성·조회·갱신·삭제를 담당하는 Spring AI 캐시 서비스
     *
     * 자동 구성도 이 빈을 등록하지만, 조건부(CachedContentServiceCondition) 등록이라
     * 명시적으로 GenAI Client로부터 생성해 두면 항상 주입받을 수 있습니다.
     */
    @Bean
    fun cachedContentService(genAiClient: Client): GoogleGenAiCachedContentService {
        return GoogleGenAiCachedContentService(genAiClient)
    }
}

fun main(args: Array<String>) {
    runApplication<ContextCachingApplication>(*args)
}
