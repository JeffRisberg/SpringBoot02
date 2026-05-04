package com.cil.dataflow.orchestrator.health;

import io.temporal.api.workflowservice.v1.GetSystemInfoRequest;
import io.temporal.serviceclient.WorkflowServiceStubs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Probes each application dependency and aggregates the results
 * into a {@link HealthCheckResponse}.
 *
 * <p>Dependencies checked:
 * <ul>
 *   <li><b>Temporal</b> — live {@code GetSystemInfo} gRPC call to the Temporal frontend.</li>
 *   <li><b>Database</b> — {@code Connection.isValid(2)} against the configured DataSource.</li>
 * </ul>
 *
 * <p>Overall status rules:
 * <ul>
 *   <li>Any dependency DOWN  → overall DOWN</li>
 *   <li>Any dependency DEGRADED (and none DOWN) → overall DEGRADED</li>
 *   <li>All UP → overall UP</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HealthCheckService {

    private final WorkflowServiceStubs workflowServiceStubs;
    private final DataSource dataSource;

    @Value("${spring.application.name:workflow-orchestrator}")
    private String appName;

    @Value("${info.app.version:1.0.0}")
    private String appVersion;

    @Value("${info.app.description:Temporal workflow orchestration service}")
    private String appDescription;

    @Value("${temporal.service-url:localhost:7233}")
    private String temporalServiceUrl;

    // ── Public API ────────────────────────────────────────────────────────────

    public HealthCheckResponse check() {
        List<DependencyHealth> deps = new ArrayList<>();
        deps.add(checkTemporal());
        deps.add(checkDatabase());

        HealthStatus overall = aggregate(deps);

        return HealthCheckResponse.builder()
                .status(overall)
                .application(appName)
                .version(appVersion)
                .description(appDescription)
                .timestamp(Instant.now())
                .dependencies(deps)
                .build();
    }

    // ── Temporal probe ────────────────────────────────────────────────────────

    private DependencyHealth checkTemporal() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("serviceUrl", temporalServiceUrl);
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

    // ── Database probe ────────────────────────────────────────────────────────

    private DependencyHealth checkDatabase() {
        Map<String, Object> details = new LinkedHashMap<>();
        try (Connection conn = dataSource.getConnection()) {
            boolean valid = conn.isValid(2);
            details.put("url", conn.getMetaData().getURL());
            details.put("product", conn.getMetaData().getDatabaseProductName());
            details.put("version", conn.getMetaData().getDatabaseProductVersion());
            return DependencyHealth.builder()
                    .name("database")
                    .status(valid ? HealthStatus.UP : HealthStatus.DOWN)
                    .message(valid ? "Database connection is valid" : "Database connection validation failed")
                    .details(details)
                    .build();
        } catch (Exception e) {
            log.warn("[HealthCheck] Database probe failed: {}", e.getMessage());
            details.put("error", e.getMessage());
            return DependencyHealth.builder()
                    .name("database")
                    .status(HealthStatus.DOWN)
                    .message("Database is not reachable")
                    .details(details)
                    .build();
        }
    }

    // ── Aggregation ───────────────────────────────────────────────────────────

    private HealthStatus aggregate(List<DependencyHealth> deps) {
        boolean anyDown = deps.stream().anyMatch(d -> d.getStatus() == HealthStatus.DOWN);
        if (anyDown) return HealthStatus.DOWN;
        boolean anyDegraded = deps.stream().anyMatch(d -> d.getStatus() == HealthStatus.DEGRADED);
        return anyDegraded ? HealthStatus.DEGRADED : HealthStatus.UP;
    }
}
