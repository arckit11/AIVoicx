package com.voixnova.core.actions.api;

import com.voixnova.core.actions.dto.ActionExecutionResponse;
import com.voixnova.core.actions.dto.ActionRequest;
import com.voixnova.core.actions.execution.ActionExecutionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/actions")
public class ActionExecutionController {

    private final ActionExecutionService actionExecutionService;

    public ActionExecutionController(ActionExecutionService actionExecutionService) {
        this.actionExecutionService = actionExecutionService;
    }

    @PostMapping("/execute")
    public ResponseEntity<ActionExecutionResponse> execute(@RequestBody(required = false) ActionRequest request) {
        ActionExecutionResponse response = actionExecutionService.executePipeline(request);
        return ResponseEntity.status(resolveHttpStatus(response)).body(response);
    }

    private HttpStatus resolveHttpStatus(ActionExecutionResponse response) {
        if (response == null || response.errorCode() == null) {
            return HttpStatus.OK;
        }

        return switch (response.errorCode()) {
            case "INVALID_REQUEST", "INVALID_ACTION", "MISSING_PARAMETER", "INVALID_PARAMETER_TYPE" ->
                    HttpStatus.BAD_REQUEST;
            case "EXECUTION_ERROR" -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.OK;
        };
    }
}
