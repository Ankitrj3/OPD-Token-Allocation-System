package com.hospital.opd.dto;

import com.hospital.opd.model.TokenSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for booking a new token
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenBookingRequest {

    @NotNull(message = "Time slot ID is required")
    private Long timeSlotId;

    @NotBlank(message = "Patient name is required")
    private String patientName;

    private String patientPhone;

    private Integer patientAge;

    @NotNull(message = "Token source is required")
    private TokenSource source;

    private String reasonForVisit;

    private String notes;
}
