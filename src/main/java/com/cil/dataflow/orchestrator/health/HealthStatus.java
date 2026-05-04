package com.cil.dataflow.orchestrator.health;

/**
 * Represents the health state of the application or one of its dependencies.
 */
public enum HealthStatus {
    /** Fully operational. */
    UP,
    /** Not operational — critical failure. */
    DOWN,
    /** Partially operational — non-critical degradation. */
    DEGRADED
}
