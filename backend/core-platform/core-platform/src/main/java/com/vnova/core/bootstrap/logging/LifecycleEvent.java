package com.vnova.core.bootstrap.logging;

/**
 * Lifecycle event types for platform boot/shutdown logging.
 *
 * <p>
 * Used to tag structured lifecycle log entries so operators can easily
 * filter and distinguish lifecycle events from regular application logs.
 * </p>
 */
public enum LifecycleEvent {

    /** Emitted once after full application initialization. */
    SYSTEM_START,

    /** Emitted during application shutdown/termination. */
    SYSTEM_STOP
}
