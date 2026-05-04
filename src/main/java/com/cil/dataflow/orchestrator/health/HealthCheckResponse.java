package com.cil.dataflow.orchestrator.health;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * Full health-check response payload returned by {@code GET /api/health}.
 */
@Data
@Builder
public class HealthCheckResponse {

    /** Aggregate status derived from all dependency statuses. */
    private HealthStatus status;

    /** Application name from {@code spring.application.name}. */
    private String application;

    /** Application version from {@code info.app.version}. */
    private String version;

    /** Description from {@code info.app.description}. */
    private String description;

    /** UTC timestamp of when this health check was performed. */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant timestamp;

    /** One entry per checked dependency. */
    private List<DependencyHealth> dependencies;
}
