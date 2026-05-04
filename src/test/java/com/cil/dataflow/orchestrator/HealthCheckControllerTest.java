package com.cil.dataflow.orchestrator;

import com.cil.dataflow.orchestrator.controller.HealthCheckController;
import com.cil.dataflow.orchestrator.health.DependencyHealth;
import com.cil.dataflow.orchestrator.health.HealthCheckResponse;
import com.cil.dataflow.orchestrator.health.HealthCheckService;
import com.cil.dataflow.orchestrator.health.HealthStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthCheckControllerTest {

    @Mock
    private HealthCheckService healthCheckService;

    @InjectMocks
    private HealthCheckController controller;

    // ── helpers ───────────────────────────────────────────────────────────────

    private HealthCheckResponse response(HealthStatus overall,
                                         HealthStatus temporalStatus,
                                         HealthStatus dbStatus) {
        return HealthCheckResponse.builder()
                .status(overall)
                .application("workflow-orchestrator")
                .version("1.0.0")
                .description("test")
                .timestamp(Instant.now())
                .dependencies(List.of(
                        DependencyHealth.builder().name("temporal")
                                .status(temporalStatus).message("t").details(Map.of()).build(),
                        DependencyHealth.builder().name("database")
                                .status(dbStatus).message("db").details(Map.of()).build()
                ))
                .build();
    }

    // ── /api/health ───────────────────────────────────────────────────────────

    @Test
    void health_allUp_returns200() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.UP, HealthStatus.UP, HealthStatus.UP));

        ResponseEntity<HealthCheckResponse> resp = controller.health();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isNotNull();
        assertThat(resp.getBody().getStatus()).isEqualTo(HealthStatus.UP);
        assertThat(resp.getBody().getApplication()).isEqualTo("workflow-orchestrator");
        assertThat(resp.getBody().getDependencies()).hasSize(2);
        assertThat(resp.getBody().getDependencies())
                .extracting(DependencyHealth::getName)
                .containsExactly("temporal", "database");
    }

    @Test
    void health_temporalDown_returns503WithDownStatus() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.DOWN, HealthStatus.DOWN, HealthStatus.UP));

        ResponseEntity<HealthCheckResponse> resp = controller.health();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(resp.getBody().getStatus()).isEqualTo(HealthStatus.DOWN);
    }

    @Test
    void health_databaseDown_returns503WithDownStatus() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.DOWN, HealthStatus.UP, HealthStatus.DOWN));

        ResponseEntity<HealthCheckResponse> resp = controller.health();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(resp.getBody().getStatus()).isEqualTo(HealthStatus.DOWN);
    }

    @Test
    void health_degraded_returns200WithDegradedStatus() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.DEGRADED, HealthStatus.DEGRADED, HealthStatus.UP));

        ResponseEntity<HealthCheckResponse> resp = controller.health();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody().getStatus()).isEqualTo(HealthStatus.DEGRADED);
    }

    // ── /api/health/live ──────────────────────────────────────────────────────

    @Test
    void liveness_alwaysReturns200_noDepsChecked() {
        ResponseEntity<String> resp = controller.liveness();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isEqualTo("UP");
        // liveness must NOT call the health service — it must be instant
        verify(healthCheckService, times(0)).check();
    }

    // ── /api/health/ready ─────────────────────────────────────────────────────

    @Test
    void readiness_allUp_returnsReady200() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.UP, HealthStatus.UP, HealthStatus.UP));

        ResponseEntity<String> resp = controller.readiness();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isEqualTo("READY");
    }

    @Test
    void readiness_degraded_returnsReady200() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.DEGRADED, HealthStatus.DEGRADED, HealthStatus.UP));

        ResponseEntity<String> resp = controller.readiness();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resp.getBody()).isEqualTo("READY");
    }

    @Test
    void readiness_down_returnsNotReady503() {
        when(healthCheckService.check())
                .thenReturn(response(HealthStatus.DOWN, HealthStatus.DOWN, HealthStatus.UP));

        ResponseEntity<String> resp = controller.readiness();

        assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(resp.getBody()).isEqualTo("NOT_READY");
    }
}
