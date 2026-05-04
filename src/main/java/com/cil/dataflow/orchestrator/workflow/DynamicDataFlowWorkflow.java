package com.cil.dataflow.orchestrator.workflow;

import io.temporal.workflow.SignalMethod;
import io.temporal.workflow.WorkflowInterface;
import io.temporal.workflow.WorkflowMethod;

import java.util.Map;

/**
 * Temporal workflow interface for the config-driven data flow.
 */
@WorkflowInterface
public interface DynamicDataFlowWorkflow {

    /**
     * Execute the workflow identified by {@code workflowDefinitionId}.
     *
     * @param workflowDefinitionId the id of the stored WorkflowDefinition
     * @param params               runtime key/value parameters passed into each activity
     * @return JSON summary of activity results
     */
    @WorkflowMethod
    String execute(String workflowDefinitionId, Map<String, Object> params);

    /**
     * Signal that delivers the workflow definition JSON before execution begins.
     * Called by the orchestrator immediately after starting the workflow.
     *
     * @param definitionJson JSON-serialised WorkflowDefinitionDto
     */
    @SignalMethod
    void setWorkflowDefinition(String definitionJson);
}
