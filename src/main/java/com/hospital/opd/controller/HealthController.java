package com.hospital.opd.controller;

import com.hospital.opd.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check and info controller
 */
@RestController
@RequestMapping("/api")
public class HealthController {

    /**
     * Health check endpoint
     * GET /api/health
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, Object>>> healthCheck() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "UP");
        health.put("service", "OPD Token Allocation Engine");
        health.put("timestamp", LocalDateTime.now().toString());
        health.put("version", "1.0.0");

        return ResponseEntity.ok(ApiResponse.success(health));
    }

    /**
     * API documentation overview
     * GET /api/info
     */
    @GetMapping("/info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> apiInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("application", "OPD Token Allocation Engine");
        info.put("version", "1.0.0");
        info.put("description", "Token allocation system for hospital OPD with elastic capacity management");

        Map<String, String> endpoints = new LinkedHashMap<>();
        endpoints.put("Doctors", "/api/doctors - Doctor management");
        endpoints.put("Time Slots", "/api/slots - Time slot management");
        endpoints.put("Tokens", "/api/tokens - Token booking and queue management");
        endpoints.put("Simulation", "/api/simulation/run - Run OPD day simulation");
        endpoints.put("Health", "/api/health - Health check");

        info.put("endpoints", endpoints);

        return ResponseEntity.ok(ApiResponse.success(info));
    }
}
