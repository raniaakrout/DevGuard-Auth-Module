package net.devguard.auth.app;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * DevGuard Authentication Module - Spring Boot Application.
 *
 * This is the assembly point where all layers are wired together.
 * The application packages:
 * - ws-rest (REST controllers)
 * - service-impl (Business logic with JWT, Caffeine cache)
 * - dal-jpa (JPA persistence)
 */
@SpringBootApplication(scanBasePackages = "net.devguard.auth")
@EntityScan(basePackages = "net.devguard.auth.dal.jpa.entity")
@EnableJpaRepositories(basePackages = "net.devguard.auth.dal.jpa.repository")
@OpenAPIDefinition(
        info = @Info(
                title = "DevGuard Auth API",
                version = "1.0",
                description = "Authentication and JWT token management API"
        )
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class DevGuardAuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevGuardAuthApplication.class, args);
    }
}
