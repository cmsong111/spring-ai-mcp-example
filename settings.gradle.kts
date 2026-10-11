rootProject.name = "spring-ai-examples"

// Part 1. 환경 구축 & ChatClient
include("generate-text")          // 포스트 2: ChatClient Fluent API 기본 구성과 동기 호출
include("chat-sse")               // 포스트 3: SSE 실시간 스트리밍 채팅
include("chat-memory-redis")      // 포스트 4: MessageChatMemoryAdvisor & Redis 멀티턴 세션

// Part 2. 멀티모달 & 이미지 & 안전성
include("structured-output")      // 포스트 5: BeanOutputConverter & 네이티브 JSON Schema
include("image-generation")       // 포스트 6: Google GenAI ImageModel 이미지 생성 & 저장 파이프라인
include("multimodal")             // 포스트 7: 비전·오디오 멀티모달
include("safety-settings")        // 포스트 8: SafetySettings 안전성 가드레일

// Part 3. Tool Calling & 검색 & MCP
include("tool-calling")           // 포스트 9: @Tool 기반 Function Calling
include("search-grounding")       // 포스트 10: Google Search Grounding
include("tool-search")            // 포스트 11: ToolCallingAdvisor & 동적 툴 검색
include("mcp-client")             // 포스트 12: MCP Client
include("mcp-server-stdio")       // 포스트 13: MCP Server (STDIO)
include("mcp-server-webmvc")      // 포스트 13: MCP Server (SSE / Streamable HTTP)

// Part 4. RAG & 벡터 스토어 & 비용 최적화
include("rag-etl")                // 포스트 14: ETL 파이프라인 & TokenTextSplitter
include("rag-pgvector")           // 포스트 15: PGvector & Google GenAI Embeddings RAG
include("context-caching")        // 포스트 16: Gemini Context Caching
include("observability-evaluation") // 포스트 17: Micrometer 관측성 & RelevancyEvaluator
