package io.github.cmsong111.tool_calling.controller

import io.github.cmsong111.tool_calling.dto.ChatRequest
import io.github.cmsong111.tool_calling.dto.OrderStatus
import io.github.cmsong111.tool_calling.service.ToolCallingService
import io.github.cmsong111.tool_calling.tools.OrderTools
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api")
class ToolCallingController(
    private val toolCallingService: ToolCallingService,
    private val orderTools: OrderTools
) {

    /**
     * 도구 호출 대화 API
     * 예시: POST /api/tools/chat { "message": "주문번호 ORD-1002 배송 상태 알려줘" }
     */
    @PostMapping("/tools/chat")
    fun chat(@RequestBody request: ChatRequest): ResponseEntity<Map<String, String>> {
        val answer = toolCallingService.chat(request.message)
        return ResponseEntity.ok(mapOf("answer" to answer))
    }

    /**
     * 비교용: 도구 없이 대화
     * 예시: POST /api/tools/chat/no-tools { "message": "주문번호 ORD-1002 배송 상태 알려줘" }
     */
    @PostMapping("/tools/chat/no-tools")
    fun chatWithoutTools(@RequestBody request: ChatRequest): ResponseEntity<Map<String, String>> {
        val answer = toolCallingService.chatWithoutTools(request.message)
        return ResponseEntity.ok(mapOf("answer" to answer))
    }

    /**
     * 예제 주문 데이터 확인용 API
     * 예시: GET /api/orders
     */
    @GetMapping("/orders")
    fun orders(): Collection<OrderStatus> = orderTools.findAll()
}
