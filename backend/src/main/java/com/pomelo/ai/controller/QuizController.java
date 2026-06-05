package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.QuizQuestionVO;
import com.pomelo.ai.dto.QuizSubmitRequest;
import com.pomelo.ai.dto.RecommendResultVO;
import com.pomelo.ai.service.QuizService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @GetMapping("/questions")
    public Result<List<QuizQuestionVO>> questions(
            @RequestParam(defaultValue = "WEB") String platform) {
        return Result.ok(quizService.getQuestions(platform));
    }

    @PostMapping("/submit")
    public Result<RecommendResultVO> submit(@RequestBody QuizSubmitRequest request) {
        try {
            return Result.ok(quizService.submit(request));
        } catch (RuntimeException e) {
            return Result.fail(400, e.getMessage());
        }
    }
}