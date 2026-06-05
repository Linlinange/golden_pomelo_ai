package com.pomelo.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuizQuestionVO {
    private Long id;
    private String questionText;
    private String questionType;
    private Integer sortOrder;
    private List<QuizOptionVO> options;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QuizOptionVO {
        private Long id;
        private String optionText;
        private String optionIcon;
        private Integer sortOrder;
    }
}