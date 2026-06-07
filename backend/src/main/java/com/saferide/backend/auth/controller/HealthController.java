package com.saferide.backend.auth.controller;

import com.saferide.backend.config.ApiConfig;
import com.saferide.backend.shared.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping(ApiConfig.API_V1)
public class HealthController {

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> health() {
        log.debug("Health check requested");
        Map<String, Object> data = Map.of(
                "service", "SafeRide API",
                "status", "UP",
                "version", "1.0.0",
                "timestamp", Instant.now()
        );
        return ResponseEntity.ok(ApiResponse.success(data, "Service is running"));
    }
}
