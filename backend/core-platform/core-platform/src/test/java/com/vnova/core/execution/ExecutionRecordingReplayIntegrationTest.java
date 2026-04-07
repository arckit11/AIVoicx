package com.vnova.core.execution;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.ActiveProfiles;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.model.ExecutionContext;
import com.vnova.core.execution.repository.ExecutionTraceRepository;
import com.vnova.core.execution.service.ExecutionDebugger;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.execution.service.ExecutionReplay;
import com.vnova.core.logging.ExecutionStepLog;
import com.vnova.core.logging.ExecutionStepLogRepository;

import reactor.test.StepVerifier;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Execution Recording & Replay Integration Tests")
class ExecutionRecordingReplayIntegrationTest {

    @Autowired
    private ExecutionRecorder executionRecorder;

    @Autowired
    private ExecutionReplay executionReplay;

    @Autowired
    private ExecutionDebugger executionDebugger;

    @Autowired
    private ExecutionTraceRepository traceRepository;

    @Autowired
    private ExecutionStepLogRepository stepRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DatabaseClient databaseClient;

    private UUID tenantId;
    private UUID userId;
    private String sessionId;
    private String executionId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        sessionId = "session_" + System.currentTimeMillis();
        executionId = "exec_" + System.currentTimeMillis();

        String slug = "tenant-" + tenantId;
        String externalId = "user-" + userId;

        databaseClient.sql("""
                INSERT INTO tenants (id, name, slug, plan, active)
                VALUES (:id, :name, :slug, 'test', TRUE)
                ON CONFLICT (id) DO NOTHING
                """)
                .bind("id", tenantId)
                .bind("name", "Integration Test Tenant")
                .bind("slug", slug)
                .fetch()
                .rowsUpdated()
                .block();

        databaseClient.sql("""
                INSERT INTO users (id, tenant_id, external_id, display_name)
                VALUES (:id, :tenantId, :externalId, :displayName)
                ON CONFLICT (tenant_id, external_id) DO NOTHING
                """)
                .bind("id", userId)
                .bind("tenantId", tenantId)
                .bind("externalId", externalId)
                .bind("displayName", "Integration Test User")
                .fetch()
                .rowsUpdated()
                .block();
    }

    @Test
    @DisplayName("Should record execution trace on start")
    void testRecordingStart() {
        executionRecorder
                .startRecording(executionId, sessionId, tenantId, userId)
                .as(StepVerifier::create)
                .assertNext(trace -> {
                    assert trace.getExecutionId().equals(executionId);
                    assert trace.getSessionId().equals(sessionId);
                    assert trace.getStatus().equals("RECORDING");
                    assert trace.getTotalSteps() == 0;
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Should record individual execution steps")
    void testRecordingStep() {
        executionRecorder.startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(
                executionId,
                sessionId,
                "AGENT_1",
                1,
                "PROMPT_GENERATION",
                "SUCCESS",
                "{\"prompt\": \"What products do you have?\"}",
                "{\"content\": \"We have shoes and shirts.\"}",
                null);

        List<ExecutionStepLog> steps = stepRepository.findByExecutionIdOrderByStepNumberAsc(executionId)
                .collectList()
                .block();
        assert steps.size() == 1;
        assert steps.get(0).getStepName().equals("PROMPT_GENERATION");
        assert steps.get(0).getStatus().equals("SUCCESS");
    }

    @Test
    @DisplayName("Should complete execution trace with aggregated statistics")
    void testCompletionWithStatistics() {
        executionRecorder.startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 1, "STEP_1", "SUCCESS", "{}", "{}", null);
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 2, "STEP_2", "SUCCESS", "{}", "{}", null);
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 3, "STEP_3", "FAILED", "{}", null,
                "Timeout error");

        executionRecorder.completeRecording(executionId, 3, 2, 1).as(StepVerifier::create)
                .assertNext(trace -> {
                    assert trace.getStatus().equals("COMPLETED");
                    assert trace.getTotalSteps() == 3;
                    assert trace.getCompletedSteps() == 2;
                    assert trace.getFailedSteps() == 1;
                    assert trace.getCompletedAt() != null;
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("Should reconstruct execution context from recorded steps")
    void testContextReconstruction() {
        ExecutionTraceEntity trace = executionRecorder
                .startRecording(executionId, sessionId, tenantId, userId).block();

        String inputJson = objectMapper.createObjectNode().put("step", "analyze").put("data", "test_data").toString();
        String outputJson = objectMapper.createObjectNode().put("result", "success").put("value", 42).toString();

        executionRecorder.recordStep(
                executionId, sessionId, "AGENT_1", 1, "ANALYSIS", "SUCCESS",
                inputJson, outputJson, null);

        ExecutionContext context = executionReplay.reconstructExecutionContext(trace);

        assert context.getExecutionId().equals(executionId);
        assert context.getSessionId().equals(sessionId);
        assert context.getStepResults().size() > 0;
    }

    @Test
    @DisplayName("Should replay execution and mark as replayed")
    void testReplayExecution() {
        ExecutionTraceEntity trace = executionRecorder
                .startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(
                executionId, sessionId, "AGENT_1", 1, "STEP_1", "SUCCESS", "{}", "{}", null);

        executionRecorder.completeRecording(executionId, 1, 1, 0).block();

        trace = traceRepository.findByExecutionId(executionId).block();

        executionReplay.replayExecution(trace).as(StepVerifier::create)
                .assertNext(context -> {
                    assert context != null;
                    assert context.getExecutionId().equals(executionId);
                })
                .verifyComplete();

        ExecutionTraceEntity replayed = traceRepository.findByExecutionId(executionId).block();
        assert replayed.getStatus().equals("REPLAYED");
        assert replayed.getReplayedAt() != null;
    }

    @Test
    @DisplayName("Should analyze execution failures")
    void testAnalyzeFailures() {
        executionRecorder.startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 1, "STEP_1", "SUCCESS", "{}", "{}", null);
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 2, "STEP_2", "FAILED", "{}", null,
                "Database connection timeout");
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 3, "STEP_3", "FAILED", "{}", null,
                "Retry limit exceeded");

        List<ExecutionStepLog> failures = executionDebugger.analyzeFailures(executionId);

        assert failures.size() == 2;
        assert failures.stream().allMatch(f -> "FAILED".equals(f.getStatus()));
    }

    @Test
    @DisplayName("Should provide debug summary with statistics")
    void testDebugSummary() {
        ExecutionTraceEntity trace = executionRecorder
                .startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 1, "STEP_1", "SUCCESS", "{}", "{}", null);
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 2, "STEP_2", "FAILED", "{}", null,
                "Error details");

        executionRecorder.completeRecording(executionId, 2, 1, 1).block();
        trace = traceRepository.findByExecutionId(executionId).block();

        String summary = executionDebugger.getDebugSummary(trace);

        assert summary.contains(executionId);
        assert summary.contains("Total Steps: 2");
        assert summary.contains("Failed: 1");
        assert summary.contains("STEP_2");
    }

    @Test
    @DisplayName("Should inspect execution context at specific step")
    void testInspectAtStep() {
        ExecutionTraceEntity trace = executionRecorder
                .startRecording(executionId, sessionId, tenantId, userId).block();

        for (int i = 1; i <= 5; i++) {
            executionRecorder.recordStep(
                    executionId, sessionId, "AGENT_1", i, "STEP_" + i, "SUCCESS",
                    "{\"step_number\": " + i + "}", "{\"result\": " + i + "}", null);
        }

        ExecutionContext contextAtStep3 = executionReplay.getContextAtStep(trace, 3);

        assert contextAtStep3.getCurrentStepNumber() == 3;
        assert contextAtStep3.getStepResults().size() <= 3;
    }

    @Test
    @DisplayName("Should retrieve step sequence for debugging")
    void testRetrieveStepSequence() {
        executionRecorder.startRecording(executionId, sessionId, tenantId, userId).block();

        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 1, "STEP_1", "SUCCESS", "{}", "{}", null);
        executionRecorder.recordStep(executionId, sessionId, "AGENT_1", 2, "STEP_2", "SUCCESS", "{}", "{}", null);

        List<ExecutionStepLog> steps = executionDebugger.getStepSequence(executionId);

        assert steps.size() == 2;
        assert steps.get(0).getStepNumber() == 1;
        assert steps.get(1).getStepNumber() == 2;
    }
}
