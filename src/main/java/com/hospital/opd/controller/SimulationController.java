package com.hospital.opd.controller;

import com.hospital.opd.dto.ApiResponse;
import com.hospital.opd.service.SimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Controller for running the OPD day simulation.
 * 
 * This endpoint triggers a complete simulation of one OPD day
 * with 3 doctors, demonstrating all features of the token allocation system.
 */
@RestController
@RequestMapping("/api/simulation")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationService simulationService;

    /**
     * Run the complete OPD day simulation
     * POST /api/simulation/run
     * 
     * This will:
     * 1. Create 3 doctors with different specializations
     * 2. Set up time slots for each doctor (9-10, 10-11, 11-12)
     * 3. Simulate patient bookings from various sources
     * 4. Simulate cancellations and no-shows
     * 5. Simulate an emergency insertion
     * 6. Process some consultations
     * 7. Return comprehensive statistics
     */
    @PostMapping("/run")
    public ResponseEntity<ApiResponse<Map<String, Object>>> runSimulation() {
        Map<String, Object> result = simulationService.runDaySimulation();

        String status = (String) result.get("status");
        if ("SUCCESS".equals(status)) {
            return ResponseEntity.ok(
                    ApiResponse.success("OPD Day simulation completed successfully", result));
        } else {
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Simulation failed: " + result.get("error")));
        }
    }
}
