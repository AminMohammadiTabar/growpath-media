package com.example.videokyc.dms.config;

import com.example.videokyc.dms.domain.FileOwnerType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Security configuration properties for DMS.
 * <p>
 * Preserves the dedicated {@code ADMIN} and {@code AUTH_SERVICE} accounts while allowing
 * additional external systems to be onboarded via {@code dms.security.service-clients.*}
 * with explicit subsystem, owner-type, and operation scopes.
 */
@ConfigurationProperties(prefix = "dms.security")
public class DmsSecurityProperties {
    private static final Pattern SUBSYSTEM_PATTERN = Pattern.compile("[A-Z][A-Z0-9_-]{0,63}");
    private static final Pattern PRINCIPAL_PATTERN = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    private String username = "dms-admin";
    private String password = "";
    private AuthServiceCredentials authService = new AuthServiceCredentials();
    private Map<String, ServiceClientProperties> serviceClients = new LinkedHashMap<>();

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public AuthServiceCredentials getAuthService() {
        return authService;
    }

    public void setAuthService(AuthServiceCredentials authService) {
        this.authService = authService;
    }

    public Map<String, ServiceClientProperties> getServiceClients() {
        return serviceClients;
    }

    public void setServiceClients(Map<String, ServiceClientProperties> serviceClients) {
        this.serviceClients = serviceClients != null ? serviceClients : new LinkedHashMap<>();
    }

    /**
     * Resolves active external service clients (those with a non-blank password),
     * validating usernames and scopes at startup to fail closed on misconfiguration.
     */
    public Map<String, ResolvedServiceClient> resolveActiveServiceClients() {
        Map<String, ResolvedServiceClient> resolved = new LinkedHashMap<>();
        for (Map.Entry<String, ServiceClientProperties> entry : serviceClients.entrySet()) {
            String clientKey = entry.getKey();
            ServiceClientProperties props = entry.getValue();
            if (props == null || props.getPassword() == null || props.getPassword().isBlank()) {
                continue;
            }
            String clientUsername = props.getUsername() == null ? "" : props.getUsername().strip();
            if (!PRINCIPAL_PATTERN.matcher(clientUsername).matches()) {
                throw new IllegalStateException(
                        "Invalid username for dms.security.service-clients." + clientKey);
            }
            Set<String> normalizedSubsystems = new LinkedHashSet<>();
            for (String raw : props.getAllowedSubsystems()) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                String normalized = raw.strip().toUpperCase(Locale.ROOT);
                if (!SUBSYSTEM_PATTERN.matcher(normalized).matches()) {
                    throw new IllegalStateException(
                            "Invalid allowed subsystem '" + raw + "' for service client " + clientKey);
                }
                normalizedSubsystems.add(normalized);
            }
            if (normalizedSubsystems.isEmpty()) {
                throw new IllegalStateException(
                        "Service client '" + clientKey + "' must declare at least one allowed subsystem");
            }
            if (props.getAllowedOwnerTypes() == null || props.getAllowedOwnerTypes().isEmpty()) {
                throw new IllegalStateException(
                        "Service client '" + clientKey + "' must allow at least one owner type");
            }
            if (resolved.containsKey(clientUsername)) {
                throw new IllegalStateException("Duplicate DMS service client username: " + clientUsername);
            }
            resolved.put(clientUsername, new ResolvedServiceClient(
                    clientUsername,
                    props.getPassword(),
                    Set.copyOf(normalizedSubsystems),
                    Set.copyOf(props.getAllowedOwnerTypes()),
                    props.isAllowMetadataRead(),
                    props.isAllowDelete(),
                    props.isAllowPurge()));
        }
        return Map.copyOf(resolved);
    }

    public static class AuthServiceCredentials {
        private String username = "auth-service";
        private String password = "";

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class ServiceClientProperties {
        private String username = "";
        private String password = "";
        private Set<String> allowedSubsystems = new LinkedHashSet<>();
        private Set<FileOwnerType> allowedOwnerTypes = EnumSet.allOf(FileOwnerType.class);
        private boolean allowMetadataRead = false;
        private boolean allowDelete = false;
        private boolean allowPurge = false;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public Set<String> getAllowedSubsystems() {
            return allowedSubsystems;
        }

        public void setAllowedSubsystems(Set<String> allowedSubsystems) {
            this.allowedSubsystems = allowedSubsystems != null ? allowedSubsystems : new LinkedHashSet<>();
        }

        public Set<FileOwnerType> getAllowedOwnerTypes() {
            return allowedOwnerTypes;
        }

        public void setAllowedOwnerTypes(Set<FileOwnerType> allowedOwnerTypes) {
            this.allowedOwnerTypes = allowedOwnerTypes != null ? allowedOwnerTypes : EnumSet.noneOf(FileOwnerType.class);
        }

        public boolean isAllowMetadataRead() {
            return allowMetadataRead;
        }

        public void setAllowMetadataRead(boolean allowMetadataRead) {
            this.allowMetadataRead = allowMetadataRead;
        }

        public boolean isAllowDelete() {
            return allowDelete;
        }

        public void setAllowDelete(boolean allowDelete) {
            this.allowDelete = allowDelete;
        }

        public boolean isAllowPurge() {
            return allowPurge;
        }

        public void setAllowPurge(boolean allowPurge) {
            this.allowPurge = allowPurge;
        }
    }

    public record ResolvedServiceClient(
            String username,
            String password,
            Set<String> allowedSubsystems,
            Set<FileOwnerType> allowedOwnerTypes,
            boolean allowMetadataRead,
            boolean allowDelete,
            boolean allowPurge) {
    }
}
