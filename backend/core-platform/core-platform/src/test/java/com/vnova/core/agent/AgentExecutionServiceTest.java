package com.vnova.core.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;

import com.vnova.core.agent.service.AgentExecutionService;
import com.vnova.core.execution.entity.ExecutionTraceEntity;
import com.vnova.core.execution.repository.ExecutionTraceRepository;
import com.vnova.core.execution.service.ExecutionRecorder;
import com.vnova.core.memory.repository.SessionRepository;

import reactor.core.publisher.Mono;

class AgentExecutionServiceTest {

    @Test
    void returnsExecutionStatusWhenTenantMatchesTraceTenant() {
        ExecutionRecorder executionRecorder = mock(ExecutionRecorder.class);
        SessionRepository sessionRepository = mock(SessionRepository.class);
        ExecutionTraceRepository traceRepository = mock(ExecutionTraceRepository.class);
        AgentRegistry agentRegistry = new AgentRegistry(java.util.List.of(new TestAgent()));
        AgentExecutionService service = new AgentExecutionService(
                executionRecorder, sessionRepository, traceRepository, agentRegistry);

        UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000000");
        ExecutionTraceEntity trace = new ExecutionTraceEntity();
        trace.setExecutionId("exec-123");
        trace.setTenantId(tenantId);

        when(traceRepository.findByExecutionId("exec-123")).thenReturn(Mono.just(trace));

        ExecutionTraceEntity result = service.getExecutionStatus("exec-123")
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(
                        new TestingAuthenticationToken(tenantId.toString(), "n/a", "ROLE_USER")))
                .block();

        assertEquals("exec-123", result.getExecutionId());
    }

    @Test
    void rejectsExecutionStatusWhenTenantDoesNotMatchTraceTenant() {
        ExecutionRecorder executionRecorder = mock(ExecutionRecorder.class);
        SessionRepository sessionRepository = mock(SessionRepository.class);
        ExecutionTraceRepository traceRepository = mock(ExecutionTraceRepository.class);
        AgentRegistry agentRegistry = new AgentRegistry(java.util.List.of(new TestAgent()));
        AgentExecutionService service = new AgentExecutionService(
                executionRecorder, sessionRepository, traceRepository, agentRegistry);

        ExecutionTraceEntity trace = new ExecutionTraceEntity();
        trace.setExecutionId("exec-456");
        trace.setTenantId(UUID.fromString("00000000-0000-0000-0000-000000000000"));

        when(traceRepository.findByExecutionId("exec-456")).thenReturn(Mono.just(trace));

        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> service.getExecutionStatus("exec-456")
                        .contextWrite(ReactiveSecurityContextHolder.withAuthentication(
                                new TestingAuthenticationToken(
                                        "99999999-9999-9999-9999-999999999999", "n/a", "ROLE_USER")))
                        .block());

        assertEquals("Execution not found", error.getMessage());
    }

    @AgentIdentifier("test.execution-service-agent")
    @AgentMetadata(
            name = "Execution Service Test Agent",
            version = "1.0.0",
            description = "Provides registry coverage for the execution service test.",
            goal = "Support status lookup tests without touching production agents."
    )
    private static final class TestAgent implements PlatformAgent<String, String> {

        @Override
        public boolean supports(String command) {
            return true;
        }

        @Override
        public String execute(String command) {
            return command;
        }
    }
}
