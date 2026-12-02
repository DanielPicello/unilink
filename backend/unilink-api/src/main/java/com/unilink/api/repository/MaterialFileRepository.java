package com.unilink.api.repository;

import com.unilink.api.dto.material.response.MaterialFileMetadataResponse;
import com.unilink.api.entity.MaterialFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface MaterialFileRepository
        extends JpaRepository<MaterialFile, UUID> {

    @Query("""
            SELECT new com.unilink.api.dto.material.response.MaterialFileMetadataResponse(
                f.id,
                f.uploadedBy.id,
                f.originalFilename,
                f.contentType,
                f.sizeBytes,
                f.createdAt
            )
            FROM MaterialFile f
            WHERE f.id = :fileId
            """)
    Optional<MaterialFileMetadataResponse> findMetadataById(
            @Param("fileId") UUID fileId
    );

    @Query("""
            SELECT f.content
            FROM MaterialFile f
            WHERE f.id = :fileId
            """)
    Optional<byte[]> findContentById(
            @Param("fileId") UUID fileId
    );

    boolean existsByIdAndUploadedBy_Id(
            UUID fileId,
            UUID uploadedById
    );
}
