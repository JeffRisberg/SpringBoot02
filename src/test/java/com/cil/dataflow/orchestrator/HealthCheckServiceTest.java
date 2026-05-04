package com.cil.dataflow.orchestrator;

import com.cil.dataflow.orchestrator.health.HealthCheckResponse;
import com.cil.dataflow.orchestrator.health.HealthCheckService;
import com.cil.dataflow.orchestrator.health.HealthStatus;
import io.temporal.api.workflowservice.v1.GetSystemInfoResponse;
import io.temporal.api.workflowservice.v1.WorkflowServiceGrpc;
import io.temporal.serviceclient.WorkflowServiceStubs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthCheckServiceTest {

    @Mock private WorkflowServiceStubs workflowServiceStubs;
    @Mock private WorkflowServiceGrpc.WorkflowServiceBlockingStub blockingStub;
    @Mock private DataSource dataSource;
    @Mock private Connection connection;
    @Mock private DatabaseMetaData metaData;

    private HealthCheckService service;

    @BeforeEach
    void setUp() {
        service = new HealthCheckService(workflowServiceStubs, dataSource);
        ReflectionTestUtils.setField(service, "appName", "workflow-orchestrator");
        ReflectionTestUtils.setField(service, "appVersion", "1.0.0");
        ReflectionTestUtils.setField(service, "appDescription", "test");
        ReflectionTestUtils.setField(service, "temporalServiceUrl", "localhost:7233");
        when(workflowServiceStubs.blockingStub()).thenReturn(blockingStub);
    }

    // ── Temporal UP ───────────────────────────────────────────────────────────

    @Test
    void check_temporalAndDbUp_overallUp() throws Exception {
        when(blockingStub.getSystemInfo(any()))
                .thenReturn(GetSystemInfoResponse.newBuilder().setServerVersion("1.24").build());
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getURL()).thenReturn("jdbc:h2:mem:test");
        when(metaData.getDatabaseProductName()).thenReturn("H2");
        when(metaData.getDatabaseProductVersion()).thenReturn("2.2");

        HealthCheckResponse resp = service.check();

        assertThat(resp.getStatus()).isEqualTo(HealthStatus.UP);
        assertThat(resp.getApplication()).isEqualTo("workflow-orchestrator");
        assertThat(resp.getDependencies()).hasSize(2);
        assertThat(resp.getDependencies().get(0).getName()).isEqualTo("temporal");
        assertThat(resp.getDependencies().get(0).getStatus()).isEqualTo(HealthStatus.UP);
        assertThat(resp.getDependencies().get(1).getName()).isEqualTo("database");
        assertThat(resp.getDependencies().get(1).getStatus()).isEqualTo(HealthStatus.UP);
    }

    // ── Temporal DOWN ─────────────────────────────────────────────────────────

    @Test
    void check_temporalDown_overallDown() throws Exception {
        when(blockingStub.getSystemInfo(any()))
                .thenThrow(new RuntimeException("connection refused"));
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getURL()).thenReturn("jdbc:h2:mem:test");
        when(metaData.getDatabaseProductName()).thenReturn("H2");
        when(metaData.getDatabaseProductVersion()).thenReturn("2.2");

        HealthCheckResponse resp = service.check();

        assertThat(resp.getStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(resp.getDependencies().get(0).getStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(resp.getDependencies().get(0).getMessage()).contains("not reachable");
    }

    // ── Database DOWN ─────────────────────────────────────────────────────────

    @Test
    void check_databaseDown_overallDown() throws Exception {
        when(blockingStub.getSystemInfo(any()))
                .thenReturn(GetSystemInfoResponse.newBuilder().setServerVersion("1.24").build());
        when(dataSource.getConnection()).thenThrow(new RuntimeException("db unavailable"));

        HealthCheckResponse resp = service.check();

        assertThat(resp.getStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(resp.getDependencies().get(1).getStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(resp.getDependencies().get(1).getMessage()).contains("not reachable");
    }

    // ── Both DOWN ─────────────────────────────────────────────────────────────

    @Test
    void check_bothDown_overallDown() throws Exception {
        when(blockingStub.getSystemInfo(any()))
                .thenThrow(new RuntimeException("temporal down"));
        when(dataSource.getConnection()).thenThrow(new RuntimeException("db down"));

        HealthCheckResponse resp = service.check();

        assertThat(resp.getStatus()).isEqualTo(HealthStatus.DOWN);
        assertThat(resp.getDependencies()).allMatch(d -> d.getStatus() == HealthStatus.DOWN);
    }

    // ── Response shape ────────────────────────────────────────────────────────

    @Test
    void check_responseContainsTimestampAndVersion() throws Exception {
        when(blockingStub.getSystemInfo(any()))
                .thenReturn(GetSystemInfoResponse.newBuilder().setServerVersion("1.24").build());
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);
        when(connection.getMetaData()).thenReturn(metaData);
        when(metaData.getURL()).thenReturn("jdbc:h2:mem:test");
        when(metaData.getDatabaseProductName()).thenReturn("H2");
        when(metaData.getDatabaseProductVersion()).thenReturn("2.2");

        HealthCheckResponse resp = service.check();

        assertThat(resp.getTimestamp()).isNotNull();
        assertThat(resp.getVersion()).isEqualTo("1.0.0");
    }
}
