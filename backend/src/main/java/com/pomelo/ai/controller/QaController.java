package com.pomelo.ai.controller;

import com.pomelo.ai.common.Result;
import com.pomelo.ai.dto.QaRequest;
import com.pomelo.ai.dto.QaResponse;
import com.pomelo.ai.service.QaService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/qa")
@RequiredArgsConstructor
public class QaController {

    private final QaService qaService;

    @PostMapping("/ask")
    public Result<QaResponse> ask(@RequestBody QaRequest request,
                                  @RequestParam(defaultValue = "") String sessionId) {
        if (sessionId.isEmpty()) {
            sessionId = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        }
        QaResponse resp = qaService.ask(request, sessionId);
        return Result.ok(resp);
    }
}
