package com.vnova.execution.plugin.formatter;

import com.vnova.execution.plugin.model.ExecutionErrorCode;
import com.vnova.execution.plugin.model.ExecutionResponse;

public interface ExecutionResponseFormatter {

    ExecutionResponse success(Object data, String message, String sessionId);

    ExecutionResponse error(ExecutionErrorCode errorCode, String message, String sessionId);
}
