package com.cil.dataflow.orchestrator.config;

import com.cil.dataflow.orchestrator.model.WorkflowDefinitionDto;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Binds the {@code temporal.*} section of application.yml.
 */
@Data
@Component
@ConfigurationProperties(prefix = "temporal")
public class TemporalProperties {

    /** gRPC address of the Temporal frontend service. */
    private String serviceUrl = "localhost:7233";

    /** Task queue this orchestrator's workflow worker listens on. */
    private String orchestratorTaskQueue = "orchestrator-task-queue";

    /** Workflow definitions pre-loaded from configuration. */
    private List<WorkflowDefinitionDto> workflows;
}
