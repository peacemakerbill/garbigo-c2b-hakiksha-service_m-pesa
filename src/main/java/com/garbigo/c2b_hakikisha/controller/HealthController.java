package com.garbigo.c2b_hakikisha.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A public health address, so the admin System page (and any monitor) can tell this service is running. It sits outside
 * /api and /internal, so it needs no Bearer token, and it reveals nothing beyond the fact that the service answers.
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "garbigo-c2b-hakikisha-service",
                "time", Instant.now().toString());
    }
}
