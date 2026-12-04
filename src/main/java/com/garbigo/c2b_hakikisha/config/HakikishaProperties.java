package com.garbigo.c2b_hakikisha.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Binds the {@code hakikisha.*} block of application.yml. Startup fails fast if a required value is missing. */
@Validated
@ConfigurationProperties(prefix = "hakikisha")
public record HakikishaProperties(
        @NotBlank String shortcode,
        @Valid @NotNull Auth auth,
        @Valid @NotNull Sync sync,
        @Valid @NotNull Cors cors,
        @Valid @NotNull Console console) {

    public record Auth(
            @NotBlank String username,
            @NotBlank String password,
            @Min(1) long tokenTtlSeconds) {
    }

    public record Cors(@NotEmpty List<String> allowedOrigins) {
    }

    /** Who may open a lookup session from the app: roles the auth service reports for the signed in person. */
    public record Console(@NotEmpty List<String> staffRoles, @NotBlank String authServiceUrl, @Min(1) int authTimeoutSeconds) {
    }

    public record Sync(
            boolean enabled,
            @Min(1) int intervalMinutes,
            boolean runOnStartup,
            @Min(1) int pageSize,
            boolean deleteStale,
            @Min(1) int connectTimeoutSeconds,
            @Min(1) int readTimeoutSeconds,
            boolean preserveExistingOnNull,
            @Valid @NotNull Fallback fallback) {
    }

    /** On a lookup miss, refresh from wallet-service right away instead of waiting for the next interval. */
    public record Fallback(
            boolean enabled,
            @Min(1) int waitSeconds,
            @Min(0) int cooldownSeconds) {
    }
}