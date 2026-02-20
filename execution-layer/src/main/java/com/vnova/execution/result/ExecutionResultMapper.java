package com.vnova.execution.result;

import com.vnova.contracts.execution.ExecutionResponse;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Maps raw execution results into structured ExecutionResponse objects.
 */
@Component
public class ExecutionResultMapper {

    public ExecutionResponse toSuccess(String message, Map<String, Object> data) {
        return ExecutionResponse.success(message, data);
    }

    public ExecutionResponse toFailure(String message) {
        return ExecutionResponse.failure(message);
    }
}
