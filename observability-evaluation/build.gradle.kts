description = "Spring AI Observability (Micrometer, Prometheus, Zipkin) & Evaluation (RelevancyEvaluator, FactCheckingEvaluator) Example (Google Gemini)"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai")

    // 메트릭: /actuator/prometheus 노출
    implementation("io.micrometer:micrometer-registry-prometheus")

    // 분산 추적: Micrometer Tracing(Brave) + Zipkin Reporter
    implementation("org.springframework.boot:spring-boot-starter-zipkin")

    // bootRun 시 compose.yaml(Zipkin, Prometheus, Grafana) 자동 기동
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")
}
