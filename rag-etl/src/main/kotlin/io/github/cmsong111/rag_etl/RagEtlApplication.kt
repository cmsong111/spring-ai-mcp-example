package io.github.cmsong111.rag_etl

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class RagEtlApplication

fun main(args: Array<String>) {
    runApplication<RagEtlApplication>(*args)
}
