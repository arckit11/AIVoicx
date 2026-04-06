package com.vnova.ai.llm.context;

import com.vnova.ai.llm.support.RequestContext;
import com.vnova.ai.llm.support.RequestContextHolder;
import org.springframework.core.task.TaskDecorator;
import org.springframework.lang.NonNull;

import java.util.Map;

public class ContextCopyingTaskDecorator implements TaskDecorator {

    @Override
    @NonNull
    public Runnable decorate(@NonNull Runnable runnable) {
        Map<String, String> callerMdc = MdcContextUtil.snapshot();
        RequestContext callerContext = RequestContextHolder.get();

        return () -> {
            Map<String, String> previousMdc = MdcContextUtil.snapshot();
            RequestContext previousContext = RequestContextHolder.get();

            try {
                if (callerContext == null) {
                    RequestContextHolder.clear();
                } else {
                    RequestContextHolder.set(callerContext);
                }
                MdcContextUtil.restore(callerMdc);
                runnable.run();
            } finally {
                if (previousContext == null) {
                    RequestContextHolder.clear();
                } else {
                    RequestContextHolder.set(previousContext);
                }
                MdcContextUtil.restore(previousMdc);
            }
        };
    }
}
