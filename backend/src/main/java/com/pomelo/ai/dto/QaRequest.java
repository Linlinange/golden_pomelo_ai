package com.pomelo.ai.dto;

import lombok.Data;

@Data
public class QaRequest {
    private Long productId;
    private String question;
}
