package io.github.cmsong111.image_generation.storage

/**
 * 생성된 이미지 바이너리 저장소 추상화
 *
 * 기본 구현은 로컬 파일 시스템([LocalFileSystemImageStorage])이며,
 * 이 인터페이스를 구현한 S3/GCS 빈을 등록하면 저장소를 교체할 수 있습니다.
 */
interface ImageStorage {

    /**
     * 이미지를 저장하고, 이후 조회에 사용할 저장소 키를 반환합니다.
     */
    fun store(fileName: String, bytes: ByteArray, contentType: String): String

    /**
     * 저장소 키로 이미지 바이트를 조회합니다.
     */
    fun load(storageKey: String): ByteArray
}
