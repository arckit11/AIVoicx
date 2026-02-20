package com.vnova.core.bootstrap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.stereotype.Component;

/**
 * Fail-fast guard that prevents the application from starting if no
 * Spring profile is explicitly activated.
 *
 * <p>
 * Listens on {@link ApplicationStartedEvent}, which fires after the
 * context is fully refreshed but before {@code ApplicationReadyEvent}.
 * This ensures the guard executes before the application becomes
 * usable.
 * </p>
 */
@Component
public class ProfileGuard {

    private static final Logger log = LoggerFactory.getLogger(ProfileGuard.class);

    private final ConfigurableEnvironment environment;

    public ProfileGuard(ConfigurableEnvironment environment) {
        this.environment = environment;
    }

    @EventListener(ApplicationStartedEvent.class)
    public void enforceActiveProfile() {
        String[] activeProfiles = environment.getActiveProfiles();

        if (activeProfiles.length == 0) {
            String message = """

                    ===========================================================
                     FATAL: No active Spring profile detected.
                    ===========================================================
                     The vNova Core Platform requires an explicit profile to
                     start. Set one of: local, dev, staging, prod

                     How to fix:
                       JVM arg  : -Dspring.profiles.active=dev
                       Env var  : SPRING_PROFILES_ACTIVE=prod
                       Docker   : ENV SPRING_PROFILES_ACTIVE=staging
                    ===========================================================
                    """;

            log.error(message);
            throw new IllegalStateException(
                    "No active Spring profile set. Use -Dspring.profiles.active=<profile> "
                            + "or set SPRING_PROFILES_ACTIVE environment variable. "
                            + "Allowed profiles: local, dev, staging, prod.");
        }
    }
}
