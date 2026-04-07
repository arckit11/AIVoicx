package com.voixnova.core.actions.execution;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import com.vnova.core.CorePlatformApplication;
import com.vnova.core.logging.AuditEvent;
import com.vnova.core.logging.AuditEventRepository;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogRepository;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.dto.ActionRequest;

@SpringBootTest(
        classes = CorePlatformApplication.class,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none"
        })
@ActiveProfiles("test")
class ActionExecutionPersistenceIntegrationTest {

    @Autowired
    private ActionExecutionService actionExecutionService;

    @Autowired
    private ExecutionStepLogRepository executionStepLogRepository;

    @Autowired
    private AuditEventRepository auditEventRepository;

    @Test
    void executePipeline_persistsExecutionStepAndAuditEvent() {
        String sessionId = "it-session-" + UUID.randomUUID();
        String executionId = "it-exec-" + UUID.randomUUID();
        String agentId = "it-agent-" + UUID.randomUUID();

        ActionRequest request = new ActionRequest();
        request.setAction("ORDER_STATUS");
        request.setSessionId(sessionId);
        request.setExecutionId(executionId);
        request.setAgentId(agentId);
        request.setPayload(java.util.Map.of("order_id", "ORD-1001"));

        ActionExecutionResponse response = actionExecutionService.executePipeline(request);

        List<ExecutionStepLog> steps = executionStepLogRepository.findByExecutionIdOrderByStepNumberAsc(executionId)
                .collectList()
                .block();
        List<AuditEvent> auditEvents = auditEventRepository.findByExecutionIdOrderByTimestampAsc(executionId)
                .collectList()
                .block();

        System.out.println("ACTION_PERSISTENCE_TEST");
        System.out.println("sessionId=" + sessionId);
        System.out.println("executionId=" + executionId);
        System.out.println("agentId=" + agentId);

        assertNotNull(response);
        assertEquals("SUCCESS", response.status().name());
        assertNotNull(steps);
        assertFalse(steps.isEmpty());
        assertEquals(3, steps.size());
        assertEquals(executionId, steps.get(0).getExecutionId());
        assertEquals(sessionId, steps.get(0).getSessionId());
        assertEquals(agentId, steps.get(0).getAgentId());
        assertEquals("ORDER_STATUS", steps.get(0).getStepName());
        assertIterableEquals(
                List.of("INIT", "RUNNING", "COMPLETED"),
                steps.stream().map(ExecutionStepLog::getStatus).toList());
        assertIterableEquals(
                List.of(agentId, "OrderStatusActionHandler", "OrderStatusActionHandler"),
                steps.stream().map(ExecutionStepLog::getAgentId).toList());

        assertNotNull(auditEvents);
        assertFalse(auditEvents.isEmpty());
        assertEquals(3, auditEvents.size());
        assertEquals(executionId, auditEvents.get(0).getExecutionId());
        assertEquals(sessionId, auditEvents.get(0).getSessionId());
        assertEquals(agentId, auditEvents.get(0).getAgentId());
        assertEquals("ACTION", auditEvents.get(0).getEventCategory());
    }

    @Test
    void executePipeline_persistsFailedExecutionStatesForValidationFailure() {
        String sessionId = "it-session-" + UUID.randomUUID();
        String executionId = "it-exec-" + UUID.randomUUID();
        String agentId = "it-agent-" + UUID.randomUUID();

        ActionRequest request = new ActionRequest();
        request.setAction("ORDER_STATUS");
        request.setSessionId(sessionId);
        request.setExecutionId(executionId);
        request.setAgentId(agentId);
        request.setPayload(java.util.Map.of("order_id", 42));

        ActionExecutionResponse response = actionExecutionService.executePipeline(request);

        List<ExecutionStepLog> steps = executionStepLogRepository.findByExecutionIdOrderByStepNumberAsc(executionId)
                .collectList()
                .block();
        List<AuditEvent> auditEvents = auditEventRepository.findByExecutionIdOrderByTimestampAsc(executionId)
                .collectList()
                .block();

        System.out.println("ACTION_FAILURE_PERSISTENCE_TEST");
        System.out.println("sessionId=" + sessionId);
        System.out.println("executionId=" + executionId);
        System.out.println("agentId=" + agentId);

        assertNotNull(response);
        assertEquals("FAILURE", response.status().name());
        assertEquals("INVALID_PARAMETER_TYPE", response.errorCode());
        assertNotNull(steps);
        assertFalse(steps.isEmpty());
        assertEquals(2, steps.size());
        assertIterableEquals(
                List.of("INIT", "FAILED"),
                steps.stream().map(ExecutionStepLog::getStatus).toList());
        assertIterableEquals(
                List.of(agentId, agentId),
                steps.stream().map(ExecutionStepLog::getAgentId).toList());

        assertNotNull(auditEvents);
        assertFalse(auditEvents.isEmpty());
        assertEquals(2, auditEvents.size());
        assertIterableEquals(
                List.of("INIT", "FAILED"),
                auditEvents.stream().map(AuditEvent::getStatus).toList());
    }
}
