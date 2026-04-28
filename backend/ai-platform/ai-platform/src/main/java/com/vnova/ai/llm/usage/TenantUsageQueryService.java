package com.vnova.ai.llm.usage;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class TenantUsageQueryService {

    private static final String SUMMARY_SQL = """
            select tenant_id,
                   provider,
                   model,
                   sum(prompt_tokens) as prompt_tokens,
                   sum(completion_tokens) as completion_tokens,
                   sum(total_tokens) as total_tokens,
                   sum(estimated_cost) as total_cost
            from llm_usage
            where tenant_id = :tenantId
              and captured_at between :from and :to
            group by tenant_id, provider, model
            order by sum(estimated_cost) desc
            """;

    private final DatabaseClient databaseClient;

    protected TenantUsageQueryService() {
        this.databaseClient = null;
    }

    public TenantUsageQueryService(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
    }

    public Mono<List<TenantModelUsageView>> summarizeByTenantAndModelReactive(
            String tenantId,
            Instant from,
            Instant to
    ) {
        if (databaseClient == null) {
            return Mono.error(new IllegalStateException("DatabaseClient is not configured"));
        }
        return databaseClient.sql(SUMMARY_SQL)
                .bind("tenantId", tenantId)
                .bind("from", from)
                .bind("to", to)
                .map((row, metadata) -> new TenantModelUsageView(
                        row.get("tenant_id", String.class),
                        row.get("provider", String.class),
                        row.get("model", String.class),
                        longValue(row.get("prompt_tokens")),
                        longValue(row.get("completion_tokens")),
                        longValue(row.get("total_tokens")),
                        row.get("total_cost", BigDecimal.class)
                ))
                .all()
                .collectList();
    }

    public List<TenantModelUsageView> summarizeByTenantAndModel(String tenantId, Instant from, Instant to) {
        return summarizeByTenantAndModelReactive(tenantId, from, to).toFuture().join();
    }

    private Long longValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0L;
    }
}
