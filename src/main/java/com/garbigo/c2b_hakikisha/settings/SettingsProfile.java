package com.garbigo.c2b_hakikisha.settings;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * What is particular to this service: its name, the settings that only change after a restart because a bean builds
 * something from them once, and its feature switches. The restart list is worked out from the source: a value read in a
 * configuration class, in a constructor or in a start-up method belongs there.
 */
@Component
public class SettingsProfile {

    public String id() {
        return "c2b";
    }

    public String name() {
        return "C2B Hakikisha service";
    }

    /** Settings read once at start-up. */
    public Set<String> restartKeys() {
        return Set.of("hakikisha.auth.password", "hakikisha.auth.token-ttl-seconds", "hakikisha.auth.username", "hakikisha.console.auth-service-url", "hakikisha.console.auth-timeout-seconds", "hakikisha.console.staff-roles", "hakikisha.cors.allowed-origins", "hakikisha.shortcode", "hakikisha.sync.connect-timeout-seconds", "hakikisha.sync.delete-stale", "hakikisha.sync.enabled", "hakikisha.sync.fallback.cooldown-seconds", "hakikisha.sync.fallback.enabled", "hakikisha.sync.fallback.wait-seconds", "hakikisha.sync.interval-minutes", "hakikisha.sync.page-size", "hakikisha.sync.preserve-existing-on-null", "hakikisha.sync.read-timeout-seconds", "hakikisha.sync.run-on-startup", "internal.api-key", "wallet.service.url");
    }

    /** Settings shown but not changeable here. */
    public Set<String> lockedKeys() {
        return Set.of();
    }

    /** Feature switches. */
    public List<SettingDef> extras() {
        return List.of();
    }

    /** The requests each feature switch stops. */
    public List<SettingsCatalog.FeatureRoute> routes() {
        return List.of();
    }
}
