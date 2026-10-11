package io.github.cmsong111.mcp_client

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class McpClientApplication

fun main(args: Array<String>) {
    runApplication<McpClientApplication>(*args)
}
