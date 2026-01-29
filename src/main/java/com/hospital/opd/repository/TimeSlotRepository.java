package com.hospital.opd.repository;

import com.hospital.opd.model.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

        List<TimeSlot> findByDoctorIdAndDate(Long doctorId, LocalDate date);

        List<TimeSlot> findByDate(LocalDate date);

        @Query("SELECT ts FROM TimeSlot ts WHERE ts.date = :date " +
                        "AND (SELECT COUNT(t) FROM Token t WHERE t.timeSlot = ts " +
                        "AND t.status NOT IN ('CANCELLED', 'NO_SHOW')) < ts.maxCapacity")
        List<TimeSlot> findAvailableSlotsByDate(@Param("date") LocalDate date);

        List<TimeSlot> findByDoctorIdAndDateBetween(Long doctorId, LocalDate startDate, LocalDate endDate);

        @Query("SELECT ts FROM TimeSlot ts WHERE ts.doctor.id = :doctorId " +
                        "AND ts.date = :date AND ts.startTime >= :currentTime " +
                        "ORDER BY ts.startTime")
        List<TimeSlot> findUpcomingSlotsByDoctor(@Param("doctorId") Long doctorId,
                        @Param("date") LocalDate date,
                        @Param("currentTime") LocalTime currentTime);

        @Query("SELECT ts FROM TimeSlot ts WHERE ts.doctor.id = :doctorId " +
                        "AND ts.date = :date " +
                        "AND ((ts.startTime <= :startTime AND ts.endTime > :startTime) " +
                        "OR (ts.startTime < :endTime AND ts.endTime >= :endTime) " +
                        "OR (ts.startTime >= :startTime AND ts.endTime <= :endTime))")
        List<TimeSlot> findOverlappingSlots(@Param("doctorId") Long doctorId,
                        @Param("date") LocalDate date,
                        @Param("startTime") LocalTime startTime,
                        @Param("endTime") LocalTime endTime);
}
