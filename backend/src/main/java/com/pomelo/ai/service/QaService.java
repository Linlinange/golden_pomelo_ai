package com.pomelo.ai.service;

import com.pomelo.ai.dto.QaRequest;
import com.pomelo.ai.dto.QaResponse;

public interface QaService {
    QaResponse ask(QaRequest request, String sessionId);
}
