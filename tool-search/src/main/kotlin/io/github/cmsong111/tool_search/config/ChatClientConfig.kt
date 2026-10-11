package io.github.cmsong111.tool_search.config

import io.github.cmsong111.tool_search.advisor.ToolTraceAdvisor
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.toolsearch.ToolSearchToolCallingAdvisor
import org.springframework.ai.model.tool.ToolCallingManager
import org.springframework.ai.tool.toolsearch.ToolIndex
import org.springframework.ai.tool.toolsearch.eviction.CompositeEvictionStrategy
import org.springframework.ai.tool.toolsearch.eviction.LruEvictionStrategy
import org.springframework.ai.tool.toolsearch.eviction.TtlEvictionStrategy
import org.springframework.ai.tool.toolsearch.index.lucene.LuceneToolIndex
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
class ChatClientConfig {

    private val systemPrompt = """
        당신은 쇼핑몰 통합 고객 지원 AI 어시스턴트입니다.
        실시간 정보가 필요한 질문은 반드시 도구를 사용해 확인한 뒤 한국어로 답변하세요.
    """.trimIndent()

    /**
     * 도구 설명을 Lucene 키워드 인덱스로 색인합니다.
     *
     * - RegexToolIndex: 의존성 없는 정규식/키워드 매칭
     * - LuceneToolIndex: BM25 기반 키워드 검색 (이 예제의 선택)
     * - VectorToolIndex: VectorStore + 임베딩 기반 의미 검색
     */
    @Bean
    fun toolIndex(): ToolIndex = LuceneToolIndex(0.25f)

    /**
     * 정적 도구 등록 ChatClient
     *
     * - 기본 ToolCallingAdvisor가 자동 등록되며, 요청에 바인딩한 모든 도구의 JSON Schema가 매 요청마다 Gemini에게 전달됩니다.
     */
    @Bean
    fun staticChatClient(builder: ChatClient.Builder): ChatClient {
        return builder
            .defaultSystem(systemPrompt)
            .defaultAdvisors(ToolTraceAdvisor())
            .build()
    }

    /**
     * 동적 도구 검색 ChatClient
     *
     * - ToolSearchToolCallingAdvisor가 기본 ToolCallingAdvisor를 대체합니다. (ToolAdvisor는 체인에 하나만 허용)
     * - 처음에는 `toolSearchTool` 하나만 모델에게 노출하고, 모델이 검색한 도구만 다음 반복(iteration)에 주입합니다.
     */
    @Bean
    fun dynamicChatClient(
        builder: ChatClient.Builder,
        toolCallingManager: ToolCallingManager,
        toolIndex: ToolIndex
    ): ChatClient {
        val toolSearchAdvisor = ToolSearchToolCallingAdvisor.builder()
            .toolCallingManager(toolCallingManager)
            .toolIndex(toolIndex)
            // 한 번의 도구 검색에서 돌려줄 최대 도구 수
            .maxResults(3)
            // 세션별 도구 인덱스 정리 정책: 최대 500 세션 + 30분 미사용 시 정리
            .evictionStrategy(CompositeEvictionStrategy(LruEvictionStrategy(500), TtlEvictionStrategy(Duration.ofMinutes(30))))
            .build()

        return builder
            .defaultSystem(systemPrompt)
            .defaultAdvisors(toolSearchAdvisor, ToolTraceAdvisor())
            .build()
    }
}
