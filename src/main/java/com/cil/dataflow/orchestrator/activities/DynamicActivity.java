package com.cil.dataflow.orchestrator.activities;

import io.temporal.activity.ActivityInterface;
import io.temporal.activity.ActivityMethod;

import java.util.Map;

/**
 * Generic dynamic activity interface.
 * A single interface is used for all activities; routing is done by activityName.
 * Each worker only handles the activityName(s) it knows about.
 */
@ActivityInterface
public interface DynamicActivity {

    /**
     * Execute an activity by name.
     *
     * @param activityName the logical name of the activity to execute
     * @param input        key/value parameters for the activity
     * @return JSON result string
     */
    @ActivityMethod
    String run(String activityName, Map<String, Object> input);
}
