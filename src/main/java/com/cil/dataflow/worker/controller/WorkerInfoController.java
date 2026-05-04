package com.cil.dataflow.worker.controller;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/**
 * Legacy worker info endpoint — redirects to the canonical health endpoint.
 * Kept for backward compatibility.
 *
 * @deprecated Use {@code GET /api/health} instead.
 */
@Deprecated(since = "1.0.0", forRemoval = false)
@RestController
@RequestMapping("/api/worker")
public class WorkerInfoController {

    /**
     * Redirects to {@code GET /api/health}.
     */
    @GetMapping("/health")
    public void health(HttpServletResponse response) throws IOException {
        response.sendRedirect("/api/health");
    }
}

