package com.vnova.core.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.vnova.core.decision.intent.IntentDecisionPipelineService;
import com.vnova.core.decision.intent.ambiguity.DecisionIntent;
import com.vnova.core.decision.intent.dto.IntentRequest;
import com.vnova.core.decision.routing.DecisionRouter;
import com.vnova.core.decision.routing.RoutingResult;

import reactor.core.publisher.Mono;

/**
 * Internal controller that demonstrates the deterministic decision pipeline boundary:
 * raw structured AI intent -> normalization -> ambiguity normalization -> routing.
 */
@RestController
@RequestMapping("/internal/decision")
public class DecisionController {

    private final IntentDecisionPipelineService pipeline;
    private final DecisionRouter router;

    public DecisionController(IntentDecisionPipelineService pipeline, DecisionRouter router) {
        this.pipeline = pipeline;
        this.router = router;
    }

    @PostMapping("/route-intent")
    public Mono<ResponseEntity<RoutingResult>> routeIntent(@RequestBody IntentRequest request) {
        return Mono.fromSupplier(() -> {
            DecisionIntent decisionIntent = pipeline.prepare(request);
            RoutingResult result = router.route(decisionIntent);
            return ResponseEntity.ok(result);
        });
    }
}

