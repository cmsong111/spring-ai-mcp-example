plugins {
    kotlin("plugin.jpa")
}

description = "Spring AI Google GenAI ImageModel Image Generation & Storage Pipeline Example"

dependencies {
    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.ai:spring-ai-starter-model-google-genai-image")
    runtimeOnly("com.h2database:h2")
}

allOpen {
    annotation("jakarta.persistence.Entity")
}
