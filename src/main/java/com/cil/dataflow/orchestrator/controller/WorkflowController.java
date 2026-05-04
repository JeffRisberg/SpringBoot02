package com.cil.dataflow.orchestrator.controller;

import com.cil.dataflow.orchestrator.dto.*;
import com.cil.dataflow.orchestrator.service.WorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API for managing and executing Temporal workflow definitions.
 *
 * <pre>
 * POST   /api/workflows                      – create a new workflow definition
 * GET    /api/workflows                      – list all workflow definitions
 * GET    /api/workflows/{id}                 – get one workflow definition
 * POST   /api/workflows/{id}/execute         – start a workflow execution
 * POST   /api/workflows/sample/load          – load the built-in sample workflow
 * </pre>
 */
@RestController
@RequestMapping("/api/workflows")
@RequiredArgsConstructor
public class WorkflowController {

    private final WorkflowService workflowService;

    // ── Create ────────────────────────────────────────────────────────────────

    @PostMapping
    public ResponseEntity<WorkflowDefinitionResponse> create(
            @Valid @RequestBody CreateWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowService.create(request));
    }

    // ── List ──────────────────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<WorkflowDefinitionResponse>> listAll() {
        return ResponseEntity.ok(workflowService.listAll());
    }

    // ── Get by ID ─────────────────────────────────────────────────────────────

    @GetMapping("/{id}")
    public ResponseEntity<WorkflowDefinitionResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(workflowService.getById(id));
    }

    // ── Execute ───────────────────────────────────────────────────────────────

    @PostMapping("/{id}/execute")
    public ResponseEntity<ExecuteWorkflowResponse> execute(
            @PathVariable String id,
            @RequestBody(required = false) ExecuteWorkflowRequest request) {
        ExecuteWorkflowRequest req = request != null ? request : new ExecuteWorkflowRequest();
        return ResponseEntity.accepted().body(workflowService.execute(id, req));
    }

    // ── Sample loader ─────────────────────────────────────────────────────────

    @PostMapping("/sample/load")
    public ResponseEntity<WorkflowDefinitionResponse> loadSample() {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(workflowService.loadSample());
    }

    // ── Error handling ────────────────────────────────────────────────────────

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}
