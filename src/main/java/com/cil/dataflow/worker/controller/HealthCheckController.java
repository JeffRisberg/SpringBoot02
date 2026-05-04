package com.cil.dataflow.worker.controller;

import com.cil.dataflow.worker.health.HealthCheckResponse;
import com.cil.dataflow.worker.health.HealthCheckService;
import com.cil.dataflow.worker.health.HealthStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Custom health-check API for the java-activity-worker.
 *
 * <pre>
 * GET /api/health        full report: app info + Temporal dependency status
 *                        HTTP 200 (UP / DEGRADED)  |  HTTP 503 (DOWN)
 *
 * GET /api/health/live   liveness probe
 *                        Always HTTP 200 while the JVM is running
 *
 * GET /api/health/ready  readiness probe — is the worker connected to Temporal?
 *                        HTTP 200 "READY"     when Temporal is reachable
 *                        HTTP 503 "NOT_READY" when Temporal is down
 * </pre>
 *
 * Spring Boot Actuator remains available at {@code /actuator/health},
 * {@code /actuator/info}, and {@code /actuator/metrics}.
 */
@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthCheckController {

    private final HealthCheckService healthCheckService;

    // ── Full health report ────────────────────────────────────────────────────

    @GetMapping(produces = "application/json")
    public ResponseEntity<HealthCheckResponse> health() {
        HealthCheckResponse response = healthCheckService.check();
        HttpStatus status = response.getStatus() == HealthStatus.DOWN
                ? HttpStatus.SERVICE_UNAVAILABLE
                : HttpStatus.OK;
        return ResponseEntity.status(status).body(response);
    }

    // ── Liveness probe ────────────────────────────────────────────────────────

    @GetMapping(value = "/live", produces = "text/plain")
    public ResponseEntity<String> liveness() {
        return ResponseEntity.ok("UP");
    }

    // ── Readiness probe ───────────────────────────────────────────────────────

    @GetMapping(value = "/ready", produces = "text/plain")
    public ResponseEntity<String> readiness() {
        HealthCheckResponse response = healthCheckService.check();
        return response.getStatus() == HealthStatus.DOWN
                ? ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("NOT_READY")
                : ResponseEntity.ok("READY");
    }
}
