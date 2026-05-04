package com.cil.dataflow.orchestrator.workflow;

import com.cil.dataflow.orchestrator.activities.DynamicActivity;
import com.cil.dataflow.orchestrator.model.ActivityDefinition;
import com.cil.dataflow.orchestrator.model.WorkflowDefinitionDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.temporal.activity.ActivityOptions;
import io.temporal.common.RetryOptions;
import io.temporal.workflow.Workflow;
import lombok.extern.slf4j.Slf4j;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Config-driven workflow implementation.
 *
 * <p>At runtime the workflow fetches its own definition from the side-effect cache
 * (stored by the orchestrator service before starting the workflow). It then
 * iterates the activity list, creates an activity stub per unique task-queue,
 * and invokes each activity in sequence via {@link DynamicActivity#run}.
 */
@Slf4j
public class DynamicDataFlowWorkflowImpl implements DynamicDataFlowWorkflow {

    // Side-effect key used to pass the serialised WorkflowDefinitionDto into the workflow
    static final String DEFINITION_SIGNAL = "workflowDefinition";

    private final ObjectMapper mapper = new ObjectMapper();

    /** Populated via Temporal signal before workflow execution begins. */
    private WorkflowDefinitionDto workflowDefinition;

    // ── Signal handler (declared in DynamicDataFlowWorkflow interface) ─────────

    @Override
    public void setWorkflowDefinition(String definitionJson) {
        try {
            workflowDefinition = mapper.readValue(definitionJson, WorkflowDefinitionDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialise workflow definition", e);
        }
    }

    // ── Workflow method ───────────────────────────────────────────────────────

    @Override
    public String execute(String workflowDefinitionId, Map<String, Object> params) {
        // Wait until the definition has been signalled in (max 30 s for safety)
        boolean received = Workflow.await(
                Duration.ofSeconds(30),
                () -> workflowDefinition != null
        );

        if (!received || workflowDefinition == null) {
            return errorResult(workflowDefinitionId, "Workflow definition was not received via signal within timeout");
        }

        List<Map<String, Object>> results = new ArrayList<>();
        Map<String, Object> currentInput = new HashMap<>(params);

        for (ActivityDefinition activity : workflowDefinition.getActivities()) {

            // Build a per-task-queue stub so Temporal routes to the correct worker
            DynamicActivity activityStub = Workflow.newActivityStub(
                    DynamicActivity.class,
                    ActivityOptions.newBuilder()
                            .setTaskQueue(activity.getTaskQueue())
                            .setStartToCloseTimeout(Duration.ofSeconds(
                                    activity.getTimeoutSeconds() > 0 ? activity.getTimeoutSeconds() : 30))
                            .setRetryOptions(RetryOptions.newBuilder()
                                    .setMaximumAttempts(3)
                                    .build())
                            .build()
            );

            Workflow.getLogger(DynamicDataFlowWorkflowImpl.class)
                    .info("Executing activity '{}' on queue '{}'",
                            activity.getName(), activity.getTaskQueue());

            String resultJson = activityStub.run(activity.getName(), currentInput);

            Map<String, Object> stepResult = new HashMap<>();
            stepResult.put("activity", activity.getName());
            stepResult.put("workerType", activity.getWorkerType());
            stepResult.put("result", resultJson);
            results.add(stepResult);

            // Pass the previous activity's output as input to the next step
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> parsed = mapper.readValue(resultJson, Map.class);
                currentInput = new HashMap<>(parsed);
            } catch (Exception ignored) {
                // If result is not JSON, keep current input unchanged
            }
        }

        try {
            Map<String, Object> summary = new HashMap<>();
            summary.put("workflowDefinitionId", workflowDefinitionId);
            summary.put("workflowName", workflowDefinition.getName());
            summary.put("steps", results);
            summary.put("status", "COMPLETED");
            return mapper.writeValueAsString(summary);
        } catch (Exception e) {
            return errorResult(workflowDefinitionId, e.getMessage());
        }
    }

    private String errorResult(String id, String message) {
        return String.format(
                "{\"workflowDefinitionId\":\"%s\",\"status\":\"FAILED\",\"error\":\"%s\"}",
                id, message);
    }
}
