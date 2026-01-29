package com.hospital.opd.service;

import com.hospital.opd.dto.DoctorRequest;
import com.hospital.opd.dto.DoctorResponse;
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
public class DoctorService {

    private static final Logger logger = LoggerFactory.getLogger(DoctorService.class);

    private final DoctorRepository doctorRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Transactional
    public DoctorResponse createDoctor(DoctorRequest request) {
        Doctor doctor = Doctor.builder()
                .name(request.getName())
                .specialization(request.getSpecialization())
                .registrationNumber(request.getRegistrationNumber())
                .roomNumber(request.getRoomNumber())
                .isAvailable(true)
                .build();

        Doctor savedDoctor = doctorRepository.save(doctor);
        logger.info("Created doctor: {}", savedDoctor.getName());
        return mapToResponse(savedDoctor, LocalDate.now());
    }

    public List<DoctorResponse> getAllDoctors() {
        LocalDate today = LocalDate.now();
        return doctorRepository.findAll().stream()
                .map(doc -> mapToResponse(doc, today))
                .collect(Collectors.toList());
    }

    public DoctorResponse getDoctorById(Long id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
        return mapToResponse(doctor, LocalDate.now());
    }

    public List<DoctorResponse> getAvailableDoctors() {
        LocalDate today = LocalDate.now();
        return doctorRepository.findByIsAvailableTrue().stream()
                .map(doc -> mapToResponse(doc, today))
                .collect(Collectors.toList());
    }

    public List<DoctorResponse> getDoctorsBySpecialization(String specialization) {
        LocalDate today = LocalDate.now();
        return doctorRepository.findBySpecializationIgnoreCase(specialization).stream()
                .map(doc -> mapToResponse(doc, today))
                .collect(Collectors.toList());
    }

    @Transactional
    public DoctorResponse updateAvailability(Long doctorId, boolean isAvailable) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));

        doctor.setAvailable(isAvailable);
        Doctor updatedDoctor = doctorRepository.save(doctor);
        return mapToResponse(updatedDoctor, LocalDate.now());
    }

    @Transactional
    public DoctorResponse updateDoctor(Long doctorId, DoctorRequest request) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));

        if (request.getName() != null)
            doctor.setName(request.getName());
        if (request.getSpecialization() != null)
            doctor.setSpecialization(request.getSpecialization());
        if (request.getRoomNumber() != null)
            doctor.setRoomNumber(request.getRoomNumber());
        if (request.getRegistrationNumber() != null)
            doctor.setRegistrationNumber(request.getRegistrationNumber());

        Doctor updatedDoctor = doctorRepository.save(doctor);
        return mapToResponse(updatedDoctor, LocalDate.now());
    }

    @Transactional
    public void deleteDoctor(Long doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new ResourceNotFoundException("Doctor", doctorId);
        }
        doctorRepository.deleteById(doctorId);
    }

    private DoctorResponse mapToResponse(Doctor doctor, LocalDate date) {
        List<TimeSlot> todaySlots = timeSlotRepository.findByDoctorIdAndDate(doctor.getId(), date);

        int totalSlots = todaySlots.size();
        int availableSlots = (int) todaySlots.stream()
                .filter(TimeSlot::hasAvailableCapacity)
                .count();

        return DoctorResponse.builder()
                .id(doctor.getId())
                .name(doctor.getName())
                .specialization(doctor.getSpecialization())
                .registrationNumber(doctor.getRegistrationNumber())
                .roomNumber(doctor.getRoomNumber())
                .isAvailable(doctor.isAvailable())
                .totalSlotsToday(totalSlots)
                .availableSlotsToday(availableSlots)
                .build();
    }
}
