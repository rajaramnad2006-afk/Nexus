package com.nexus.execution;

import com.nexus.ai.ClassificationAgent;
import com.nexus.complaint.Complaint;
import com.nexus.complaint.ComplaintRepository;
import com.nexus.core.ExecutionContext;
import com.nexus.core.NonRetryableException;
import com.nexus.core.StepDefinition;
import com.nexus.notification.NotificationService;
import org.springframework.stereotype.Component;

/**
 * The only place where a step causes side effects. Each approved StepType maps to one Java method,
 * so there is no way for AI output to run anything else. Every operation is safe to repeat.
 */
@Component
public class ExecutionAgent {
    private final ClassificationAgent classifier;
    private final ComplaintRepository complaints;
    private final NotificationService notifications;

    public ExecutionAgent(ClassificationAgent classifier, ComplaintRepository complaints,
                          NotificationService notifications) {
        this.classifier = classifier;
        this.complaints = complaints;
        this.notifications = notifications;
    }

    ExecutionContext execute(Execution execution, StepDefinition step, ExecutionContext context) {
        return switch (step.type()) {
            case RECEIVE_INPUT -> {
                if (context.message() == null || context.message().isBlank()) {
                    throw new NonRetryableException("Input message is empty");
                }
                yield context;
            }
            case CLASSIFY, SENTIMENT_ANALYSIS -> context.analysis() != null
                    ? context
                    : context.withAnalysis(classifier.analyse(context.message()));
            case SAVE_DATABASE -> {
                if (!complaints.existsByExecutionId(execution.getId())) {
                    complaints.save(new Complaint(execution.getUserId(), execution.getId(), context));
                }
                yield context;
            }
            case SEND_NOTIFICATION -> {
                notifications.send(execution.getUserId(), execution.getId(), step.step(), describe(context));
                yield context;
            }
            case CONDITION_CHECK -> context;   // evaluated by the engine itself
        };
    }

    private static String describe(ExecutionContext context) {
        var a = context.analysis();
        String text = context.message().length() > 200 ? context.message().substring(0, 200) + "..." : context.message();
        if (a == null) return "New input: " + text;
        return a.priority() + " " + a.category() + " message assigned to " + a.department() + ": " + text;
    }
}
