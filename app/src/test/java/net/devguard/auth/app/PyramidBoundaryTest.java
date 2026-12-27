package net.devguard.auth.app;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture boundary tests using ArchUnit.
 *
 * These tests enforce the Pyramid Architecture rules at compile-time:
 * 1. Web layer uses only published service contract (service-api)
 * 2. Service implementation does not know storage implementation (dal-jpa)
 * 3. Shared contracts (infra, service-api, dal-api) do not depend on implementations
 */
class PyramidBoundaryTest {

    private final JavaClasses classes = new ClassFileImporter()
            .importPackages("net.devguard.auth");

    @Test
    void webLayerUsesOnlyPublishedServiceContract() {
        // ws-rest should only depend on service-api, not service-impl or dal layers
        noClasses().that().resideInAPackage("..ws.rest..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..service.impl..",
                        "..dal.api..",
                        "..dal.jpa..",
                        "..dal.mongodb..",
                        "..dal.messaging.."
                )
                .check(classes);
    }

    @Test
    void serviceImplementationDoesNotKnowStorageImplementation() {
        // service-impl should only depend on dal-api, not dal-jpa directly
        noClasses().that().resideInAPackage("..service.impl..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..dal.jpa..",
                        "..dal.mongodb..",
                        "..dal.messaging.."
                )
                .check(classes);
    }

    @Test
    void sharedContractsDoNotDependOnImplementations() {
        // infra, service-api, dal-api should not depend on any implementation
        noClasses().that().resideInAnyPackage(
                        "..infra..",
                        "..service.api..",
                        "..dal.api.."
                )
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..service.impl..",
                        "..dal.jpa..",
                        "..dal.mongodb..",
                        "..dal.messaging..",
                        "..ws.rest..",
                        "..ws.grpc.."
                )
                .check(classes);
    }

    @Test
    void infraHasNoExternalDependencies() {
        // infra should not depend on any other module
        noClasses().that().resideInAPackage("..infra..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..service..",
                        "..dal..",
                        "..ws..",
                        "..app.."
                )
                .check(classes);
    }

    @Test
    void dalApiDoesNotDependOnServiceLayer() {
        // dal-api should not depend on service layer (unidirectional flow)
        noClasses().that().resideInAPackage("..dal.api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "..service.."
                )
                .check(classes);
    }

    @Test
    void caffeineIsConfinedToServiceImplementation() {
        // Caffeine is a business-layer concern: no other module may use it
        noClasses().that().resideOutsideOfPackage("..service.impl..")
                .should().dependOnClassesThat().resideInAPackage("com.github.benmanes.caffeine..")
                .check(classes);
    }

    @Test
    void sharedContractsStayFrameworkFree() {
        // DTOs and published contracts must not leak cache or JWT libraries
        noClasses().that().resideInAnyPackage("..infra..", "..service.api..")
                .should().dependOnClassesThat().resideInAnyPackage(
                        "com.github.benmanes.caffeine..",
                        "io.jsonwebtoken..",
                        "org.springframework.web.."
                )
                .check(classes);
    }

    @Test
    void cacheStatsEndpointRequiresAdminRole() {
        classes().that().haveSimpleName("CacheStatsController")
                .should().beAnnotatedWith(PreAuthorize.class)
                .check(classes);
    }
}
