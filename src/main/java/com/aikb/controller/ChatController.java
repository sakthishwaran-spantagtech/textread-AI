package com.aikb.controller;

import com.aikb.dto.AnswerResponse;
import com.aikb.dto.ApiResponse;
import com.aikb.dto.QuestionRequest;
import com.aikb.service.RagService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final RagService ragService;

    @PostMapping("/ask")
    public ResponseEntity<ApiResponse<AnswerResponse>> ask(@Valid @RequestBody QuestionRequest request) {
        log.info("POST /api/chat/ask - question='{}', file='{}'",
                request.getQuestion(), request.getFileName());
        AnswerResponse answer = ragService.answer(request);
        return ResponseEntity.ok(ApiResponse.success(answer));
    }
}
