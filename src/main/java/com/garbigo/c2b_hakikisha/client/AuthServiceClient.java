package com.garbigo.c2b_hakikisha.client;

import com.garbigo.c2b_hakikisha.config.HakikishaProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Asks the auth service who a bearer token belongs to. Garbigo tokens carry no role, and a logged out token still
 * verifies by signature, so the only way to know a person is signed in and which role they hold is to call
 * GET /users/profile with their own token, exactly as the wallet service does.
 */
@Component
public class AuthServiceClient {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceClient.class);

    /** What the auth service says about the caller. */
    public enum Answer { SIGNED_OUT, UNREACHABLE, SIGNED_IN }

    public record Caller(Answer answer, String role) {
        static Caller of(Answer answer) {
            return new Caller(answer, null);
        }
    }

    private final RestClient restClient;

    public AuthServiceClient(HakikishaProperties props) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(props.console().authTimeoutSeconds()))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(props.console().authTimeoutSeconds()));
        this.restClient = RestClient.builder()
                .baseUrl(props.console().authServiceUrl().replaceAll("/+$", ""))
                .requestFactory(factory)
                .build();
    }

    @SuppressWarnings("unchecked")
    public Caller whoIs(String bearerToken) {
        try {
            Map<String, Object> profile = restClient.get()
                    .uri("/users/profile")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .body(Map.class);
            return new Caller(Answer.SIGNED_IN, roleOf(profile).orElse(null));
        } catch (HttpClientErrorException e) {
            log.info("Auth service refused the token for a lookup session (status {})", e.getStatusCode().value());
            return Caller.of(Answer.SIGNED_OUT);
        } catch (Exception e) {
            log.warn("Could not reach the auth service for a lookup session: {}", e.getMessage());
            return Caller.of(Answer.UNREACHABLE);
        }
    }

    private static Optional<String> roleOf(Map<String, Object> profile) {
        if (profile == null || profile.get("role") == null) {
            return Optional.empty();
        }
        String role = profile.get("role").toString().trim().toUpperCase(Locale.ROOT);
        if (role.startsWith("ROLE_")) {
            role = role.substring(5);
        }
        return role.isEmpty() ? Optional.empty() : Optional.of(role);
    }
}
