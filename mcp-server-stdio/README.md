# Spring AI MCP Server Example (STDIO) (`mcp-server-stdio`)

`@Tool` 어노테이션을 붙인 스프링 빈 메서드를 MCP(Model Context Protocol) 도구로 노출하는 **STDIO 전송 방식** MCP 서버 예제입니다.
Claude Desktop 같은 MCP 클라이언트가 이 jar를 자식 프로세스로 실행하고, 표준 입출력(stdin/stdout)으로 JSON-RPC 메시지를 주고받습니다.

> 📝 대응 블로그 포스트: **13편 - Spring Boot 애플리케이션의 MCP Server(STDIO/SSE) 구축 및 엔드포인트 노출**
> (원격 HTTP 방식은 [`mcp-server-webmvc`](../mcp-server-webmvc), 이 서버에 연결하는 클라이언트는 [`mcp-client`](../mcp-client) 참고)

## 📌 주요 특징

- **`@Tool` + `MethodToolCallbackProvider`**: 게시글(Article) CRUD 서비스 메서드 5개를 MCP 도구로 등록
- **Spring Data JPA + H2**: 인메모리 DB에 게시글 저장
- **STDIO 전송 (`spring.ai.mcp.server.stdio=true`)**: 웹 서버 없이(`web-application-type: none`) 표준 입출력으로 통신

## ⚠️ STDIO 서버의 로그 설정

STDIO 전송에서는 **stdout이 곧 JSON-RPC 채널**입니다. 배너나 콘솔 로그가 한 줄이라도 stdout에 섞이면 클라이언트가 메시지를 파싱하지 못해 연결이 끊어집니다.
그래서 `application.yaml`에서 배너와 콘솔 로깅을 끄고, 로그는 파일로만 남깁니다.

```yaml
spring:
  main:
    web-application-type: none
    banner-mode: off

logging:
  console:
    enabled: false                               # stdout으로 로그를 내보내지 않음
  file:
    name: ${java.io.tmpdir}/article-server.log   # 로그는 파일로만 기록
```

서버 로그는 다음 명령으로 확인할 수 있습니다.

```bash
tail -f "$(java -XshowSettings:properties -version 2>&1 | awk -F'= ' '/java.io.tmpdir/{print $2}')/article-server.log"
```

## 🚀 실행 방법

### 1. jar 빌드
```bash
./gradlew :mcp-server-stdio:bootJar
# 결과물: mcp-server-stdio/build/libs/mcp-server-stdio-0.1.0.jar
```

### 2. 터미널에서 직접 핸드셰이크 확인
stdout에 JSON-RPC 응답 한 줄만 출력되면 정상입니다.

```bash
echo '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"terminal","version":"1"}}}' \
  | java -jar mcp-server-stdio/build/libs/mcp-server-stdio-0.1.0.jar
# {"jsonrpc":"2.0","id":1,"result":{"protocolVersion":"2025-06-18",...,"serverInfo":{"name":"article-server","version":"0.1.0"}}}
```

### 3. Claude Desktop 등록

`claude_desktop_config.json`(macOS: `~/Library/Application Support/Claude/claude_desktop_config.json`)에 추가합니다.
Claude Desktop은 작업 디렉터리를 보장하지 않으므로 **jar와 java 모두 절대 경로**를 사용하세요. java는 Java 25 이상이어야 합니다.

```json
{
  "mcpServers": {
    "article-server": {
      "command": "/absolute/path/to/java",
      "args": [
        "-jar",
        "/absolute/path/to/spring-ai-examples/mcp-server-stdio/build/libs/mcp-server-stdio-0.1.0.jar"
      ]
    }
  }
}
```

## 클로드 캡쳐

도구 리스트
![screenshot0](./img/screenshot_0.png)

게시글 작성 및 게시글 수정 도구
![screenshot1](./img/screenshot_1.png)

게시글 리스트 조회 및 삭제
![screenshot2](./img/screenshot_2.png)

삭제 확인
![screenshot3](./img/screenshot_3.png)


## 핵심 코드

```kotlin
import org.springframework.ai.tool.annotation.Tool
import org.springframework.stereotype.Component

@Component
class ArticleService(
    private val articleRepository: ArticleRepository
) {

    @Tool(description = "새로운 아티클(게시글)을 생성합니다.")
    fun createArticle(articleCreateForm: ArticleCreateForm): Article {
        return articleRepository.save(
            Article.create(
                title = articleCreateForm.title,
                content = articleCreateForm.content,
                author = articleCreateForm.author,
            )
        )
    }

    @Tool(description = "아이디로 아티클을 조회합니다. 존재하지 않으면 null을 반환합니다.")
    fun getArticle(id: Long): Article? {
        return articleRepository.findById(id).orElse(null)
    }

    @Tool(description = "모든 아티클을 목록으로 반환합니다.")
    fun listArticles(): List<Article> {
        return articleRepository.findAll()
    }

    @Tool(description = "아티클을 수정합니다. id로 기존 아티클을 찾아 title/content를 갱신합니다.")
    fun updateArticle(form: ArticleUpdateForm): Article {
        val article = articleRepository.findById(form.id)
            .orElseThrow { IllegalArgumentException("Article with id=${form.id} not found") }

        article.update(
            title = form.title,
            content = form.content,
        )

        return articleRepository.save(article)
    }

    @Tool(description = "아티클을 삭제합니다. 성공하면 true를 반환합니다.")
    fun deleteArticle(id: Long): Boolean {
        if (!articleRepository.existsById(id)) return false
        articleRepository.deleteById(id)
        return true
    }
}

```


