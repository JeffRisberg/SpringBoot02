package com.cil.dataflow.orchestrator.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * Persisted workflow definition (config snapshot stored in H2).
 */
@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "workflow_definition")
public class WorkflowDefinition {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    /** Temporal task queue the workflow implementation is registered on. */
    @Column(nullable = false)
    private String taskQueue;

    /**
     * Full JSON snapshot of the {@link com.cil.dataflow.orchestrator.model.WorkflowDefinitionDto}
     * including the activity list.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String configJson;

    @Builder.Default
    private String status = "ACTIVE";

    @CreationTimestamp
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}
