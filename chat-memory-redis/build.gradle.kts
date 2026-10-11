description = "Spring AI MessageChatMemoryAdvisor & Redis Multi-turn Session Example (Google Gemini)"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
    implementation("org.springframework.ai:spring-ai-starter-model-chat-memory-repository-redis")
    implementation("io.projectreactor:reactor-core")
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")

    testImplementation("io.projectreactor:reactor-test")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
}
