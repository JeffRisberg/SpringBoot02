package com.cil.dataflow.orchestrator;

import com.cil.dataflow.orchestrator.model.ActivityDefinition;
import com.cil.dataflow.orchestrator.dto.CreateWorkflowRequest;
import com.cil.dataflow.orchestrator.dto.WorkflowDefinitionResponse;
import com.cil.dataflow.orchestrator.entity.WorkflowDefinition;
import com.cil.dataflow.orchestrator.repository.WorkflowDefinitionRepository;
import com.cil.dataflow.orchestrator.service.WorkflowService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.temporal.client.WorkflowClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowServiceTest {

    @Mock
    private WorkflowDefinitionRepository repository;

    @Mock
    private WorkflowClient workflowClient;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private WorkflowService workflowService;

    private CreateWorkflowRequest sampleRequest;

    @BeforeEach
    void setUp() {
        sampleRequest = new CreateWorkflowRequest();
        sampleRequest.setId("test-flow-001");
        sampleRequest.setName("Test Flow");
        sampleRequest.setDescription("Unit test workflow");
        sampleRequest.setTaskQueue("orchestrator-task-queue");
        sampleRequest.setActivities(List.of(
                ActivityDefinition.builder()
                        .name("ValidateInputActivity")
                        .workerType("java")
                        .taskQueue("java-worker-task-queue")
                        .timeoutSeconds(30)
                        .build(),
                ActivityDefinition.builder()
                        .name("ExtractFieldsActivity")
                        .workerType("python")
                        .taskQueue("python-worker-task-queue")
                        .timeoutSeconds(60)
                        .build()
        ));
    }

    @Test
    void create_shouldPersistAndReturnDefinition() {
        when(repository.existsById("test-flow-001")).thenReturn(false);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDefinitionResponse response = workflowService.create(sampleRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("test-flow-001");
        assertThat(response.getName()).isEqualTo("Test Flow");
        assertThat(response.getActivities()).hasSize(2);
        assertThat(response.getActivities().get(0).getName()).isEqualTo("ValidateInputActivity");
        assertThat(response.getActivities().get(1).getWorkerType()).isEqualTo("python");
        verify(repository).save(any(WorkflowDefinition.class));
    }

    @Test
    void create_shouldThrowWhenIdAlreadyExists() {
        when(repository.existsById("test-flow-001")).thenReturn(true);

        assertThatThrownBy(() -> workflowService.create(sampleRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("test-flow-001");
    }

    @Test
    void getById_shouldThrowWhenNotFound() {
        when(repository.findById("nonexistent")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workflowService.getById("nonexistent"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("nonexistent");
    }

    @Test
    void listAll_shouldReturnAllDefinitions() {
        WorkflowDefinition entity = WorkflowDefinition.builder()
                .id("flow-1")
                .name("Flow 1")
                .taskQueue("orchestrator-task-queue")
                .configJson("{\"id\":\"flow-1\",\"name\":\"Flow 1\",\"taskQueue\":\"orchestrator-task-queue\",\"activities\":[]}")
                .status("ACTIVE")
                .build();
        when(repository.findAll()).thenReturn(List.of(entity));

        List<WorkflowDefinitionResponse> all = workflowService.listAll();

        assertThat(all).hasSize(1);
        assertThat(all.get(0).getId()).isEqualTo("flow-1");
    }
}
