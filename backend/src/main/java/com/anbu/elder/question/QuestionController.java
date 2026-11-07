package com.anbu.elder.question;

import com.anbu.elder.question.QuestionDtos.CreateFixedQuestionRequest;
import com.anbu.elder.question.QuestionDtos.FixedQuestionView;
import com.anbu.elder.question.QuestionDtos.QuestionConfigResponse;
import com.anbu.elder.question.QuestionDtos.UpdateFixedQuestionRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/elders/{elderId}")
public class QuestionController {

    private final FixedQuestionService fixedQuestions;
    private final QuestionConfigService configs;

    public QuestionController(FixedQuestionService fixedQuestions, QuestionConfigService configs) {
        this.fixedQuestions = fixedQuestions;
        this.configs = configs;
    }

    @GetMapping("/question-config")
    public QuestionConfigResponse getConfig(@PathVariable UUID elderId) {
        return configs.get(elderId);
    }

    @PutMapping("/question-config")
    public QuestionConfigResponse activateConfig(@PathVariable UUID elderId) {
        return configs.activate(elderId);
    }

    @GetMapping("/fixed-questions")
    public Map<String, List<FixedQuestionView>> listFixed(@PathVariable UUID elderId) {
        return Map.of("items", fixedQuestions.list(elderId));
    }

    @PostMapping("/fixed-questions")
    @ResponseStatus(HttpStatus.CREATED)
    public FixedQuestionView createFixed(@PathVariable UUID elderId, @Valid @RequestBody CreateFixedQuestionRequest req) {
        return fixedQuestions.create(elderId, req);
    }

    @PatchMapping("/fixed-questions/{fixedQuestionId}")
    public FixedQuestionView updateFixed(@PathVariable UUID elderId, @PathVariable UUID fixedQuestionId,
                                         @Valid @RequestBody UpdateFixedQuestionRequest req) {
        return fixedQuestions.update(elderId, fixedQuestionId, req);
    }

    @DeleteMapping("/fixed-questions/{fixedQuestionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFixed(@PathVariable UUID elderId, @PathVariable UUID fixedQuestionId) {
        fixedQuestions.delete(elderId, fixedQuestionId);
    }
}
