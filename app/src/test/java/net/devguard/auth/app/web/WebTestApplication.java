package net.devguard.auth.app.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.devguard.auth.app.security.JwtAuthenticationEntryPoint;
import net.devguard.auth.app.security.JwtAuthenticationFilter;
import net.devguard.auth.service.api.TokenService;
import net.devguard.auth.ws.rest.CacheStatsController;
import net.devguard.auth.ws.rest.JwkController;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Minimal Spring Boot configuration for web slice tests.
 *
 * It deliberately avoids {@code @EnableJpaRepositories} from the production
 * application so no database is required to exercise the controllers.
 */
@SpringBootConfiguration
@Import({JwkController.class, CacheStatsController.class})
public class WebTestApplication {

    @Bean
    JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint(ObjectMapper objectMapper) {
        return new JwtAuthenticationEntryPoint(objectMapper);
    }

    @Bean
    JwtAuthenticationFilter jwtAuthenticationFilter(TokenService tokenService) {
        return new JwtAuthenticationFilter(tokenService);
    }
}
