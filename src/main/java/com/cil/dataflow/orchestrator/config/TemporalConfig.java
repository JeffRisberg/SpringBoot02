package com.cil.dataflow.orchestrator.config;

import com.cil.dataflow.orchestrator.workflow.DynamicDataFlowWorkflowImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PreDestroy;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class TemporalConfig {

    private final TemporalProperties props;
    private WorkerFactory workerFactory;

    @Bean
    public WorkflowServiceStubs workflowServiceStubs() {
        log.info("Connecting to Temporal at {}", props.getServiceUrl());
        return WorkflowServiceStubs.newServiceStubs(
                WorkflowServiceStubsOptions.newBuilder()
                        .setTarget(props.getServiceUrl())
                        .build()
        );
    }

    @Bean
    public WorkflowClient workflowClient(WorkflowServiceStubs stubs) {
        return WorkflowClient.newInstance(stubs, WorkflowClientOptions.newBuilder().build());
    }

    @Bean
    public WorkerFactory workerFactory(WorkflowClient workflowClient) {
        workerFactory = WorkerFactory.newInstance(workflowClient);

        // Register the orchestrator workflow implementation on the orchestrator task queue
        Worker worker = workerFactory.newWorker(props.getOrchestratorTaskQueue());
        worker.registerWorkflowImplementationTypes(DynamicDataFlowWorkflowImpl.class);

        log.info("Starting Temporal WorkerFactory on task queue '{}'",
                props.getOrchestratorTaskQueue());
        workerFactory.start();
        return workerFactory;
    }

    @PreDestroy
    public void shutdown() {
        if (workerFactory != null) {
            log.info("Shutting down Temporal WorkerFactory");
            workerFactory.shutdown();
        }
    }
}
