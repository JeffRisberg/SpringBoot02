package com.cil.dataflow.orchestrator.controller;

import com.cil.dataflow.orchestrator.health.HealthCheckResponse;
import com.cil.dataflow.orchestrator.health.HealthCheckService;
import com.cil.dataflow.orchestrator.health.HealthStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthCheckController {

    private final HealthCheckService healthCheckService;

    @GetMapping(produces = "application/json")
    public ResponseEntity<HealthCheckResponse> health() {
        HealthCheckResponse response = healthCheckService.check();
        HttpStatus status = response.getStatus() == HealthStatus.DOWN
                ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK;
        return ResponseEntity.status(status).body(response);
    }

    @GetMapping(value = "/live", produces = "text/plain")
    public ResponseEntity<String> liveness() {
        return ResponseEntity.ok("UP");
    }

    @GetMapping(value = "/ready", produces = "text/plain")
    public ResponseEntity<String> readiness() {
        HealthCheckResponse response = healthCheckService.check();
        return response.getStatus() == HealthStatus.DOWN
                ? ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("NOT_READY")
                : ResponseEntity.ok("READY");
    }
}
