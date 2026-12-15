package com.nexus.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Turns a plain-English instruction into a definition without an LLM. */
public final class RuleBasedPlanner {

    public WorkflowDefinition plan(String instruction) {
        String text = instruction.toLowerCase(Locale.ROOT);
        Condition condition = null;
        if (text.contains("urgent") || text.contains("high priority")) condition = Condition.URGENT;
        else if (text.contains("negative") || text.contains("unhappy")) condition = Condition.NEGATIVE;
        else if (text.contains("positive")) condition = Condition.POSITIVE;

        boolean notify = text.contains("notify") || text.contains("alert") || text.contains("email") || text.contains("inform");
        boolean save = text.contains("save") || text.contains("store") || text.contains("database") || text.contains("record");

        List<StepDefinition> steps = new ArrayList<>();
        add(steps, StepType.RECEIVE_INPUT, null);
        add(steps, text.contains("sentiment") || text.contains("feedback")
                ? StepType.SENTIMENT_ANALYSIS : StepType.CLASSIFY, null);
        if (save) add(steps, StepType.SAVE_DATABASE, null);       // save everything first
        if (notify) {
            if (condition != null) add(steps, StepType.CONDITION_CHECK, condition); // then gate the alert
            add(steps, StepType.SEND_NOTIFICATION, null);
        }
        String name = instruction.strip();
        if (name.length() > 60) name = name.substring(0, 60).strip();
        return new WorkflowDefinition(name, List.copyOf(steps));
    }

    private static void add(List<StepDefinition> steps, StepType type, Condition condition) {
        steps.add(new StepDefinition(steps.size() + 1, type, condition));
    }
}
