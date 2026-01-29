package com.hospital.opd.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "doctors")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Doctor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String specialization;

    @Column(name = "registration_number", unique = true)
    private String registrationNumber;

    @Column(name = "is_available")
    private boolean isAvailable = true;

    @Column(name = "room_number")
    private String roomNumber;

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TimeSlot> timeSlots = new ArrayList<>();

    public void addTimeSlot(TimeSlot slot) {
        timeSlots.add(slot);
        slot.setDoctor(this);
    }

    public void removeTimeSlot(TimeSlot slot) {
        timeSlots.remove(slot);
        slot.setDoctor(null);
    }
}
