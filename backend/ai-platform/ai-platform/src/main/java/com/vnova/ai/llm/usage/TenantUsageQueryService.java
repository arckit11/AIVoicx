package com.vnova.ai.llm.usage;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class TenantUsageQueryService {

    @PersistenceContext
    private EntityManager entityManager;

    public List<TenantModelUsageView> summarizeByTenantAndModel(String tenantId, Instant from, Instant to) {
        String jpql = """
                select new com.vnova.ai.llm.usage.TenantModelUsageView(
                    u.tenantId,
                    u.provider,
                    u.model,
                    sum(u.promptTokens),
                    sum(u.completionTokens),
                    sum(u.totalTokens),
                    sum(u.estimatedCost)
                )
                from LlmUsageRecord u
                where u.tenantId = :tenantId
                  and u.capturedAt between :from and :to
                group by u.tenantId, u.provider, u.model
                order by sum(u.estimatedCost) desc
                """;

        return entityManager.createQuery(jpql, TenantModelUsageView.class)
                .setParameter("tenantId", tenantId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }
}
