package com.hospital.opd.controller;

import com.hospital.opd.dto.ApiResponse;
import com.hospital.opd.dto.TokenBookingRequest;
import com.hospital.opd.dto.TokenResponse;
import com.hospital.opd.service.TokenAllocationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tokens")
@RequiredArgsConstructor
public class TokenController {

    private final TokenAllocationService tokenAllocationService;

    @PostMapping("/book")
    public ResponseEntity<ApiResponse<TokenResponse>> bookToken(@Valid @RequestBody TokenBookingRequest request) {
        TokenResponse token = tokenAllocationService.bookToken(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Token booked", token));
    }

    @PostMapping("/emergency")
    public ResponseEntity<ApiResponse<TokenResponse>> bookEmergencyToken(
            @Valid @RequestBody TokenBookingRequest request) {
        TokenResponse token = tokenAllocationService.bookEmergencyToken(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success("Emergency token created", token));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TokenResponse>> getTokenById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(tokenAllocationService.getTokenById(id)));
    }

    @GetMapping("/slot/{slotId}")
    public ResponseEntity<ApiResponse<List<TokenResponse>>> getTokensBySlot(@PathVariable Long slotId) {
        return ResponseEntity.ok(ApiResponse.success(tokenAllocationService.getTokensBySlot(slotId)));
    }

    @GetMapping("/slot/{slotId}/queue")
    public ResponseEntity<ApiResponse<List<TokenResponse>>> getCurrentQueue(@PathVariable Long slotId) {
        return ResponseEntity.ok(ApiResponse.success(tokenAllocationService.getCurrentQueue(slotId)));
    }

    @GetMapping("/slot/{slotId}/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getQueueStats(@PathVariable Long slotId) {
        return ResponseEntity.ok(ApiResponse.success(tokenAllocationService.getQueueStats(slotId)));
    }

    @PostMapping("/slot/{slotId}/call-next")
    public ResponseEntity<ApiResponse<TokenResponse>> callNextToken(@PathVariable Long slotId) {
        TokenResponse token = tokenAllocationService.callNextToken(slotId);
        return ResponseEntity.ok(ApiResponse.success("Token called", token));
    }

    @PatchMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<TokenResponse>> completeToken(@PathVariable Long id) {
        TokenResponse token = tokenAllocationService.completeToken(id);
        return ResponseEntity.ok(ApiResponse.success("Completed", token));
    }

    @PatchMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<TokenResponse>> cancelToken(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "Cancelled by patient") String reason) {
        return ResponseEntity.ok(ApiResponse.success("Cancelled", tokenAllocationService.cancelToken(id, reason)));
    }

    @PatchMapping("/{id}/no-show")
    public ResponseEntity<ApiResponse<TokenResponse>> markNoShow(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("No-show recorded", tokenAllocationService.markNoShow(id)));
    }

    @PatchMapping("/{id}/reschedule")
    public ResponseEntity<ApiResponse<TokenResponse>> rescheduleToken(@PathVariable Long id,
            @RequestParam Long newSlotId) {
        TokenResponse token = tokenAllocationService.rescheduleToken(id, newSlotId);
        return ResponseEntity.ok(ApiResponse.success("Rescheduled", token));
    }
}
