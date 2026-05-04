package com.cil.dataflow.worker.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "temporal")
public class TemporalWorkerProperties {

    private String serviceUrl = "localhost:7233";
    private String taskQueue = "java-worker-task-queue";
}
