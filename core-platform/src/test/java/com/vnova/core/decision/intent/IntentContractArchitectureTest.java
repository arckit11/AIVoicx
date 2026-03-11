package com.vnova.core.decision.intent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Architecture tests that prevent raw AI intent contracts from leaking into routing/execution code.
 */
class IntentContractArchitectureTest {

    private static JavaClasses coreClasses;

    @BeforeAll
    static void importClasses() {
        coreClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.vnova.core");
    }

    @Test
    @DisplayName("Only decision intent layer may depend on IntentPayload")
    void intentPayloadMustNotLeakOutsideDecisionIntentLayer() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackage("com.vnova.core.decision.intent..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.vnova.contracts.decision.intent.IntentPayload")
                .because("Raw AI contracts must be handled at the decision boundary only; downstream must use normalized forms.");

        rule.check(coreClasses);
    }
}

