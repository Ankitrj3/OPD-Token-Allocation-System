package com.hospital.opd.dto;

import com.hospital.opd.model.TokenSource;
import com.hospital.opd.model.TokenStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TokenResponse {

    private Long id;
    private String tokenNumber;
    private String patientName;
    private String patientPhone;
    private Integer patientAge;
    private TokenSource source;
    private TokenStatus status;
    private int queuePosition;
    private LocalDateTime createdAt;
    private LocalDateTime calledAt;
    private LocalDateTime completedAt;
    private String notes;
    private String reasonForVisit;

    private Long timeSlotId;
    private LocalTime slotStartTime;
    private LocalTime slotEndTime;
    private String doctorName;
    private String roomNumber;

    private Integer estimatedWaitMinutes;
}
