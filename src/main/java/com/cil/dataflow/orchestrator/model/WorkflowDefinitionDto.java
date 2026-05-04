package com.cil.dataflow.orchestrator.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a complete workflow definition (used in config + API payloads).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowDefinitionDto {

    private String id;
    private String name;
    private String description;

    /** Temporal task queue the workflow implementation is registered on */
    private String taskQueue;

    private List<ActivityDefinition> activities;
}
