package com.vnova.core.llm;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/**
 * Architecture tests that enforce centralized LLM access.
 *
 * <h3>Rules enforced</h3>
 * <ol>
 * <li>Only code inside {@code com.vnova.core.llm..} may reference
 * {@code LLMAdapter} or the internal package.</li>
 * <li>No code outside {@code com.vnova.core.llm..} may import
 * provider SDK packages (e.g. Google AI, OpenAI client libs).</li>
 * <li>The internal package must not leak beyond the LLM layer.</li>
 * </ol>
 *
 * <p>
 * These tests run during the normal {@code mvn test} phase and will
 * <b>fail the build</b> if a developer accidentally bypasses the
 * abstraction layer.
 * </p>
 */
class LLMArchitectureTest {

    private static JavaClasses coreClasses;

    @BeforeAll
    static void importClasses() {
        coreClasses = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.vnova.core");
    }

    // ── Rule 1: LLMAdapter is internal to the LLM layer ─────────

    @Test
    @DisplayName("Only LLM layer may access LLMAdapter")
    void onlyLlmLayerMayAccessAdapter() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackage("com.vnova.core.llm..")
                .should().dependOnClassesThat()
                .haveFullyQualifiedName("com.vnova.contracts.llm.LLMAdapter")
                .because("Platform components must use LLMService, not LLMAdapter directly. "
                        + "See com.vnova.core.llm.package-info for guidance.");

        rule.check(coreClasses);
    }

    // ── Rule 2: Internal package must not leak ───────────────────

    @Test
    @DisplayName("Internal LLM classes must not be accessed outside the LLM package")
    void internalPackageMustNotLeak() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackage("com.vnova.core.llm..")
                .should().dependOnClassesThat()
                .resideInAPackage("com.vnova.core.llm.internal..")
                .because("DefaultLLMService and LLMAdapterFactory are internal. "
                        + "Inject LLMService instead.");

        rule.check(coreClasses);
    }

    // ── Rule 3: No direct provider SDK usage outside LLM layer ──

    @Test
    @DisplayName("No direct Google AI SDK usage outside LLM layer")
    void noDirectGoogleAiSdkUsageOutsideLlm() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackage("com.vnova.core.llm..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.google.cloud.aiplatform..",
                        "com.google.ai.generativelanguage..")
                .because("Direct Google AI SDK usage must go through LLMAdapter.");

        rule.check(coreClasses);
    }

    @Test
    @DisplayName("No direct OpenAI SDK usage outside LLM layer")
    void noDirectOpenAiSdkUsageOutsideLlm() {
        ArchRule rule = noClasses()
                .that().resideOutsideOfPackage("com.vnova.core.llm..")
                .should().dependOnClassesThat()
                .resideInAnyPackage(
                        "com.theokanning.openai..",
                        "com.openai..")
                .because("Direct OpenAI SDK usage must go through LLMAdapter.");

        rule.check(coreClasses);
    }
}
