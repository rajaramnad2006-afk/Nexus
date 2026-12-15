package com.nexus.ai;

import com.nexus.core.Analysis;
import com.nexus.core.WorkflowDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    public record GenerateRequest(@NotBlank @Size(max = 2000) String instruction) { }
    public record AnalyseRequest(@NotBlank @Size(max = 4000) String message) { }

    private final PlannerAgent planner;
    private final ClassificationAgent classifier;

    public AiController(PlannerAgent planner, ClassificationAgent classifier) {
        this.planner = planner;
        this.classifier = classifier;
    }

    @PostMapping("/generate-workflow")
    WorkflowDefinition generate(@Valid @RequestBody GenerateRequest request) {
        return planner.plan(request.instruction());
    }

    @PostMapping("/analyse")
    Analysis analyse(@Valid @RequestBody AnalyseRequest request) {
        return classifier.analyse(request.message());
    }
}
