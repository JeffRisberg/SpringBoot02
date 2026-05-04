package com.cil.dataflow.worker.config;

import com.cil.dataflow.worker.activity.ValidateInputActivityImpl;
import io.temporal.client.WorkflowClient;
import io.temporal.client.WorkflowClientOptions;
import io.temporal.serviceclient.WorkflowServiceStubs;
import io.temporal.serviceclient.WorkflowServiceStubsOptions;
import io.temporal.worker.Worker;
import io.temporal.worker.WorkerFactory;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class TemporalWorkerConfig {

    private final TemporalWorkerProperties props;
    private final ValidateInputActivityImpl validateInputActivity;

    private WorkerFactory workerFactory;

    @Bean
    public WorkflowServiceStubs workflowServiceStubs() {
        log.info("Connecting Java Activity Worker to Temporal at {}", props.getServiceUrl());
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

        Worker worker = workerFactory.newWorker(props.getTaskQueue());
        worker.registerActivitiesImplementations(validateInputActivity);

        log.info("Starting Java Activity Worker on task queue '{}'", props.getTaskQueue());
        workerFactory.start();
        return workerFactory;
    }

    @PreDestroy
    public void shutdown() {
        if (workerFactory != null) {
            log.info("Shutting down Java Activity WorkerFactory");
            workerFactory.shutdown();
        }
    }
}
