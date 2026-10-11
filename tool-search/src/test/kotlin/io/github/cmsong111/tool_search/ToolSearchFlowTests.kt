package io.github.cmsong111.tool_search

import io.github.cmsong111.tool_search.advisor.ToolTraceAdvisor
import io.github.cmsong111.tool_search.service.ToolSearchService
import io.github.cmsong111.tool_search.tools.CommerceTools
import io.github.cmsong111.tool_search.tools.CustomerTools
import io.github.cmsong111.tool_search.tools.UtilityTools
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import io.micrometer.observation.ObservationRegistry
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor
import org.springframework.ai.chat.client.advisor.toolsearch.ToolSearchToolCallingAdvisor
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.ToolResponseMessage
import org.springframework.ai.chat.model.ChatModel
import org.springframework.ai.chat.model.ChatResponse
import org.springframework.ai.chat.model.Generation
import org.springframework.ai.chat.prompt.ChatOptions
import org.springframework.ai.chat.prompt.Prompt
import org.springframework.ai.model.tool.ToolCallingChatOptions
import org.springframework.ai.model.tool.ToolCallingManager
import org.springframework.ai.tool.toolsearch.index.lucene.LuceneToolIndex

/**
 * 실제 Gemini 대신 "도구 호출을 흉내 내는" 가짜 ChatModel로
 * 정적 등록과 동적 도구 검색의 요청 차이를 검증합니다.
 */
class ToolSearchFlowTests {

    private val toolCallingManager = ToolCallingManager.builder().build()

    @Test
    fun `정적 등록은 첫 요청부터 20개 도구 전체를 모델에게 전달한다`() {
        val model = ScriptedChatModel()
        val staticClient = ChatClient.builder(model, ObservationRegistry.NOOP, null, null,
            ToolCallingAdvisor.builder().toolCallingManager(toolCallingManager))
            .defaultAdvisors(ToolTraceAdvisor())
            .build()

        val result = service(staticClient, staticClient).askStatic("운송장 4021-5678-0002 어디쯤이야?")

        assertThat(result.iterations.first().toolsSentToModel).hasSize(20)
        assertThat(result.answer).contains("대전 허브")
    }

    @Test
    fun `동적 검색은 toolSearchTool만 노출한 뒤 검색된 도구만 주입한다`() {
        val model = ScriptedChatModel()
        val advisor = ToolSearchToolCallingAdvisor.builder()
            .toolCallingManager(toolCallingManager)
            .toolIndex(LuceneToolIndex(0.25f))
            .maxResults(3)
            .build()
        val dynamicClient = ChatClient.builder(model)
            .defaultAdvisors(advisor, ToolTraceAdvisor())
            .build()

        val result = service(dynamicClient, dynamicClient).askDynamic("운송장 4021-5678-0002 어디쯤이야?", "session-1")

        val iterations = result.iterations
        // 1회차: 도구 검색 도구 하나만 노출
        assertThat(iterations[0].toolsSentToModel).containsExactly("toolSearchTool")
        // 2회차: 검색된 trackParcel 도구가 추가로 주입되고, 전체 20개보다 훨씬 적은 수만 전달
        assertThat(iterations[1].toolsSentToModel).contains("toolSearchTool", "trackParcel")
        assertThat(iterations[1].toolsSentToModel.size).isLessThanOrEqualTo(4)
        assertThat(result.answer).contains("대전 허브")
    }

    private fun service(staticClient: ChatClient, dynamicClient: ChatClient) =
        ToolSearchService(staticClient, dynamicClient, CommerceTools(), CustomerTools(), UtilityTools())

    /**
     * 노출된 도구 목록에 따라 다음 행동을 결정하는 가짜 모델
     * - toolSearchTool만 보이면 → 도구 검색 호출
     * - trackParcel이 보이고 아직 호출 전이면 → trackParcel 호출
     * - trackParcel 결과를 받았으면 → 최종 답변
     */
    private class ScriptedChatModel : ChatModel {

        override fun call(prompt: Prompt): ChatResponse {
            val visibleTools = (prompt.options as ToolCallingChatOptions).toolCallbacks.orEmpty().map { it.toolDefinition.name() }
            val toolResponses = prompt.instructions.filterIsInstance<ToolResponseMessage>().flatMap { it.responses }

            val trackResult = toolResponses.firstOrNull { it.name() == "trackParcel" }
            if (trackResult != null) {
                return reply(AssistantMessage.builder().content("택배는 현재 ${trackResult.responseData()} 상태입니다.").build())
            }
            if ("trackParcel" in visibleTools) {
                return reply(toolCall("call-2", "trackParcel", """{"trackingNumber":"4021-5678-0002"}"""))
            }
            return reply(toolCall("call-1", "toolSearchTool", """{"query":"택배 운송장 배송 위치 추적"}"""))
        }

        override fun getOptions(): ChatOptions = ToolCallingChatOptions.builder().build()

        private fun toolCall(id: String, name: String, args: String) = AssistantMessage.builder()
            .content("")
            .toolCalls(listOf(AssistantMessage.ToolCall(id, "function", name, args)))
            .build()

        private fun reply(message: AssistantMessage) = ChatResponse(listOf(Generation(message)))
    }
}
