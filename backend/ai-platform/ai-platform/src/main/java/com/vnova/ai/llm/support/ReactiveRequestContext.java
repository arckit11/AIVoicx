package com.vnova.ai.llm.support;

import org.springframework.web.server.ServerWebExchange;
import reactor.util.context.Context;
import reactor.util.context.ContextView;

public final class ReactiveRequestContext {

    public static final String EXCHANGE_ATTRIBUTE = RequestContext.class.getName();
    public static final String REACTOR_CONTEXT_KEY = RequestContext.class.getName();

    private ReactiveRequestContext() {
    }

    public static void attach(ServerWebExchange exchange, RequestContext requestContext) {
        exchange.getAttributes().put(EXCHANGE_ATTRIBUTE, requestContext);
    }

    public static RequestContext fromExchange(ServerWebExchange exchange) {
        Object value = exchange.getAttribute(EXCHANGE_ATTRIBUTE);
        return value instanceof RequestContext requestContext ? requestContext : null;
    }

    public static RequestContext fromContextView(ContextView contextView) {
        if (!contextView.hasKey(REACTOR_CONTEXT_KEY)) {
            return null;
        }
        Object value = contextView.get(REACTOR_CONTEXT_KEY);
        return value instanceof RequestContext requestContext ? requestContext : null;
    }

    public static Context write(RequestContext requestContext) {
        return Context.of(REACTOR_CONTEXT_KEY, requestContext);
    }
}
