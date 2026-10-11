package io.github.cmsong111.mcp_server_webmvc

import io.modelcontextprotocol.client.McpClient
import io.modelcontextprotocol.client.McpSyncClient
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport
import io.modelcontextprotocol.spec.McpSchema
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import java.time.Duration

/**
 * 실제 포트로 서버를 띄우고, MCP Java SDK 클라이언트로 Streamable HTTP 엔드포인트(/mcp)에 접속해
 * 도구/리소스가 프로토콜 수준에서 정상 노출되는지 검증합니다. (Gemini API 키 불필요)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpServerWebmvcApplicationTests {

    @LocalServerPort
    private var port: Int = 0

    private lateinit var client: McpSyncClient

    @BeforeEach
    fun setUp() {
        val transport = HttpClientStreamableHttpTransport.builder("http://localhost:$port")
            .endpoint("/mcp")
            .build()
        client = McpClient.sync(transport)
            .requestTimeout(Duration.ofSeconds(10))
            .build()
        client.initialize()
    }

    @AfterEach
    fun tearDown() {
        client.closeGracefully()
    }

    @Test
    fun `서버 정보와 도구 목록이 노출된다`() {
        assertThat(client.serverInfo.name()).isEqualTo("order-server")

        val toolNames = client.listTools().tools().map { it.name() }
        assertThat(toolNames).contains("get_order_status", "list_orders_by_customer", "cancel_order")
    }

    @Test
    fun `도구를 호출하면 주문 정보가 반환된다`() {
        val result = client.callTool(McpSchema.CallToolRequest.builder("get_order_status").arguments(mapOf("orderId" to "ORD-1002")).build())

        assertThat(result.isError()).isNotEqualTo(true)
        val text = result.content().filterIsInstance<McpSchema.TextContent>().joinToString { it.text() }
        assertThat(text).contains("ORD-1002").contains("SHIPPING")
    }

    @Test
    fun `존재하지 않는 주문은 에러 결과로 반환된다`() {
        val result = client.callTool(McpSchema.CallToolRequest.builder("get_order_status").arguments(mapOf("orderId" to "ORD-9999")).build())

        assertThat(result.isError()).isTrue()
    }

    @Test
    fun `URI 템플릿 리소스를 읽을 수 있다`() {
        val templates = client.listResourceTemplates().resourceTemplates().map { it.uriTemplate() }
        assertThat(templates).contains("order://{orderId}")

        val result = client.readResource(McpSchema.ReadResourceRequest.builder("order://ORD-1001").build())
        val text = (result.contents().first() as McpSchema.TextResourceContents).text()
        assertThat(text).contains("기계식 키보드").contains("배송 완료")
    }
}
