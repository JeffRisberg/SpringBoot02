package com.cil.dataflow.orchestrator.health;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * Health details for a single external dependency (Temporal, database, etc.).
 */
@Data
@Builder
public class DependencyHealth {

    /** Dependency name, e.g. {@code "temporal"} or {@code "database"}. */
    private String name;

    /** UP / DOWN / DEGRADED. */
    private HealthStatus status;

    /** Human-readable status message. */
    private String message;

    /** Optional key-value metadata (e.g. serviceUrl, dbProduct). */
    private Map<String, Object> details;
}
