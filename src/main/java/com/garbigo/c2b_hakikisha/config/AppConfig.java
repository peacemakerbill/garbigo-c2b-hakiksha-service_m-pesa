package com.garbigo.c2b_hakikisha.config;

import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.garbigo.c2b_hakikisha.security.BearerAuthInterceptor;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(HakikishaProperties.class)
public class AppConfig implements WebMvcConfigurer {

    /** Name lookup endpoints; require a Bearer access token. */
    public static final String API_PATTERN = "/api/**";

    /** Saved-accounts listing; requires the same Bearer access token. */
    public static final String INTERNAL_PATTERN = "/internal/**";

    private final BearerAuthInterceptor bearerAuthInterceptor;

    public AppConfig(BearerAuthInterceptor bearerAuthInterceptor) {
        this.bearerAuthInterceptor = bearerAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // The settings endpoints answer to the shared service key, which their controller checks itself.
        registry.addInterceptor(bearerAuthInterceptor).addPathPatterns(API_PATTERN, INTERNAL_PATTERN)
                .excludePathPatterns("/internal/settings", "/internal/settings/**");
    }

    /**
     * Browser calls from the built-in console and from the Garbigo web app. A servlet filter rather than
     * addCorsMappings, so the preflight OPTIONS request is answered before the Bearer interceptor runs. With
     * addCorsMappings the preflight for /api/** and /internal/** reached the interceptor and was refused with 401,
     * which stopped every browser call that carries an Authorization header.
     * Server to server callers such as Safaricom are not affected.
     */
    @Bean
    CorsFilter corsFilter(HakikishaProperties properties) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(properties.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }

    /** The built-in console (static/console/index.html) lives at /console/. */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/console").setViewName("forward:/console/index.html");
        registry.addViewController("/console/").setViewName("forward:/console/index.html");
    }
}