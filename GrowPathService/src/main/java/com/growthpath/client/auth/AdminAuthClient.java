package com.growthpath.client.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;

/** Resolves the current administrator through Auth's session-based account API. */
@Component
@ConditionalOnProperty(name = "growthpath.admin-media.enabled", havingValue = "true")
public class AdminAuthClient {
    private final RestClient client;

    /** Creates a bounded client that forwards the Auth session only to the configured origin. */
    public AdminAuthClient(@Value("${growthpath.auth.base-url}") String origin) {
        var uri = URI.create(origin);
        boolean loopback = "localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost());
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                || !("https".equalsIgnoreCase(uri.getScheme()) || loopback && "http".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("Auth requires an HTTPS origin or loopback HTTP.");
        }
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        client = RestClient.builder().requestFactory(factory).baseUrl(origin).build();
    }

    /** Checks the real Auth session on every admin request and returns its account ID. */
    public UUID requireAdmin(String sessionCookie) {
        if (sessionCookie == null || !sessionCookie.matches("[A-Za-z0-9._~-]{1,256}")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        try {
            return client.get().uri("/api/v1/auth/me").header(HttpHeaders.COOKIE, "JSESSIONID=" + sessionCookie)
                    .exchange((request, response) -> {
                        int status = response.getStatusCode().value();
                        if (status == 401 || status == 403 || response.getStatusCode().is3xxRedirection()) {
                            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
                        }
                        if (status != 200) {
                            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
                        }
                        var account = response.bodyTo(Account.class);
                        if (account == null || account.id() == null || account.roles() == null
                                || !account.roles().contains("ROLE_ADMIN")) {
                            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                        }
                        return account.id();
                    });
        } catch (RestClientException failure) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
        }
    }

    private record Account(UUID id, Set<String> roles) {}
}
