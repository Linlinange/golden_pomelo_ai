package com.pomelo.ai.service;

import com.pomelo.ai.dto.QuizQuestionVO;
import com.pomelo.ai.dto.QuizSubmitRequest;
import com.pomelo.ai.dto.RecommendResultVO;
import java.util.List;

public interface QuizService {
    List<QuizQuestionVO> getQuestions(String platform);
    RecommendResultVO submit(QuizSubmitRequest request);
}
