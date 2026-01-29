package com.hospital.opd.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating a new doctor
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorRequest {
    
    @NotBlank(message = "Doctor name is required")
    private String name;
    
    @NotBlank(message = "Specialization is required")
    private String specialization;
    
    private String registrationNumber;
    
    private String roomNumber;
}
