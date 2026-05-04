package com.cil.dataflow.orchestrator.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents one activity step in a workflow definition config.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityDefinition {

    /** Logical name used to route within the worker (e.g. "ValidateInputActivity") */
    private String name;

    /** "java" or "python" */
    private String workerType;

    /** Temporal task queue the activity worker is listening on */
    private String taskQueue;

    /** Start-to-close timeout in seconds (default 30) */
    @Builder.Default
    private int timeoutSeconds = 30;
}
