package com.vnova.core.filter;

import com.vnova.observability.logging.LogConstants;
import org.reactivestreams.Subscription;
import org.slf4j.MDC;
import reactor.core.CoreSubscriber;
import reactor.util.context.Context;

/**
 * Reactor CoreSubscriber wrapper that copies tenant MDC keys from Reactor
 * Context
 * into SLF4J MDC on every onNext/onError/onComplete/onSubscribe.
 *
 * <p>
 * This is required because MDC is ThreadLocal-based and Reactor may execute
 * operators on different threads. Without this lifter, downstream operators
 * lose
 * MDC entries set by the filter.
 * </p>
 *
 * <p>
 * Only lifts known keys (tenantId, sessionId) — avoids unbounded MDC pollution.
 * </p>
 *
 * @param <T> the element type
 */
final class MdcContextLifter<T> implements CoreSubscriber<T> {

    // Keys to propagate from Reactor Context → MDC
    private static final String[] MDC_KEYS = {
            LogConstants.TENANT_ID,
            LogConstants.SESSION_ID
    };

    private final CoreSubscriber<T> delegate;

    MdcContextLifter(CoreSubscriber<T> delegate) {
        this.delegate = delegate;
    }

    @Override
    public Context currentContext() {
        return delegate.currentContext();
    }

    @Override
    public void onSubscribe(Subscription s) {
        copyToMdc(delegate.currentContext());
        delegate.onSubscribe(s);
    }

    @Override
    public void onNext(T t) {
        copyToMdc(delegate.currentContext());
        delegate.onNext(t);
    }

    @Override
    public void onError(Throwable throwable) {
        copyToMdc(delegate.currentContext());
        delegate.onError(throwable);
    }

    @Override
    public void onComplete() {
        copyToMdc(delegate.currentContext());
        delegate.onComplete();
    }

    /**
     * Copies known MDC keys from Reactor Context into MDC.
     * Removes keys from MDC if not present in Context — prevents stale values.
     */
    private void copyToMdc(Context context) {
        for (String key : MDC_KEYS) {
            if (context.hasKey(key)) {
                MDC.put(key, context.get(key));
            } else {
                MDC.remove(key);
            }
        }
    }
}
