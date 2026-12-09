package com.example.videokyc.dms.repository;

import com.example.videokyc.dms.domain.FileMetadataEntity;
import com.example.videokyc.dms.domain.FileOwnerType;
import com.example.videokyc.dms.domain.FileStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FileMetadataRepository extends JpaRepository<FileMetadataEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from FileMetadataEntity f where f.id = :id")
    Optional<FileMetadataEntity> findForUpdate(@Param("id") UUID id);

    Optional<FileMetadataEntity> findByIdAndStatus(UUID id, FileStatus status);
    Page<FileMetadataEntity> findBySubsystemKeyAndOwnerTypeAndOwnerReferenceAndStatus(
        String subsystemKey, FileOwnerType ownerType, String ownerReference,
        FileStatus status, Pageable pageable);

    Page<FileMetadataEntity> findBySubsystemKeyAndOwnerTypeAndOwnerReference(
        String subsystemKey, FileOwnerType ownerType, String ownerReference, Pageable pageable);

    /**
     * Selects logically deleted files past retention cutoff as well as stale {@code PURGE_PENDING}
     * rows that require idempotent recovery.
     */
    @Query("""
            select f.id from FileMetadataEntity f
            where (f.status = com.example.videokyc.dms.domain.FileStatus.DELETED and f.deletedAt < :cutoff)
               or (f.status = com.example.videokyc.dms.domain.FileStatus.PURGE_PENDING and f.updatedAt < :cutoff)
            order by f.updatedAt asc
            """)
    List<UUID> findIdsEligibleForAutoPurge(@Param("cutoff") Instant cutoff, Pageable pageable);
}
