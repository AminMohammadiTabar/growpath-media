package com.growthpath.dto.response;

import java.util.List;

/** Page of active file metadata from the scoped DMS listing API. */
public record DmsFilePage(List<DmsFileMetadataResponse> items, int page, int totalPages) {}
