package com.hospital.opd.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "time_slots")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    @Column(nullable = false)
    private LocalDate date;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "max_capacity", nullable = false)
    private int maxCapacity;

    @Column(name = "reserved_for_walkin")
    @Builder.Default
    private int reservedForWalkin = 2;

    @Column(name = "reserved_for_emergency")
    @Builder.Default
    private int reservedForEmergency = 1;

    @Column(name = "is_delayed")
    @Builder.Default
    private boolean isDelayed = false;

    @Column(name = "delay_minutes")
    @Builder.Default
    private int delayMinutes = 0;

    @OneToMany(mappedBy = "timeSlot", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Token> tokens = new ArrayList<>();

    public int getOnlineBookingCapacity() {
        return maxCapacity - reservedForWalkin - reservedForEmergency;
    }

    public long getActiveTokenCount() {
        return tokens.stream()
                .filter(t -> t.getStatus() != TokenStatus.CANCELLED && t.getStatus() != TokenStatus.NO_SHOW)
                .count();
    }

    public boolean hasAvailableCapacity() {
        return getActiveTokenCount() < maxCapacity;
    }

    public boolean hasWalkinSlots() {
        long walkinCount = tokens.stream()
                .filter(t -> t.getSource() == TokenSource.WALK_IN)
                .filter(t -> t.getStatus() != TokenStatus.CANCELLED && t.getStatus() != TokenStatus.NO_SHOW)
                .count();
        return walkinCount < reservedForWalkin || hasAvailableCapacity();
    }
}
