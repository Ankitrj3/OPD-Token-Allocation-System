package com.hospital.opd.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO for creating a time slot for a doctor
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeSlotRequest {
    
    @NotNull(message = "Doctor ID is required")
    private Long doctorId;
    
    @NotNull(message = "Date is required")
    private LocalDate date;
    
    @NotNull(message = "Start time is required")
    private LocalTime startTime;
    
    @NotNull(message = "End time is required")
    private LocalTime endTime;
    
    @Min(value = 1, message = "Capacity must be at least 1")
    private int maxCapacity;
    
    // Optional: override defaults
    private Integer reservedForWalkin;
    private Integer reservedForEmergency;
}
