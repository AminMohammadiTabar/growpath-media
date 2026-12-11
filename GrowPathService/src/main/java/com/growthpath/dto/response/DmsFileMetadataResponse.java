package com.growthpath.dto.response;

import java.util.UUID;

/** Fields used from the DMS metadata response. */
public record DmsFileMetadataResponse(UUID id, String subsystem, String ownerType, String ownerReference,
                        String contentType, long sizeBytes, String status, String originalFilename) {
}
