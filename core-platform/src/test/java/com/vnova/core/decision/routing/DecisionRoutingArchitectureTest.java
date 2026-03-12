package com.vnova.core.decision.routing;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Architecture tests that enforce routing boundaries:
 * routing code must not depend on raw AI contracts or JSON parsing.
 */
class DecisionRoutingArchitectureTest {

    private static JavaClasses coreClasses;

    @BeforeAll
    static void importClasses() {
        coreClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.vnova.core");
    }

    @Test
    @DisplayName("Routing layer must not depend on raw IntentRequest DTO")
    void routingMustNotDependOnIntentRequest() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.vnova.core.decision.routing..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.vnova.core.decision.intent.dto.IntentRequest")
                .because("Routing must accept only DecisionIntent, not raw AI DTOs.");

        rule.check(coreClasses);
    }

    @Test
    @DisplayName("Routing layer must not depend on shared IntentPayload contract")
    void routingMustNotDependOnIntentPayload() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.vnova.core.decision.routing..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.vnova.contracts.decision.intent.IntentPayload")
                .because("Raw AI contracts must be handled at the interpretation boundary only.");

        rule.check(coreClasses);
    }

    @Test
    @DisplayName("Routing layer must not depend on ObjectMapper")
    void routingMustNotDependOnObjectMapper() {
        ArchRule rule = noClasses()
                .that().resideInAPackage("com.vnova.core.decision.routing..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.fasterxml.jackson.databind.ObjectMapper")
                .because("Routing must not parse JSON; it must operate on normalized deterministic inputs.");

        rule.check(coreClasses);
    }
}

