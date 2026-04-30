package com.vnova.core.config;

import org.reactivestreams.Publisher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.r2dbc.R2dbcProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import com.vnova.core.authorization.RequestContext;

import io.r2dbc.pool.PoolingConnectionFactoryProvider;
import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryMetadata;
import io.r2dbc.spi.ConnectionFactoryOptions;
import reactor.core.publisher.Mono;

/**
 * Ensures the tenant ID is set for each R2DBC connection so RLS policies work.
 */
@Configuration
public class R2dbcTenantConfig {

    private static final String REQUEST_CONTEXT_KEY = "vnova.request.context";
    private static final String DEFAULT_TENANT_ID = "00000000-0000-0000-0000-000000000001";

    @Bean(name = "baseConnectionFactory")
    public ConnectionFactory baseConnectionFactory(R2dbcProperties properties) {
        String url = properties.getUrl();
        R2dbcProperties.Pool pool = properties.getPool();
        boolean poolEnabled = pool != null && pool.isEnabled();

        if (poolEnabled && url != null && !url.startsWith("r2dbc:pool:")) {
            url = url.replaceFirst("r2dbc:", "r2dbc:pool:");
        }

        ConnectionFactoryOptions baseOptions = ConnectionFactoryOptions.parse(url);
        ConnectionFactoryOptions.Builder builder = baseOptions.mutate();

        if (properties.getUsername() != null) {
            builder.option(ConnectionFactoryOptions.USER, properties.getUsername());
        }
        if (properties.getPassword() != null) {
            builder.option(ConnectionFactoryOptions.PASSWORD, properties.getPassword());
        }

        if (poolEnabled) {
            int initialSize = pool.getInitialSize();
            if (initialSize > 0) {
                builder.option(PoolingConnectionFactoryProvider.INITIAL_SIZE, initialSize);
            }

            int maxSize = pool.getMaxSize();
            if (maxSize > 0) {
                builder.option(PoolingConnectionFactoryProvider.MAX_SIZE, maxSize);
            }
        }

        return ConnectionFactories.get(builder.build());
    }

    @Bean
    @Primary
    public ConnectionFactory tenantAwareConnectionFactory(
            @Qualifier("baseConnectionFactory") ConnectionFactory delegate) {
        return new ConnectionFactory() {
            @Override
            public Publisher<? extends Connection> create() {
                return Mono.deferContextual(ctxView -> {
                    String resolvedTenantId = DEFAULT_TENANT_ID;
                    if (ctxView.hasKey(REQUEST_CONTEXT_KEY)) {
                        RequestContext ctx = ctxView.get(REQUEST_CONTEXT_KEY);
                        if (ctx != null && ctx.tenantId() != null && !ctx.tenantId().isBlank()) {
                            resolvedTenantId = ctx.tenantId();
                        }
                    }

                    final String tenantId = resolvedTenantId;
                    return Mono.from(delegate.create())
                            .flatMap(conn -> Mono.from(conn.createStatement(
                                            "SELECT set_config('app.tenant_id', $1, false)")
                                    .bind(0, tenantId)
                                    .execute())
                                    .thenReturn(conn));
                });
            }

            @Override
            public ConnectionFactoryMetadata getMetadata() {
                return delegate.getMetadata();
            }
        };
    }
}
