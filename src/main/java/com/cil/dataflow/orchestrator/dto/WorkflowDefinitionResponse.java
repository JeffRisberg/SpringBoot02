package com.cil.dataflow.orchestrator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST response payload for a workflow definition.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowDefinitionResponse {

    private String id;
    private String name;
    private String description;
    private String taskQueue;
    private String status;
    private List<ActivityInfo> activities;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityInfo {
        private String name;
        private String workerType;
        private String taskQueue;
        private int timeoutSeconds;
    }
}
