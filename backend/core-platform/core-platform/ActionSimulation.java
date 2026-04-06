import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vnova.core.agent.AgentExecutionProperties;
import com.vnova.core.agent.AgentExecutionRunner;
import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.execution.ActionExecutionService;
import com.voixnova.core.actions.execution.ActionResponseBuilder;
import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.handler.ActionHandler;
import com.voixnova.core.actions.schema.ActionPayloadSchemaRegistry;
import com.voixnova.core.actions.validation.ActionPayloadValidationService;
import com.voixnova.core.actions.validation.ActionValidationService;

public class ActionSimulation {
    public static void main(String[] args) {
        String scenario = args.length == 0 ? "success" : args[0];
        ObjectMapper objectMapper = new ObjectMapper();

        ActionHandler handler = new ActionHandler() {
            @Override
            public boolean supports(ActionType actionType) {
                return actionType == ActionType.ORDER_STATUS;
            }

            @Override
            public Object handle(ActionRequest request) {
                String orderId = String.valueOf(request.getPayload().get("order_id"));
                if ("ORD-SLOW".equals(orderId)) {
                    try {
                        Thread.sleep(500);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
                if ("ORD-FAIL".equals(orderId)) {
                    throw new IllegalStateException("Simulated downstream failure");
                }
                return Map.of(
                        "order_id", orderId,
                        "status", "SHIPPED",
                        "message", "Order found");
            }
        };

        ActionExecutionService service = new ActionExecutionService(
                new ActionValidationService(),
                new ActionPayloadValidationService(new ActionPayloadSchemaRegistry()),
                new ActionResponseBuilder(objectMapper),
                List.of(handler),
                null,
                objectMapper,
                jakarta.validation.Validation.buildDefaultValidatorFactory().getValidator(),
                buildRunnerFromEnvironment());

        ActionRequest request = null;

        switch (scenario) {
            case "success" -> {
                request = new ActionRequest();
                request.setAction("ORDER_STATUS");
                request.setPayload(Map.of("order_id", "ORD-1001"));
            }
            case "validation-failure" -> {
                request = new ActionRequest();
                request.setAction("ORDER_STATUS");
                request.setPayload(Map.of("order_id", 42));
            }
            case "execution-failure" -> {
                request = new ActionRequest();
                request.setAction("ORDER_STATUS");
                request.setPayload(Map.of("order_id", "ORD-FAIL"));
            }
            case "timeout" -> {
                request = new ActionRequest();
                request.setAction("ORDER_STATUS");
                request.setPayload(Map.of("order_id", "ORD-SLOW"));
            }
            case "null-request" -> request = null;
            case "blank-action" -> {
                request = new ActionRequest();
                request.setAction(" ");
                request.setPayload(Map.of("order_id", "ORD-1001"));
            }
            case "missing-payload" -> {
                request = new ActionRequest();
                request.setAction("ORDER_STATUS");
                request.setPayload(null);
            }
            default -> throw new InvalidActionException(
                    "Unknown scenario. Use one of: success, validation-failure, execution-failure, timeout, null-request, blank-action, missing-payload");
        }

        System.out.println("INPUT");
        System.out.println("scenario=" + scenario);
        System.out.println("action=" + (request == null ? null : request.getAction()));
        System.out.println("payload=" + (request == null ? null : request.getPayload()));
        System.out.println();
        System.out.println("OUTPUT");

        try {
            ActionExecutionResponse response = service.executePipeline(request);
            System.out.println(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(toPrintable(response)));
        } catch (Exception ex) {
            Map<String, Object> error = Map.of(
                    "exceptionType", ex.getClass().getSimpleName(),
                    "message", ex.getMessage());
            try {
                System.out.println(objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(error));
            } catch (Exception jsonEx) {
                System.out.println(error);
            }
        }
    }

    private static Map<String, Object> toPrintable(ActionExecutionResponse response) {
        Map<String, Object> printable = new LinkedHashMap<>();
        printable.put("status", response.status());
        printable.put("action", response.action());
        printable.put("data", response.data());
        printable.put("errorCode", response.errorCode());
        printable.put("errorMessage", response.errorMessage());
        printable.put("timestamp", response.timestamp() == null ? null : response.timestamp().toString());
        return printable;
    }

    private static AgentExecutionRunner buildRunnerFromEnvironment() {
        AgentExecutionProperties properties = new AgentExecutionProperties();
        String timeoutMs = System.getenv("VNOVA_AGENT_EXECUTION_TIMEOUT_MS");
        if (timeoutMs != null && !timeoutMs.isBlank()) {
            properties.setExecutionTimeoutMs(Long.parseLong(timeoutMs));
        }
        return new AgentExecutionRunner(properties);
    }
}
