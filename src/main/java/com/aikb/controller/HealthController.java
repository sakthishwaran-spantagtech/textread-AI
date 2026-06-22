package com.aikb.controller;

import com.aikb.config.OllamaProperties;
import com.aikb.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
@RequiredArgsConstructor
public class HealthController {

    private final OllamaProperties ollamaProperties;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        Map<String, Object> info = Map.of(
                "status", "UP",
                "model", ollamaProperties.getModel(),
                "ollamaUrl", ollamaProperties.getBaseUrl());
        return ResponseEntity.ok(ApiResponse.success(info));
    }
}
