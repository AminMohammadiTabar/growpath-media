package com.example.videokyc.dms.service;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Paginated metadata listing response without exposing Spring Data internal page types
 * or underlying filesystem paths.
 */
public record FileMetadataPageResponse(
        List<FileMetadataResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public static FileMetadataPageResponse from(Page<FileMetadataResponse> page) {
        return new FileMetadataPageResponse(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }
}
