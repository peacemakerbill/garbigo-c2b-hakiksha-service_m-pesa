package com.garbigo.c2b_hakikisha.controller;

import com.garbigo.c2b_hakikisha.client.AuthServiceClient;
import com.garbigo.c2b_hakikisha.config.HakikishaProperties;
import com.garbigo.c2b_hakikisha.dto.ConsoleSession;
import com.garbigo.c2b_hakikisha.dto.TokenResponse;
import com.garbigo.c2b_hakikisha.exception.AuthException;
import com.garbigo.c2b_hakikisha.security.TokenService;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/**
 * A lookup session for staff of the Garbigo app. The app sends the person's own Garbigo token. The auth service says
 * who it belongs to, and when that person is signed in with a staff role the answer is the configured shortcode and an
 * access token made from the configured credentials. The Hakikisha username and password stay in application.yml and are
 * never typed in or sent anywhere.
 *
 * It sits outside /api/** and /internal/**, because those paths need an access token and this is how a person gets one.
 */
@RestController
public class ConsoleSessionController {

    private static final Logger log = LoggerFactory.getLogger(ConsoleSessionController.class);
    private static final String PREFIX = "Bearer ";

    private final AuthServiceClient authService;
    private final TokenService tokenService;
    private final HakikishaProperties props;
    private final Set<String> staffRoles;

    public ConsoleSessionController(AuthServiceClient authService, TokenService tokenService, HakikishaProperties props) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.props = props;
        this.staffRoles = props.console().staffRoles().stream()
                .map(r -> r.trim().toUpperCase(Locale.ROOT))
                .filter(r -> !r.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }

    @GetMapping("/console/v1/session")
    public ResponseEntity<ConsoleSession> session(
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Sign in to Garbigo first");
        }
        AuthServiceClient.Caller caller = authService.whoIs(authorization.substring(PREFIX.length()).trim());
        switch (caller.answer()) {
            case SIGNED_OUT -> throw new AuthException(HttpStatus.UNAUTHORIZED, "Your Garbigo sign in has ended. Sign in again");
            case UNREACHABLE -> throw new AuthException(HttpStatus.SERVICE_UNAVAILABLE,
                    "The Garbigo sign in service could not be reached to confirm who you are. Try again in a moment");
            default -> { }
        }
        if (caller.role() == null || !staffRoles.contains(caller.role())) {
            throw new AuthException(HttpStatus.FORBIDDEN, "The name lookup is for Garbigo staff");
        }
        TokenResponse token = tokenService.issue();
        log.info("Lookup session issued to a {} account", caller.role());
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new ConsoleSession(props.shortcode(), token.accessToken(), token.expiresIn()));
    }
}
