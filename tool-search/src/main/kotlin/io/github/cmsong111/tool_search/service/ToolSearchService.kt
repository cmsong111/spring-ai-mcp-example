package io.github.cmsong111.tool_search.service

import io.github.cmsong111.tool_search.advisor.ToolTrace
import io.github.cmsong111.tool_search.advisor.ToolTraceAdvisor
import io.github.cmsong111.tool_search.dto.ComparisonResult
import io.github.cmsong111.tool_search.dto.ToolSearchResult
import io.github.cmsong111.tool_search.tools.CommerceTools
import io.github.cmsong111.tool_search.tools.CustomerTools
import io.github.cmsong111.tool_search.tools.UtilityTools
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.memory.ChatMemory
import org.springframework.ai.support.ToolCallbacks
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class ToolSearchService(
    @Qualifier("staticChatClient") private val staticChatClient: ChatClient,
    @Qualifier("dynamicChatClient") private val dynamicChatClient: ChatClient,
    commerceTools: CommerceTools,
    customerTools: CustomerTools,
    utilityTools: UtilityTools
) {

    private val allTools: Array<Any> = arrayOf(commerceTools, customerTools, utilityTools)

    /** 등록된 전체 도구 수 (toolSearchTool 제외) */
    val registeredToolCount: Int = ToolCallbacks.from(*allTools).size

    /**
     * 정적 등록: 전체 도구의 JSON Schema를 매 요청마다 모델에게 전달
     */
    fun askStatic(question: String): ToolSearchResult = ask("static", staticChatClient, question, UUID.randomUUID().toString())

    /**
     * 동적 검색: toolSearchTool로 필요한 도구를 찾은 뒤 해당 도구만 주입
     *
     * - ToolSearchToolCallingAdvisor는 세션 ID(기본 키: ChatMemory.CONVERSATION_ID)별로 도구 인덱스를 관리하므로 반드시 전달해야 합니다.
     */
    fun askDynamic(question: String, sessionId: String = UUID.randomUUID().toString()): ToolSearchResult =
        ask("dynamic", dynamicChatClient, question, sessionId)

    fun compare(question: String): ComparisonResult =
        ComparisonResult(question, askStatic(question), askDynamic(question))

    private fun ask(mode: String, chatClient: ChatClient, question: String, sessionId: String): ToolSearchResult {
        val trace = ToolTrace()

        val chatResponse = chatClient.prompt()
            .user(question)
            .tools(*allTools)
            .advisors { spec ->
                spec.param(ChatMemory.CONVERSATION_ID, sessionId)
                spec.param(ToolTraceAdvisor.TRACE_KEY, trace)
            }
            .call()
            .chatResponse()

        val usage = chatResponse?.metadata?.usage
        return ToolSearchResult(
            mode = mode,
            answer = chatResponse?.result?.output?.text ?: "",
            registeredToolCount = registeredToolCount,
            iterations = trace.iterations.toList(),
            totalPromptTokens = usage?.promptTokens ?: 0,
            totalCompletionTokens = usage?.completionTokens ?: 0,
            totalTokens = usage?.totalTokens ?: 0
        )
    }
}
