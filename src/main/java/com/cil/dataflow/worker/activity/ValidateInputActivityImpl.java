package com.cil.dataflow.worker.activity;

import com.cil.dataflow.orchestrator.activities.DynamicActivity;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Java-side activity worker.
 *
 * <p>Handles activity name {@code "ValidateInputActivity"}.
 * All other activity names are rejected — they should be routed
 * to the Python worker task queue instead.
 */
@Slf4j
@Component
public class ValidateInputActivityImpl implements DynamicActivity {

    private static final String SUPPORTED_ACTIVITY = "ValidateInputActivity";
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String run(String activityName, Map<String, Object> input) {
        if (!SUPPORTED_ACTIVITY.equals(activityName)) {
            throw new UnsupportedOperationException(
                    "Activity '" + activityName + "' is not handled by the Java worker. " +
                    "Only '" + SUPPORTED_ACTIVITY + "' is supported on this task queue."
            );
        }

        log.info("[ValidateInputActivity] Starting validation. Input keys: {}", input.keySet());

        Map<String, Object> result = new HashMap<>();
        Map<String, String> validationErrors = new HashMap<>();

        // ── Required field checks ──────────────────────────────────────────
        List<String> requiredFields = List.of("documentType", "sourceId", "tenantId");
        for (String field : requiredFields) {
            if (!input.containsKey(field) || input.get(field) == null
                    || input.get(field).toString().isBlank()) {
                validationErrors.put(field, "Required field is missing or blank");
            }
        }

        // ── Business rule: documentType must be known ──────────────────────
        if (input.containsKey("documentType")) {
            String docType = input.get("documentType").toString();
            List<String> allowedTypes = List.of("PDF", "DOC", "DOCX", "JPG", "PNG", "UserDefined");
            if (!allowedTypes.contains(docType)) {
                validationErrors.put("documentType",
                        "Unknown documentType '" + docType + "'. Allowed: " + allowedTypes);
            }
        }

        boolean valid = validationErrors.isEmpty();
        result.put("activityName", SUPPORTED_ACTIVITY);
        result.put("status", valid ? "VALID" : "INVALID");
        result.put("validationErrors", validationErrors);
        result.put("validatedInput", input);

        if (valid) {
            log.info("[ValidateInputActivity] Validation passed.");
        } else {
            log.warn("[ValidateInputActivity] Validation failed: {}", validationErrors);
        }

        try {
            return mapper.writeValueAsString(result);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialise activity result", e);
        }
    }
}
