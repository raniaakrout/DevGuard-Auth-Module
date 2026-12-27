package net.devguard.auth.app;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.junit.jupiter.api.Disabled;
/**
 * Application context loading test.
 *
 * Verifies that the Spring Boot application starts successfully
 * with all layers properly wired using PostgreSQL via Testcontainers.
 */
@Disabled("Nécessite Docker Desktop pour Testcontainers")
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
class DevGuardAuthApplicationTest {

    @Test
    void contextLoads() {
        // If this test passes, the application context loaded successfully
    }
}
