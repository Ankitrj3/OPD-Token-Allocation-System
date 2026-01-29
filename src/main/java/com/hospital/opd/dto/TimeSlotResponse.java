package com.hospital.opd.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * DTO for time slot response
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeSlotResponse {
    
    private Long id;
    private Long doctorId;
    private String doctorName;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private int maxCapacity;
    private int reservedForWalkin;
    private int reservedForEmergency;
    private long currentTokenCount;
    private int availableSlots;
    private boolean isDelayed;
    private int delayMinutes;
    private String status;  // "Available", "Full", "Almost Full"
}
