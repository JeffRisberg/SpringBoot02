package com.cil.dataflow.orchestrator.service;

import com.cil.dataflow.orchestrator.model.ActivityDefinition;
import com.cil.dataflow.orchestrator.model.WorkflowDefinitionDto;
import com.cil.dataflow.orchestrator.dto.*;
import com.cil.dataflow.orchestrator.entity.WorkflowDefinition;
import com.cil.dataflow.orchestrator.repository.WorkflowDefinitionRepository;
import com.cil.dataflow.orchestrator.workflow.DynamicDataFlowWorkflow;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.temporal.api.common.v1.WorkflowExecution;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowOptions;
import io.temporal.client.WorkflowStub;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WorkflowService {

    private final WorkflowDefinitionRepository repository;
    private final WorkflowClient workflowClient;
    private final ObjectMapper objectMapper;

    // ── CRUD ──────────────────────────────────────────────────────────────────

    @Transactional
    public WorkflowDefinitionResponse create(CreateWorkflowRequest req) {
        if (repository.existsById(req.getId())) {
            throw new IllegalArgumentException("Workflow definition with id '" + req.getId() + "' already exists");
        }
        WorkflowDefinitionDto dto = WorkflowDefinitionDto.builder()
                .id(req.getId())
                .name(req.getName())
                .description(req.getDescription())
                .taskQueue(req.getTaskQueue())
                .activities(req.getActivities())
                .build();

        WorkflowDefinition entity = WorkflowDefinition.builder()
                .id(dto.getId())
                .name(dto.getName())
                .description(dto.getDescription())
                .taskQueue(dto.getTaskQueue())
                .configJson(toJson(dto))
                .status("ACTIVE")
                .build();

        repository.save(entity);
        log.info("Created workflow definition '{}'", entity.getId());
        return toResponse(entity);
    }

    public List<WorkflowDefinitionResponse> listAll() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public WorkflowDefinitionResponse getById(String id) {
        WorkflowDefinition entity = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workflow definition '" + id + "' not found"));
        return toResponse(entity);
    }

    // ── Execute ───────────────────────────────────────────────────────────────

    @Transactional
    public ExecuteWorkflowResponse execute(String definitionId, ExecuteWorkflowRequest req) {
        WorkflowDefinition entity = repository.findById(definitionId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow definition '" + definitionId + "' not found"));

        String workflowId = "wf-" + definitionId + "-" + UUID.randomUUID();

        WorkflowOptions options = WorkflowOptions.newBuilder()
                .setWorkflowId(workflowId)
                .setTaskQueue(entity.getTaskQueue())
                .build();

        DynamicDataFlowWorkflow stub = workflowClient.newWorkflowStub(DynamicDataFlowWorkflow.class, options);

        // Start the workflow asynchronously and capture its execution handle
        WorkflowExecution execution = WorkflowClient.start(
                stub::execute,
                definitionId,
                req.getParams() != null ? req.getParams() : Collections.emptyMap()
        );

        // Send the workflow definition JSON as a signal so the workflow impl can read it
        WorkflowStub untyped = workflowClient.newUntypedWorkflowStub(workflowId);
        untyped.signal("setWorkflowDefinition", entity.getConfigJson());

        log.info("Started workflow '{}' runId='{}'", workflowId, execution.getRunId());

        return ExecuteWorkflowResponse.builder()
                .workflowDefinitionId(definitionId)
                .workflowId(workflowId)
                .runId(execution.getRunId())
                .status("STARTED")
                .message("Workflow started successfully")
                .build();
    }

    // ── Sample loader ─────────────────────────────────────────────────────────

    @Transactional
    public WorkflowDefinitionResponse loadSample() {
        String sampleId = "policy-extraction-flow";
        if (repository.existsById(sampleId)) {
            return toResponse(repository.findById(sampleId).get());
        }

        CreateWorkflowRequest req = new CreateWorkflowRequest();
        req.setId(sampleId);
        req.setName("Policy Field Extraction");
        req.setDescription("Validate input (Java), extract policy fields (Python), load results (Python)");
        req.setTaskQueue("orchestrator-task-queue");
        req.setActivities(List.of(
                ActivityDefinition.builder()
                        .name("ValidateInputActivity")
                        .workerType("java")
                        .taskQueue("java-worker-task-queue")
                        .timeoutSeconds(30)
                        .build()
        ));
        return create(req);
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private WorkflowDefinitionResponse toResponse(WorkflowDefinition entity) {
        WorkflowDefinitionDto dto = fromJson(entity.getConfigJson());
        List<WorkflowDefinitionResponse.ActivityInfo> actInfos = dto.getActivities() == null
                ? Collections.emptyList()
                : dto.getActivities().stream()
                        .map(a -> WorkflowDefinitionResponse.ActivityInfo.builder()
                                .name(a.getName())
                                .workerType(a.getWorkerType())
                                .taskQueue(a.getTaskQueue())
                                .timeoutSeconds(a.getTimeoutSeconds())
                                .build())
                        .collect(Collectors.toList());

        return WorkflowDefinitionResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .description(entity.getDescription())
                .taskQueue(entity.getTaskQueue())
                .status(entity.getStatus())
                .activities(actInfos)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private String toJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialise object", e);
        }
    }

    private WorkflowDefinitionDto fromJson(String json) {
        try {
            return objectMapper.readValue(json, WorkflowDefinitionDto.class);
        } catch (Exception e) {
            throw new RuntimeException("Failed to deserialise WorkflowDefinitionDto", e);
        }
    }
}
