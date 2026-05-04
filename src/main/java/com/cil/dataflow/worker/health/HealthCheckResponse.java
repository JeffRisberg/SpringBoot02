package com.cil.dataflow.worker.health;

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

    /** Application name. */
    private String application;

    /** Application version. */
    private String version;

    /** Description of this worker. */
    private String description;

    /** Temporal task queue this worker is polling. */
    private String taskQueue;

    /** Activities registered on this worker. */
    private List<String> registeredActivities;

    /** UTC timestamp of when this health check was performed. */
    @JsonFormat(shape = JsonFormat.Shape.STRING)
    private Instant timestamp;

    /** One entry per checked dependency. */
    private List<DependencyHealth> dependencies;
}
