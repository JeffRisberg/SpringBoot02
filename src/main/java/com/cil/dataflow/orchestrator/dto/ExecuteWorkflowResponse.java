package com.cil.dataflow.orchestrator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * REST response after starting a workflow execution.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecuteWorkflowResponse {

    private String workflowDefinitionId;
    private String workflowId;
    private String runId;
    private String status;
    private String message;
}
