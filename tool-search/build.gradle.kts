description = "Spring AI ToolSearchToolCallingAdvisor & Dynamic Tool Discovery Example (Google Gemini)"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
    // ToolSearchToolCallingAdvisor + ToolIndex 구현체(Regex/Lucene/Vector) + lucene-core
    implementation("org.springframework.ai:spring-ai-starter-tool-search-advisor")
}
