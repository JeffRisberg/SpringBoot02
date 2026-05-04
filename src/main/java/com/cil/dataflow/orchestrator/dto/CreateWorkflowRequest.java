package com.cil.dataflow.orchestrator.dto;

import com.cil.dataflow.orchestrator.model.ActivityDefinition;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * REST request body for creating a workflow definition.
 */
@Data
public class CreateWorkflowRequest {

    @NotBlank
    private String id;

    @NotBlank
    private String name;

    private String description;

    /** Temporal task queue the workflow runs on (defaults to orchestrator-task-queue). */
    private String taskQueue = "orchestrator-task-queue";

    @NotEmpty
    private List<ActivityDefinition> activities;
}
