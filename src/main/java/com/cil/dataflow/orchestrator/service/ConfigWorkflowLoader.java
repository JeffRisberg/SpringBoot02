package com.cil.dataflow.orchestrator.service;

import com.cil.dataflow.orchestrator.model.WorkflowDefinitionDto;
import com.cil.dataflow.orchestrator.config.TemporalProperties;
import com.cil.dataflow.orchestrator.dto.CreateWorkflowRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Loads workflow definitions declared in {@code application.yml → temporal.workflows}
 * into the database when the application starts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConfigWorkflowLoader implements ApplicationRunner {

    private final TemporalProperties props;
    private final WorkflowService workflowService;

    @Override
    public void run(ApplicationArguments args) {
        List<WorkflowDefinitionDto> configured = props.getWorkflows();
        if (configured == null || configured.isEmpty()) {
            log.info("No workflows found in configuration, skipping pre-load");
            return;
        }

        for (WorkflowDefinitionDto dto : configured) {
            try {
                CreateWorkflowRequest req = new CreateWorkflowRequest();
                req.setId(dto.getId());
                req.setName(dto.getName());
                req.setDescription(dto.getDescription());
                req.setTaskQueue(dto.getTaskQueue() != null
                        ? dto.getTaskQueue()
                        : props.getOrchestratorTaskQueue());
                req.setActivities(dto.getActivities());
                workflowService.create(req);
                log.info("Loaded workflow '{}' from configuration", dto.getId());
            } catch (IllegalArgumentException e) {
                log.info("Workflow '{}' already exists, skipping", dto.getId());
            } catch (Exception e) {
                log.warn("Failed to load workflow '{}' from configuration: {}", dto.getId(), e.getMessage());
            }
        }
    }
}
