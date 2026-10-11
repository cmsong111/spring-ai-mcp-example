# Spring AI MCP Server Example (WebMVC) (`mcp-server-webmvc`)

Spring MVC 위에서 동작하는 **원격 MCP(Model Context Protocol) 서버** 예제입니다.
`@McpTool`, `@McpResource` 어노테이션만으로 쇼핑몰 주문 조회/취소 기능을 AI 에이전트(Claude Desktop, Cursor, Claude Code, Spring AI MCP Client 등)에 노출합니다.

> 📝 대응 블로그 포스트: **13편 - Spring Boot 애플리케이션의 MCP Server(STDIO/SSE) 구축 및 엔드포인트 노출**
> (로컬 프로세스 방식은 [`mcp-server-stdio`](../mcp-server-stdio), 이 서버에 연결하는 클라이언트는 [`mcp-client`](../mcp-client) 참고)

## 📌 주요 특징

- **`spring-ai-starter-mcp-server-webmvc`**: 내장 Tomcat 위에 MCP 엔드포인트를 자동 구성
- **Streamable HTTP 전송 (기본값)**: 단일 엔드포인트 `POST/GET /mcp`로 요청·응답·서버 알림을 모두 처리 (MCP 2025-03-26 스펙 이후 표준)
- **레거시 HTTP+SSE 전송**: `sse` 프로파일로 `GET /sse` + `POST /mcp/message` 방식도 실행 가능
- **어노테이션 기반 노출**: `@McpTool`/`@McpToolParam`(도구), `@McpResource`(URI 템플릿 리소스) — 어노테이션 스캐너가 자동 등록
- **도구 힌트(annotations)**: `readOnlyHint`, `destructiveHint`로 클라이언트가 위험한 도구를 구분할 수 있도록 메타데이터 제공

## 🧰 노출되는 MCP 기능

| 종류 | 이름 | 설명 |
| :--- | :--- | :--- |
| Tool | `get_order_status` | 주문번호로 주문 상세와 배송 상태 조회 (read-only) |
| Tool | `list_orders_by_customer` | 고객 이름으로 주문 목록 조회 (read-only) |
| Tool | `cancel_order` | 결제 완료/상품 준비 중 주문 취소 (destructive) |
| Resource Template | `order://{orderId}` | 주문 상세 텍스트 |
| Resource | `order-status://codes` | 주문 상태 코드 목록 |

예제 데이터: `ORD-1001`~`ORD-1004` (주문자: 김남주, 이영희, 박철수)

---

## 🚀 실행 방법

### 1. 애플리케이션 실행
```bash
./gradlew :mcp-server-webmvc:bootRun
# MCP 엔드포인트: http://localhost:8092/mcp
```

레거시 SSE 방식으로 실행하려면:
```bash
./gradlew :mcp-server-webmvc:bootRun --args='--spring.profiles.active=sse'
# SSE 엔드포인트: http://localhost:8092/sse
```

### 2. MCP Inspector로 확인
```bash
npx @modelcontextprotocol/inspector
# Transport Type: Streamable HTTP, URL: http://localhost:8092/mcp
```

### 3. curl로 프로토콜 직접 호출
```bash
# initialize — 응답 헤더의 Mcp-Session-Id 값을 이후 요청에 사용합니다.
curl -i -X POST http://localhost:8092/mcp \
  -H "Content-Type: application/json" \
  -H "Accept: application/json, text/event-stream" \
  -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"curl","version":"1.0"}}}'

# 초기화 완료 알림
curl -X POST http://localhost:8092/mcp \
  -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" \
  -H "Mcp-Session-Id: <세션ID>" \
  -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'

# 도구 호출
curl -X POST http://localhost:8092/mcp \
  -H "Content-Type: application/json" -H "Accept: application/json, text/event-stream" \
  -H "Mcp-Session-Id: <세션ID>" \
  -d '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"get_order_status","arguments":{"orderId":"ORD-1002"}}}'
```

---

## 🔌 AI 클라이언트 연결 설정

### Claude Code
```bash
claude mcp add --transport http order-server http://localhost:8092/mcp
```

### Cursor (`~/.cursor/mcp.json`)
```json
{
  "mcpServers": {
    "order-server": {
      "url": "http://localhost:8092/mcp"
    }
  }
}
```

### Claude Desktop (`claude_desktop_config.json`)
Claude Desktop의 설정 파일은 STDIO 서버만 직접 실행하므로, `mcp-remote` 프록시로 원격 서버에 연결합니다.
(공개 HTTPS 주소로 배포했다면 **설정 → 커넥터 → 사용자 지정 커넥터 추가**에 URL을 등록하는 방법도 있습니다.)
```json
{
  "mcpServers": {
    "order-server": {
      "command": "npx",
      "args": ["-y", "mcp-remote", "http://localhost:8092/mcp"]
    }
  }
}
```

---

## 💡 핵심 코드

```kotlin
@Component
class OrderTools(
    private val orderRepository: OrderRepository
) {

    @McpTool(
        name = "get_order_status",
        description = "주문번호로 주문 상세와 현재 배송 상태를 조회합니다.",
        annotations = McpTool.McpAnnotations(readOnlyHint = true)
    )
    fun getOrderStatus(
        @McpToolParam(description = "조회할 주문번호 (예: ORD-1002)", required = true) orderId: String
    ): Order {
        return orderRepository.findById(orderId)
            ?: throw IllegalArgumentException("주문번호 '$orderId'에 해당하는 주문이 없습니다.")
    }
}
```

도구 메서드에서 던진 예외는 서버 오류가 아니라 `isError: true`인 도구 결과로 변환되어 클라이언트(LLM)에게 전달됩니다.

```yaml
spring:
  ai:
    mcp:
      server:
        name: order-server
        type: sync
        protocol: streamable     # streamable(기본값) | sse | stateless
        streamable-http:
          mcp-endpoint: /mcp
```

## 🧪 테스트

`McpServerWebmvcApplicationTests`는 서버를 랜덤 포트로 띄운 뒤 MCP Java SDK 클라이언트(`HttpClientStreamableHttpTransport`)로 접속해
도구 목록, 도구 호출, 에러 결과, 리소스 템플릿 읽기를 프로토콜 수준에서 검증합니다. Gemini API 키가 필요 없습니다.

```bash
./gradlew :mcp-server-webmvc:test
```
