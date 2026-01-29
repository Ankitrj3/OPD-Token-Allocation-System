package com.hospital.opd.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO for doctor response (what we send back to clients)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorResponse {
    
    private Long id;
    private String name;
    private String specialization;
    private String registrationNumber;
    private String roomNumber;
    private boolean isAvailable;
    private int totalSlotsToday;
    private int availableSlotsToday;
}
