package io.github.cmsong111.image_generation.domain

import org.springframework.data.jpa.repository.JpaRepository

interface ImageJobRepository : JpaRepository<ImageJob, String> {
    fun findAllByOrderByCreatedAtDesc(): List<ImageJob>
}
