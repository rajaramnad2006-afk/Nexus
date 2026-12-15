package com.nexus.core;

import java.util.List;

public record WorkflowDefinition(String workflowName, List<StepDefinition> steps) { }
