package com.example.videokyc.dms.config;

import com.example.videokyc.dms.domain.FileOwnerType;
import com.example.videokyc.dms.observability.audit.AuditEventCommand;
import com.example.videokyc.dms.observability.audit.AuditEventRecorder;
import com.example.videokyc.dms.service.DmsFileService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Enforces subsystem, owner-type, and operation boundaries for DMS service principals.
 * {@code AUTH_SERVICE} remains scoped to {@code AUTH} user files; additional external systems
 * configured via {@code dms.security.service-clients.*} are enforced by their declared scopes.
 */
@Component
public class DmsAccessPolicy {
    private final DmsFileService files;
    private final AuditEventRecorder audit;
    private final Map<String, DmsSecurityProperties.ResolvedServiceClient> serviceClients;

    public DmsAccessPolicy(DmsFileService files, AuditEventRecorder audit, DmsSecurityProperties properties) {
        this.files = files;
        this.audit = audit;
        this.serviceClients = properties.resolveActiveServiceClients();
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }

    private boolean isAdmin(Authentication authentication) {
        return hasRole(authentication, "ROLE_ADMIN");
    }

    public void upload(Authentication authentication, String subsystem,
                       FileOwnerType ownerType, String ownerReference) {
        if (isAdmin(authentication)) {
            return;
        }
        if (hasRole(authentication, "ROLE_AUTH_SERVICE")) {
            if (!"AUTH".equals(subsystem) || ownerType != FileOwnerType.USER || !isCanonicalUuid(ownerReference)) {
                denyService(authentication.getName(), null, "AUTH_SERVICE_SCOPE_VIOLATION",
                        "Service may only upload AUTH user files");
            }
            return;
        }
        if (hasRole(authentication, "ROLE_SERVICE_CLIENT")) {
            authorizeServiceClientScope(authentication, subsystem, ownerType, ownerReference, FileOperation.UPLOAD);
            return;
        }
        denyAnonymous();
    }

    /**
     * Authorizes listing files by subsystem and owner.
     * Allowed for {@code ADMIN} or a configured {@code SERVICE_CLIENT} with {@code allowMetadataRead=true}
     * within its permitted subsystem and owner-type scope.
     */
    public void listFiles(Authentication authentication, String subsystem,
                          FileOwnerType ownerType, String ownerReference) {
        if (isAdmin(authentication)) {
            return;
        }
        if (hasRole(authentication, "ROLE_AUTH_SERVICE")) {
            denyService(authentication.getName(), null, "AUTH_SERVICE_SCOPE_VIOLATION",
                    "Service may not list DMS metadata");
        }
        if (hasRole(authentication, "ROLE_SERVICE_CLIENT")) {
            var client = authorizeServiceClientScope(
                    authentication, subsystem, ownerType, ownerReference, FileOperation.READ_METADATA);
            if (!client.allowMetadataRead()) {
                denyService(authentication.getName(), null, "SERVICE_CLIENT_OPERATION_DENIED",
                        "Service client is not authorized to list metadata");
            }
            return;
        }
        denyAnonymous();
    }

    private DmsSecurityProperties.ResolvedServiceClient authorizeServiceClientScope(
            Authentication authentication, String subsystem, FileOwnerType ownerType,
            String ownerReference, FileOperation operation) {
        var client = requireConfiguredClient(authentication);
        if (!isOperationAllowed(client, operation)) {
            denyService(authentication.getName(), null, "SERVICE_CLIENT_OPERATION_DENIED",
                    "Service client is not authorized for operation " + operation.name());
        }
        String normalizedSubsystem = subsystem == null ? "" : subsystem.strip().toUpperCase(Locale.ROOT);
        boolean validOwner = ownerType != null && client.allowedOwnerTypes().contains(ownerType)
                && (ownerType != FileOwnerType.USER || isCanonicalUuid(ownerReference));
        if (!client.allowedSubsystems().contains(normalizedSubsystem) || !validOwner) {
            denyService(authentication.getName(), null, "SERVICE_CLIENT_SCOPE_VIOLATION",
                    "Service client is not authorized for this subsystem or owner scope");
        }
        return client;
    }

    public void accessFile(Authentication authentication, UUID fileId) {
        authorizeFile(authentication, fileId, FileOperation.DOWNLOAD);
    }

    public void readMetadata(Authentication authentication, UUID fileId) {
        authorizeFile(authentication, fileId, FileOperation.READ_METADATA);
    }

    public void deleteFile(Authentication authentication, UUID fileId) {
        authorizeFile(authentication, fileId, FileOperation.DELETE);
    }

    public void purgeFile(Authentication authentication, UUID fileId) {
        authorizeFile(authentication, fileId, FileOperation.PURGE);
    }

    private void authorizeFile(Authentication authentication, UUID fileId, FileOperation operation) {
        if (isAdmin(authentication)) {
            return;
        }
        if (hasRole(authentication, "ROLE_AUTH_SERVICE")) {
            if (operation == FileOperation.READ_METADATA) {
                denyService(authentication.getName(), fileId, "AUTH_SERVICE_SCOPE_VIOLATION",
                        "Service may not read DMS metadata");
            }
            var metadata = files.metadataForAuthorization(fileId);
            if (!"AUTH".equals(metadata.subsystem()) || metadata.ownerType() != FileOwnerType.USER) {
                denyService(authentication.getName(), fileId, "AUTH_SERVICE_SCOPE_VIOLATION",
                        "Service may only access AUTH user files");
            }
            return;
        }
        if (hasRole(authentication, "ROLE_SERVICE_CLIENT")) {
            var client = requireConfiguredClient(authentication);
            if (!isOperationAllowed(client, operation)) {
                denyService(authentication.getName(), fileId, "SERVICE_CLIENT_OPERATION_DENIED",
                        "Service client is not authorized for operation " + operation.name());
            }
            var metadata = files.metadataForAuthorization(fileId);
            if (!client.allowedSubsystems().contains(metadata.subsystem())
                    || !client.allowedOwnerTypes().contains(metadata.ownerType())) {
                denyService(authentication.getName(), fileId, "SERVICE_CLIENT_SCOPE_VIOLATION",
                        "Service client is not authorized for this file scope");
            }
            return;
        }
        denyAnonymous();
    }

    private DmsSecurityProperties.ResolvedServiceClient requireConfiguredClient(Authentication authentication) {
        var client = serviceClients.get(authentication.getName());
        if (client == null) {
            denyService(authentication.getName(), null, "SERVICE_CLIENT_UNKNOWN", "DMS access denied");
        }
        return client;
    }

    private static boolean isOperationAllowed(DmsSecurityProperties.ResolvedServiceClient client, FileOperation operation) {
        return switch (operation) {
            case UPLOAD, DOWNLOAD -> true;
            case READ_METADATA -> client.allowMetadataRead();
            case DELETE -> client.allowDelete();
            case PURGE -> client.allowPurge();
        };
    }

    private static boolean isCanonicalUuid(String ownerReference) {
        if (ownerReference == null) {
            return false;
        }
        try {
            return UUID.fromString(ownerReference).toString().equals(ownerReference);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private void denyAnonymous() {
        audit.recordIndependent(AuditEventCommand.of("dms.file.access.denied", "ANONYMOUS", null,
                null, null, "DMS_FILE", null, "DENIED", "AUTH_SERVICE_REQUIRED", null, null));
        throw new AccessDeniedException("DMS access denied");
    }

    private void denyService(String principal, UUID fileId, String reasonCode, String message) {
        audit.recordIndependent(AuditEventCommand.of("dms.file.access.denied", "SERVICE",
                principal, null, null, "DMS_FILE", fileId == null ? null : fileId.toString(),
                "DENIED", reasonCode, null, null));
        throw new AccessDeniedException(message);
    }

    private enum FileOperation {
        UPLOAD,
        DOWNLOAD,
        READ_METADATA,
        DELETE,
        PURGE
    }
}
