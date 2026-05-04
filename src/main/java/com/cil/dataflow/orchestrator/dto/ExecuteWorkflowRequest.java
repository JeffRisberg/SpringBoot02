package com.cil.dataflow.orchestrator.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * REST request body to execute a workflow run.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecuteWorkflowRequest {

    /** Optional runtime parameters forwarded to each activity as input. */
    private Map<String, Object> params;
}
