# Spring AI MCP Client Example (`mcp-client`)

Spring AI MCP Client로 외부 MCP 서버의 도구를 가져와 **Google Gemini `ChatClient`에 주입**하는 예제입니다.
같은 레포의 두 MCP 서버에 서로 다른 전송 방식으로 연결합니다.

| 연결 | 전송 방식 | 대상 서버 | 프로파일 |
| :--- | :--- | :--- | :---: |
| `order-server` | Streamable HTTP | [`mcp-server-webmvc`](../mcp-server-webmvc) (포트 8092) | `http` (기본) |
| `article-server` | STDIO (자식 프로세스) | [`mcp-server-stdio`](../mcp-server-stdio) bootJar | `stdio` |

> 📝 대응 블로그 포스트: **12편 - Spring AI MCP Client를 활용한 Model Context Protocol 도구 연동**

## 📌 주요 특징

- **`spring-ai-starter-mcp-client`**: `application.yaml`의 연결 설정만으로 `McpSyncClient` 생성, 초기화(핸드셰이크)까지 자동 수행
- **도구 자동 변환**: MCP 서버의 도구를 `SyncMcpToolCallbackProvider`(= `ToolCallbackProvider`)로 변환 → `ChatClient.Builder.defaultToolCallbacks(...)`로 주입
- **도구 허용 목록(`McpToolFilter`)**: 서버별로 허용된 도구만 Gemini에게 노출 — `deleteArticle`, `cancel_order` 같은 파괴적인 도구는 차단
- **도구 이름 충돌 처리**: 여러 서버에 같은 이름의 도구가 있으면 기본 `McpToolNamePrefixGenerator`가 접두어를 붙여 구분

---

## 🚀 실행 방법

### 1. 환경 변수 설정
```bash
export SPRING_AI_GOOGLE_GENAI_API_KEY="AIzaSy-your-gemini-api-key"
```

### 2. 연결할 MCP 서버 준비
```bash
# (http 프로파일) 원격 MCP 서버 실행
./gradlew :mcp-server-webmvc:bootRun

# (stdio 프로파일) STDIO 서버 jar 빌드 — 클라이언트가 이 jar를 직접 실행합니다.
./gradlew :mcp-server-stdio:bootJar
```

### 3. 클라이언트 실행
```bash
# 기본(http): order-server에만 연결
./gradlew :mcp-client:bootRun

# STDIO만 연결
./gradlew :mcp-client:bootRun --args='--spring.profiles.active=stdio'

# 두 서버 동시 연결
./gradlew :mcp-client:bootRun --args='--spring.profiles.active=http,stdio'
```
애플리케이션은 기본 포트 `8091`에서 실행됩니다.

---

## 📡 API 예시

### 연결된 MCP 서버와 원본 도구 목록
```bash
curl http://localhost:8091/api/mcp/servers
```
```json
[
  {"serverName":"article-server","serverVersion":"0.1.0","tools":["listArticles","updateArticle","createArticle","getArticle","deleteArticle"]},
  {"serverName":"order-server","serverVersion":"0.1.0","tools":["cancel_order","get_order_status","list_orders_by_customer"]}
]
```

### 허용 목록 필터를 통과해 Gemini에게 노출되는 도구
```bash
curl http://localhost:8091/api/mcp/tools
```
`deleteArticle`, `cancel_order`가 빠진 6개 도구만 반환됩니다.

### MCP 도구를 활용한 자연어 질의
```bash
curl -X POST http://localhost:8091/api/mcp/chat \
  -H "Content-Type: application/json" \
  -d '{"message": "김남주 고객의 주문 중 배송 중인 건이 있으면 상품명과 주문번호를 알려줘"}'
```

---

## 💡 핵심 코드

### 연결 설정 (`application-http.yaml`, `application-stdio.yaml`)
```yaml
spring:
  ai:
    mcp:
      client:
        type: sync
        request-timeout: 30s
        streamable-http:
          connections:
            order-server:
              url: http://localhost:8092
              endpoint: /mcp
        stdio:
          connections:
            article-server:
              command: ${java.home}/bin/java
              args: [ "-jar", "../mcp-server-stdio/build/libs/mcp-server-stdio-0.1.0.jar" ]
```

### 도구 허용 목록 필터 + ChatClient 주입
```kotlin
@Bean
fun mcpToolFilter(properties: McpToolSecurityProperties): McpToolFilter {
    return McpToolFilter { connectionInfo, tool ->
        val serverName = connectionInfo.initializeResult()?.serverInfo()?.name()
        properties.allowedTools[serverName]?.contains(tool.name()) == true
    }
}

@Bean
fun chatClient(
    builder: ChatClient.Builder,
    mcpToolCallbacks: ObjectProvider<SyncMcpToolCallbackProvider>
): ChatClient {
    mcpToolCallbacks.ifAvailable { builder.defaultToolCallbacks(it) }
    return builder.build()
}
```

```yaml
app:
  mcp:
    allowed-tools:
      article-server: [ createArticle, getArticle, listArticles, updateArticle ]
      order-server: [ get_order_status, list_orders_by_customer ]
```

---

## 🧪 테스트

| 테스트 | 내용 | 필요 조건 |
| :--- | :--- | :--- |
| `McpClientApplicationTests` | MCP 연결을 끈 상태(`spring.ai.mcp.client.enabled=false`)에서 컨텍스트 로드, 허용 목록 필터 단위 검증 | 없음 |
| `McpClientStdioIntegrationTests` | `mcp-server-stdio` jar를 실제로 실행해 STDIO 핸드셰이크와 도구 필터링 검증 | 없음 (Gradle이 bootJar 자동 빌드) |
| `McpClientGeminiIntegrationTests` | Gemini가 MCP 도구로 게시글을 작성하고 목록을 조회하는 E2E 시나리오 | `SPRING_AI_GOOGLE_GENAI_API_KEY` |

```bash
./gradlew :mcp-client:test
```
