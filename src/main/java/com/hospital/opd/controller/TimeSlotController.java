package com.hospital.opd.controller;

import com.hospital.opd.dto.ApiResponse;
import com.hospital.opd.dto.TimeSlotRequest;
import com.hospital.opd.dto.TimeSlotResponse;
import com.hospital.opd.service.TimeSlotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST controller for managing time slots.
 */
@RestController
@RequestMapping("/api/slots")
@RequiredArgsConstructor
public class TimeSlotController {

    private final TimeSlotService timeSlotService;

    /**
     * Create a new time slot
     * POST /api/slots
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TimeSlotResponse>> createSlot(
            @Valid @RequestBody TimeSlotRequest request) {

        TimeSlotResponse slot = timeSlotService.createTimeSlot(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Time slot created successfully", slot));
    }

    /**
     * Get slot by ID
     * GET /api/slots/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TimeSlotResponse>> getSlotById(@PathVariable Long id) {
        TimeSlotResponse slot = timeSlotService.getSlotById(id);
        return ResponseEntity.ok(ApiResponse.success(slot));
    }

    /**
     * Get slots for a specific date
     * GET /api/slots/date/{date}
     */
    @GetMapping("/date/{date}")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getSlotsByDate(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<TimeSlotResponse> slots = timeSlotService.getAllSlotsByDate(date);
        return ResponseEntity.ok(ApiResponse.success(slots));
    }

    /**
     * Get available slots for a date
     * GET /api/slots/available?date=2024-01-15
     */
    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getAvailableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<TimeSlotResponse> slots = timeSlotService.getAvailableSlots(date);
        return ResponseEntity.ok(ApiResponse.success(slots));
    }

    /**
     * Get slots for a doctor on a specific date
     * GET /api/slots/doctor/{doctorId}/date/{date}
     */
    @GetMapping("/doctor/{doctorId}/date/{date}")
    public ResponseEntity<ApiResponse<List<TimeSlotResponse>>> getSlotsByDoctorAndDate(
            @PathVariable Long doctorId,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<TimeSlotResponse> slots = timeSlotService.getSlotsByDoctorAndDate(doctorId, date);
        return ResponseEntity.ok(ApiResponse.success(slots));
    }

    /**
     * Mark slot as delayed
     * PATCH /api/slots/{id}/delay
     */
    @PatchMapping("/{id}/delay")
    public ResponseEntity<ApiResponse<TimeSlotResponse>> markSlotDelayed(
            @PathVariable Long id,
            @RequestParam int minutes) {

        TimeSlotResponse slot = timeSlotService.markSlotDelayed(id, minutes);
        return ResponseEntity.ok(ApiResponse.success("Slot marked as delayed", slot));
    }

    /**
     * Clear delay for a slot
     * DELETE /api/slots/{id}/delay
     */
    @DeleteMapping("/{id}/delay")
    public ResponseEntity<ApiResponse<TimeSlotResponse>> clearSlotDelay(@PathVariable Long id) {
        TimeSlotResponse slot = timeSlotService.clearSlotDelay(id);
        return ResponseEntity.ok(ApiResponse.success("Delay cleared", slot));
    }

    /**
     * Update slot capacity
     * PATCH /api/slots/{id}/capacity
     */
    @PatchMapping("/{id}/capacity")
    public ResponseEntity<ApiResponse<TimeSlotResponse>> updateCapacity(
            @PathVariable Long id,
            @RequestParam int capacity) {

        TimeSlotResponse slot = timeSlotService.updateSlotCapacity(id, capacity);
        return ResponseEntity.ok(ApiResponse.success("Capacity updated", slot));
    }

    /**
     * Delete a slot (only if empty)
     * DELETE /api/slots/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSlot(@PathVariable Long id) {
        timeSlotService.deleteSlot(id);
        return ResponseEntity.ok(ApiResponse.success("Slot deleted successfully", null));
    }
}
