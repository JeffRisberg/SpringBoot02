package com.cil.dataflow.worker.health;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * Health details for a single external dependency.
 */
@Data
@Builder
public class DependencyHealth {

    /** Dependency name, e.g. {@code "temporal"}. */
    private String name;

    /** UP / DOWN / DEGRADED. */
    private HealthStatus status;

    /** Human-readable status message. */
    private String message;

    /** Optional metadata (e.g. serviceUrl, taskQueue). */
    private Map<String, Object> details;
}
