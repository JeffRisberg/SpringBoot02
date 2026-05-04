package com.cil.dataflow.worker.health;

import com.cil.dataflow.worker.config.TemporalWorkerProperties;
import io.temporal.api.workflowservice.v1.GetSystemInfoRequest;
import io.temporal.serviceclient.WorkflowServiceStubs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Probes each dependency and aggregates results into a {@link HealthCheckResponse}.
 *
 * <p>Dependencies checked:
 * <ul>
 *   <li><b>Temporal</b> — live {@code GetSystemInfo} gRPC call to the Temporal frontend.</li>
 * </ul>
 *
 * <p>Overall status rules:
 * <ul>
 *   <li>Any dependency DOWN     → overall DOWN</li>
 *   <li>Any dependency DEGRADED → overall DEGRADED</li>
 *   <li>All UP                  → overall UP</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HealthCheckService {

    private final WorkflowServiceStubs workflowServiceStubs;
    private final TemporalWorkerProperties props;

    @Value("${spring.application.name:java-activity-worker}")
    private String appName;

    @Value("${info.app.version:1.0.0}")
    private String appVersion;

    @Value("${info.app.description:Temporal Java activity worker}")
    private String appDescription;

    private static final List<String> REGISTERED_ACTIVITIES = List.of("ValidateInputActivity");

    // ── Public API ────────────────────────────────────────────────────────────

    public HealthCheckResponse check() {
        DependencyHealth temporalHealth = checkTemporal();

        return HealthCheckResponse.builder()
                .status(temporalHealth.getStatus())
                .application(appName)
                .version(appVersion)
                .description(appDescription)
                .taskQueue(props.getTaskQueue())
                .registeredActivities(REGISTERED_ACTIVITIES)
                .timestamp(Instant.now())
                .dependencies(List.of(temporalHealth))
                .build();
    }

    // ── Temporal probe ────────────────────────────────────────────────────────

    private DependencyHealth checkTemporal() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("serviceUrl", props.getServiceUrl());
        details.put("taskQueue", props.getTaskQueue());
        try {
            var info = workflowServiceStubs.blockingStub()
                    .getSystemInfo(GetSystemInfoRequest.getDefaultInstance());
            details.put("serverVersion", info.getServerVersion());
            return DependencyHealth.builder()
                    .name("temporal")
                    .status(HealthStatus.UP)
                    .message("Temporal server is reachable")
                    .details(details)
                    .build();
        } catch (Exception e) {
            log.warn("[HealthCheck] Temporal probe failed: {}", e.getMessage());
            details.put("error", e.getMessage());
            return DependencyHealth.builder()
                    .name("temporal")
                    .status(HealthStatus.DOWN)
                    .message("Temporal server is not reachable")
                    .details(details)
                    .build();
        }
    }
}
