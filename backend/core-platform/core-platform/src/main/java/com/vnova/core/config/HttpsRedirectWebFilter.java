package com.vnova.core.config;

import java.net.URI;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Profile("prod")
public class HttpsRedirectWebFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        URI uri = exchange.getRequest().getURI();
        String forwardedProto = exchange.getRequest().getHeaders().getFirst("X-Forwarded-Proto");
        boolean alreadyHttps = "https".equalsIgnoreCase(uri.getScheme())
                || "https".equalsIgnoreCase(forwardedProto);

        if (alreadyHttps) {
            return chain.filter(exchange);
        }

        String host = exchange.getRequest().getHeaders().getHost() != null
                ? exchange.getRequest().getHeaders().getHost().getHostString()
                : uri.getHost();
        String path = uri.getRawPath() == null ? "" : uri.getRawPath();
        String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
        URI redirectUri = URI.create("https://" + host + ":8443" + path + query);

        exchange.getResponse().setStatusCode(HttpStatus.PERMANENT_REDIRECT);
        exchange.getResponse().getHeaders().setLocation(redirectUri);
        return exchange.getResponse().setComplete();
    }
}
