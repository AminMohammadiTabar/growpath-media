package com.example.videokyc.dms.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import com.example.videokyc.dms.observability.audit.AuditEventCommand;
import com.example.videokyc.dms.observability.audit.AuditEventRecorder;
import com.example.videokyc.dms.observability.audit.DmsAuditActorProvider;

/**
 * Security configuration for the DMS file management service.
 * <p>
 * Enforces stateless HTTP Basic authentication with separate administrative and service credentials:
 * <ul>
 *   <li>{@code ROLE_ADMIN}: Full management access including logical deletion and physical purge.</li>
 *   <li>{@code ROLE_AUTH_SERVICE}: Scoped access restricted to upload/download/delete/purge of AUTH user verification files.</li>
 *   <li>{@code ROLE_SERVICE_CLIENT}: Configurable per-client subsystem, owner-type, and operation scopes for additional systems.</li>
 * </ul>
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(DmsSecurityProperties.class)
public class DmsSecurityConfiguration {
    private final AuditEventRecorder audit;
    private final DmsAuditActorProvider actors;

    public DmsSecurityConfiguration(AuditEventRecorder audit, DmsAuditActorProvider actors) {
        this.audit = audit;
        this.actors = actors;
    }

    @Bean
    @Order(3)
    SecurityFilterChain dmsApiSecurity(HttpSecurity http) throws Exception {
        // HTTP Basic with stateless requests, no browser session/cookie authentication.
        http.authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/liveness",
                                "/actuator/health/readiness").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/dms/files").hasAnyRole("ADMIN", "AUTH_SERVICE", "SERVICE_CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/dms/files").hasAnyRole("ADMIN", "SERVICE_CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/dms/files/*/content").hasAnyRole("ADMIN", "AUTH_SERVICE", "SERVICE_CLIENT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/dms/files/*").hasAnyRole("ADMIN", "SERVICE_CLIENT")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/dms/files/*").hasAnyRole("ADMIN", "AUTH_SERVICE", "SERVICE_CLIENT")
                        .requestMatchers(HttpMethod.POST, "/api/v1/dms/files/*/purge").hasAnyRole("ADMIN", "AUTH_SERVICE", "SERVICE_CLIENT")
                        .anyRequest().hasRole("ADMIN"))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, failure) -> {
                            audit.recordIndependent(AuditEventCommand.of("dms.security.authentication.failed",
                                    "ANONYMOUS", null, null, null, "DMS_API", null,
                                    "DENIED", "AUTHENTICATION_REQUIRED", null, null));
                            response.sendError(401);
                        })
                        .accessDeniedHandler((request, response, failure) -> {
                            var actor = actors.current();
                            audit.recordIndependent(AuditEventCommand.of("dms.security.access.denied",
                                    actor.type(), actor.id(), null, null, "DMS_API", null,
                                    "DENIED", "INSUFFICIENT_AUTHORITY", null, null));
                            response.sendError(403);
                        }))
                .httpBasic(basic -> basic.authenticationEntryPoint((request, response, failure) -> {
                    audit.recordIndependent(AuditEventCommand.of("dms.security.authentication.failed",
                            "ANONYMOUS", null, null, null, "DMS_API", null,
                            "DENIED", "INVALID_BASIC_CREDENTIALS", null, null));
                    response.sendError(401);
                }));
        return http.build();
    }

    @Bean
    PasswordEncoder dmsPasswordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService dmsUsers(DmsSecurityProperties properties, PasswordEncoder passwordEncoder) {
        String username = properties.getUsername();
        String password = properties.getPassword();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("DMS_API_USERNAME and DMS_API_PASSWORD must be set");
        }
        var accounts = new ArrayList<UserDetails>();
        Set<String> registeredUsernames = new HashSet<>();
        accounts.add(User.withUsername(username).password(passwordEncoder.encode(password))
                .roles("ADMIN").build());
        registeredUsernames.add(username);

        String serviceUsername = properties.getAuthService().getUsername();
        String servicePassword = properties.getAuthService().getPassword();
        if (servicePassword != null && !servicePassword.isBlank()) {
            if (serviceUsername == null || serviceUsername.isBlank() || !registeredUsernames.add(serviceUsername)) {
                throw new IllegalStateException("DMS service username must be distinct");
            }
            accounts.add(User.withUsername(serviceUsername)
                    .password(passwordEncoder.encode(servicePassword)).roles("AUTH_SERVICE").build());
        }

        for (DmsSecurityProperties.ResolvedServiceClient client : properties.resolveActiveServiceClients().values()) {
            if (!registeredUsernames.add(client.username())) {
                throw new IllegalStateException("DMS service client username must be distinct: " + client.username());
            }
            accounts.add(User.withUsername(client.username())
                    .password(passwordEncoder.encode(client.password()))
                    .roles("SERVICE_CLIENT")
                    .build());
        }
        return new InMemoryUserDetailsManager(accounts);
    }
}
