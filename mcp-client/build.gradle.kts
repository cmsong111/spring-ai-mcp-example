description = "Spring AI MCP Client Example (Google Gemini)"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
    implementation("org.springframework.ai:spring-ai-starter-mcp-client")
}

// STDIO 통합 테스트는 mcp-server-stdio의 실행 가능한 jar를 자식 프로세스로 띄웁니다.
val stdioServerJar = project(":mcp-server-stdio").layout.buildDirectory.file("libs/mcp-server-stdio-${version}.jar")

tasks.test {
    dependsOn(":mcp-server-stdio:bootJar")
    systemProperty("MCP_STDIO_SERVER_JAR", stdioServerJar.get().asFile.absolutePath)
}
