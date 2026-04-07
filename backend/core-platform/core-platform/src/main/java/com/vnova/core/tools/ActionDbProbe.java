package com.vnova.core.tools;

import java.util.Map;
import java.util.UUID;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import com.vnova.core.CorePlatformApplication;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.execution.ActionExecutionService;

public final class ActionDbProbe {

    private ActionDbProbe() {
    }

    public static void main(String[] args) {
        String scenario = args.length > 0 ? args[0] : "success";
        String sessionId = args.length > 1 ? args[1] : "probe-session-" + UUID.randomUUID();
        String executionId = args.length > 2 ? args[2] : "probe-execution-" + UUID.randomUUID();
        String agentId = args.length > 3 ? args[3] : "action-db-probe";
        String profile = args.length > 4 ? args[4] : "dev";

        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(CorePlatformApplication.class)
                .profiles(profile)
                .properties("spring.jpa.hibernate.ddl-auto=none")
                .web(WebApplicationType.NONE)
                .run()) {

            ActionExecutionService service = context.getBean(ActionExecutionService.class);
            ActionRequest request = new ActionRequest();
            request.setAction("ORDER_STATUS");
            request.setSessionId(sessionId);
            request.setExecutionId(executionId);
            request.setAgentId(agentId);

            switch (scenario) {
                case "success" -> request.setPayload(Map.of("order_id", "ORD-1001"));
                case "validation-failure" -> request.setPayload(Map.of("order_id", 42));
                case "execution-failure" -> request.setPayload(Map.of("order_id", "BAD-ORDER"));
                default -> throw new IllegalArgumentException(
                        "Unknown scenario. Use success, validation-failure, or execution-failure");
            }

            ActionExecutionResponse response = service.executePipeline(request);

            System.out.println("ACTION_DB_PROBE");
            System.out.println("scenario=" + scenario);
            System.out.println("sessionId=" + sessionId);
            System.out.println("executionId=" + executionId);
            System.out.println("agentId=" + agentId);
            System.out.println("profile=" + profile);
            System.out.println("responseStatus=" + response.status());
            System.out.println("responseAction=" + response.action());
            System.out.println("responseErrorCode=" + response.errorCode());
            System.out.println("responseErrorMessage=" + response.errorMessage());
            System.out.println("responseData=" + response.data());
        }
    }
}
