package com.vnova.core.bootstrap;

import com.vnova.core.bootstrap.EnvironmentType;
import com.vnova.core.bootstrap.properties.PlatformProperties;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Collections;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that {@link PlatformProperties} rejects invalid
 * or missing {@code vnova.platform.environment} values.
 *
 * <p>
 * These tests do NOT start a full Spring context — they use the
 * {@link Binder} API directly for fast, isolated validation of the
 * binding and constraint logic.
 * </p>
 */
class PlatformPropertiesValidationTest {

        // ---------------------------------------------------------------
        // Happy-path: valid values bind correctly
        // ---------------------------------------------------------------

        @Test
        void validEnvironmentBindsSuccessfully() {
                for (String value : new String[] { "local", "dev", "staging", "prod" }) {
                        var source = new MapConfigurationPropertySource(
                                        Map.of("vnova.platform.environment", value));
                        var binder = new Binder(source);

                        PlatformProperties props = binder.bindOrCreate(
                                        "vnova.platform", PlatformProperties.class);

                        assertNotNull(props.getEnvironment(),
                                        "Environment should bind for value: " + value);
                }
        }

        @Test
        void caseInsensitiveEnvironmentBindsSuccessfully() {
                for (String value : new String[] { "LOCAL", "Dev", "STAGING", "Prod" }) {
                        var source = new MapConfigurationPropertySource(
                                        Map.of("vnova.platform.environment", value));
                        var binder = new Binder(source);

                        PlatformProperties props = binder.bindOrCreate(
                                        "vnova.platform", PlatformProperties.class);

                        assertNotNull(props.getEnvironment(),
                                        "Environment should bind case-insensitively for value: " + value);
                }
        }

        @Test
        void enumValueMatchesExpected() {
                var source = new MapConfigurationPropertySource(
                                Map.of("vnova.platform.environment", "prod"));
                var binder = new Binder(source);

                PlatformProperties props = binder.bindOrCreate(
                                "vnova.platform", PlatformProperties.class);

                assertEquals(EnvironmentType.PROD, props.getEnvironment(),
                                "vnova.platform.environment=prod must bind to Environment.PROD");
        }

        // ---------------------------------------------------------------
        // Fail-fast: invalid / missing values cause BindException
        // ---------------------------------------------------------------

        @Test
        void invalidEnvironmentRejectedByBinder() {
                var source = new MapConfigurationPropertySource(
                                Map.of("vnova.platform.environment", "banana"));
                var binder = new Binder(source);

                assertThrows(BindException.class,
                                () -> binder.bindOrCreate("vnova.platform", PlatformProperties.class),
                                "An invalid environment value should cause a BindException");
        }

        @Test
        void typoEnvironmentRejectedByBinder() {
                var source = new MapConfigurationPropertySource(
                                Map.of("vnova.platform.environment", "prodd"));
                var binder = new Binder(source);

                assertThrows(BindException.class,
                                () -> binder.bindOrCreate("vnova.platform", PlatformProperties.class),
                                "A typo in environment value should cause a BindException");
        }

        @Test
        void missingEnvironmentResultsInNullField() {
                // When no vnova.platform.environment key exists, bindOrCreate
                // creates a default PlatformProperties with environment = null.
                // The @NotNull constraint fires during Spring's validation phase
                // (not during raw Binder usage), so here we verify the field is
                // null — proving that @NotNull is the only safety net.
                var source = new MapConfigurationPropertySource(Collections.emptyMap());
                var binder = new Binder(source);

                PlatformProperties props = binder.bindOrCreate(
                                "vnova.platform", PlatformProperties.class);

                assertNull(props.getEnvironment(),
                                "Missing vnova.platform.environment must result in null — "
                                                + "@NotNull validation will reject this at Spring startup");
        }

        @Test
        void emptyStringEnvironmentResultsInNullField() {
                // Spring Boot's binder converts an empty string to null for enum
                // types — it does NOT throw a BindException. The @NotNull constraint
                // on the field catches this during Spring's validation phase.
                var source = new MapConfigurationPropertySource(
                                Map.of("vnova.platform.environment", ""));
                var binder = new Binder(source);

                PlatformProperties props = binder.bindOrCreate(
                                "vnova.platform", PlatformProperties.class);

                assertNull(props.getEnvironment(),
                                "Empty string should convert to null for enum — "
                                                + "@NotNull validation will reject this at Spring startup");
        }
}
