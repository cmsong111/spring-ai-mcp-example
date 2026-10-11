description = "Spring AI Structured Output Example - BeanOutputConverter & Gemini Native JSON Schema (Google Gemini)"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")
    // Kotlin data class(생성자 기반) 역직렬화를 위한 Jackson 3 Kotlin 모듈
    // BeanOutputConverter가 ServiceLoader로 자동 감지하여 등록합니다.
    implementation("tools.jackson.module:jackson-module-kotlin")
}
