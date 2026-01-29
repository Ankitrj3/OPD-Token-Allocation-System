package com.hospital.opd.service;

import com.hospital.opd.dto.TimeSlotRequest;
import com.hospital.opd.dto.TimeSlotResponse;
import com.hospital.opd.exception.InvalidOperationException;
import com.hospital.opd.exception.ResourceNotFoundException;
import com.hospital.opd.model.Doctor;
import com.hospital.opd.model.TimeSlot;
import com.hospital.opd.repository.DoctorRepository;
import com.hospital.opd.repository.TimeSlotRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TimeSlotService {

    private static final Logger logger = LoggerFactory.getLogger(TimeSlotService.class);

    private final TimeSlotRepository timeSlotRepository;
    private final DoctorRepository doctorRepository;

    @Transactional
    public TimeSlotResponse createTimeSlot(TimeSlotRequest request) {
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", request.getDoctorId()));

        if (request.getEndTime().isBefore(request.getStartTime())
                || request.getEndTime().equals(request.getStartTime())) {
            throw new InvalidOperationException("Invalid time range");
        }

        List<TimeSlot> overlapping = timeSlotRepository.findOverlappingSlots(
                request.getDoctorId(), request.getDate(), request.getStartTime(), request.getEndTime());

        if (!overlapping.isEmpty()) {
            throw new InvalidOperationException("Slot overlaps with existing schedule");
        }

        TimeSlot timeSlot = TimeSlot.builder()
                .doctor(doctor)
                .date(request.getDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .maxCapacity(request.getMaxCapacity())
                .reservedForWalkin(request.getReservedForWalkin() != null ? request.getReservedForWalkin() : 2)
                .reservedForEmergency(request.getReservedForEmergency() != null ? request.getReservedForEmergency() : 1)
                .build();

        TimeSlot savedSlot = timeSlotRepository.save(timeSlot);
        logger.info("Created slot for {}", doctor.getName());
        return mapToResponse(savedSlot);
    }

    public List<TimeSlotResponse> getSlotsByDoctorAndDate(Long doctorId, LocalDate date) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException("Doctor", doctorId);
        }
        return timeSlotRepository.findByDoctorIdAndDate(doctorId, date).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<TimeSlotResponse> getAvailableSlots(LocalDate date) {
        return timeSlotRepository.findAvailableSlotsByDate(date).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    public List<TimeSlotResponse> getAllSlotsByDate(LocalDate date) {
        return timeSlotRepository.findByDate(date).stream()
                .map(this::mapToResponse).collect(Collectors.toList());
    }

    public TimeSlotResponse getSlotById(Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));
        return mapToResponse(slot);
    }

    @Transactional
    public TimeSlotResponse markSlotDelayed(Long slotId, int delayMinutes) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));
        slot.setDelayed(true);
        slot.setDelayMinutes(delayMinutes);
        return mapToResponse(timeSlotRepository.save(slot));
    }

    @Transactional
    public TimeSlotResponse clearSlotDelay(Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));
        slot.setDelayed(false);
        slot.setDelayMinutes(0);
        return mapToResponse(timeSlotRepository.save(slot));
    }

    @Transactional
    public TimeSlotResponse updateSlotCapacity(Long slotId, int newCapacity) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (newCapacity < slot.getActiveTokenCount()) {
            throw new InvalidOperationException("Capacity too low for current tokens");
        }

        slot.setMaxCapacity(newCapacity);
        return mapToResponse(timeSlotRepository.save(slot));
    }

    @Transactional
    public void deleteSlot(Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        if (slot.getActiveTokenCount() > 0) {
            throw new InvalidOperationException("Cannot delete slot with active patients");
        }
        timeSlotRepository.delete(slot);
    }

    private TimeSlotResponse mapToResponse(TimeSlot slot) {
        long currentCount = slot.getActiveTokenCount();
        int availableSlots = slot.getMaxCapacity() - (int) currentCount;

        String status = "Available";
        if (availableSlots <= 0)
            status = "Full";
        else if (availableSlots <= 2)
            status = "Almost Full";

        return TimeSlotResponse.builder()
                .id(slot.getId())
                .doctorId(slot.getDoctor().getId())
                .doctorName(slot.getDoctor().getName())
                .date(slot.getDate())
                .startTime(slot.getStartTime())
                .endTime(slot.getEndTime())
                .maxCapacity(slot.getMaxCapacity())
                .reservedForWalkin(slot.getReservedForWalkin())
                .reservedForEmergency(slot.getReservedForEmergency())
                .currentTokenCount(currentCount)
                .availableSlots(availableSlots)
                .isDelayed(slot.isDelayed())
                .delayMinutes(slot.getDelayMinutes())
                .status(status)
                .build();
    }
}
