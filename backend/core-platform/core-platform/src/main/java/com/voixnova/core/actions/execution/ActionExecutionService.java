package com.voixnova.core.actions.execution;

import com.voixnova.core.actions.ActionType;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.exception.InvalidActionException;
import com.voixnova.core.actions.handler.ActionHandler;
import com.voixnova.core.actions.validation.ActionPayloadValidationService;
import com.voixnova.core.actions.validation.ActionValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Service representing the action execution pipeline.
 *
 * <p>Pipeline steps (in order):</p>
 * <ol>
 *   <li>Validate the action string against known {@link ActionType} values</li>
 *   <li>Convert the action string to an {@link ActionType} enum constant</li>
 *   <li>Validate the payload contains all required fields for that action</li>
 *   <li>Proceed with business logic / external API calls via {@link ActionHandler}s</li>
 * </ol>
 *
 * <p>Payload validation is guaranteed to execute <strong>before</strong> any
 * business logic or external API call.</p>
 */
@Service
public class ActionExecutionService {

    private static final Logger log = LoggerFactory.getLogger(ActionExecutionService.class);

    private final ActionValidationService validationService;
    private final ActionPayloadValidationService payloadValidationService;
    private final List<ActionHandler> actionHandlers;

    public ActionExecutionService(ActionValidationService validationService,
                                  ActionPayloadValidationService payloadValidationService,
                                  List<ActionHandler> actionHandlers) {
        this.validationService = validationService;
        this.payloadValidationService = payloadValidationService;
        this.actionHandlers = actionHandlers;
    }

    /**
     * Executes the full action pipeline for the given request.
     *
     * @param request the action request to process
     * @return The result of the action handle execution
     * @throws InvalidActionException if the action is not a recognised ActionType, or no handler is found
     * @throws com.voixnova.core.actions.exception.MissingParameterException
     *         if the payload is missing required fields
     */
    public Object executePipeline(ActionRequest request) {
        String action = request.getAction();
        Map<String, Object> payload = request.getPayload();
        log.info("Starting execution pipeline for action: {}", action);

        // 1. Validate the action string
        if (!validationService.isValidAction(action)) {
            log.error("Action validation failed: {} is not a recognized ActionType", action);
            throw new InvalidActionException("Invalid action requested: " + action);
        }

        // 2. Convert to ActionType
        ActionType actionType = ActionType.valueOf(action);
        log.debug("Resolved ActionType: {}", actionType);

        // 3. Validate the payload against the schema
        payloadValidationService.validatePayload(actionType, payload);
        log.debug("Payload validation passed for action: {}", actionType);

        // 4. Proceed with business logic / external API calls
        log.info("All validations passed. Proceeding with execution for: {}", actionType);
        
        ActionHandler matchingHandler = actionHandlers.stream()
                .filter(handler -> handler.supports(actionType))
                .findFirst()
                .orElseThrow(() -> {
                    log.error("No handler found for action: {}", actionType);
                    return new InvalidActionException("No handler found for action: " + actionType);
                });
                
        return matchingHandler.handle(request);
    }
}

