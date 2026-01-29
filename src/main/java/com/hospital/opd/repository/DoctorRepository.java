package com.hospital.opd.repository;

import com.hospital.opd.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findBySpecializationIgnoreCase(String specialization);

    List<Doctor> findByIsAvailableTrue();

    Optional<Doctor> findByRegistrationNumber(String registrationNumber);

    List<Doctor> findByNameContainingIgnoreCase(String name);

    @Query("SELECT DISTINCT d FROM Doctor d LEFT JOIN FETCH d.timeSlots")
    List<Doctor> findAllWithSlots();
}
