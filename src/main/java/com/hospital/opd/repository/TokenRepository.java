package com.hospital.opd.repository;

import com.hospital.opd.model.Token;
import com.hospital.opd.model.TokenSource;
import com.hospital.opd.model.TokenStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface TokenRepository extends JpaRepository<Token, Long> {

        List<Token> findByTimeSlotIdOrderByQueuePosition(Long timeSlotId);

        @Query("SELECT t FROM Token t WHERE t.timeSlot.id = :timeSlotId " +
                        "AND t.status NOT IN ('CANCELLED', 'NO_SHOW') " +
                        "ORDER BY t.queuePosition")
        List<Token> findActiveTokensByTimeSlot(@Param("timeSlotId") Long timeSlotId);

        List<Token> findByTimeSlotIdAndStatus(Long timeSlotId, TokenStatus status);

        List<Token> findByTimeSlotIdAndSource(Long timeSlotId, TokenSource source);

        @Query("SELECT t FROM Token t WHERE t.timeSlot.id = :timeSlotId " +
                        "AND t.status = 'WAITING' " +
                        "ORDER BY t.queuePosition")
        List<Token> findWaitingTokens(@Param("timeSlotId") Long timeSlotId);

        @Query("SELECT COUNT(t) FROM Token t WHERE t.timeSlot.id = :timeSlotId " +
                        "AND t.source = :source " +
                        "AND t.status NOT IN ('CANCELLED', 'NO_SHOW')")
        long countBySlotAndSource(@Param("timeSlotId") Long timeSlotId, @Param("source") TokenSource source);

        @Query("SELECT COALESCE(MAX(t.queuePosition), 0) FROM Token t WHERE t.timeSlot.id = :timeSlotId")
        int getMaxQueuePosition(@Param("timeSlotId") Long timeSlotId);

        @Query("SELECT t FROM Token t WHERE t.tokenNumber = :tokenNumber " +
                        "AND t.timeSlot.doctor.id = :doctorId " +
                        "AND t.timeSlot.date = :date")
        Optional<Token> findByTokenNumberAndDoctorAndDate(@Param("tokenNumber") String tokenNumber,
                        @Param("doctorId") Long doctorId,
                        @Param("date") LocalDate date);

        @Query("SELECT COUNT(t) FROM Token t WHERE t.timeSlot.doctor.id = :doctorId " +
                        "AND t.timeSlot.date = :date")
        long countTokensByDoctorAndDate(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);

        List<Token> findByPatientPhoneOrderByCreatedAtDesc(String patientPhone);

        @Query("SELECT t.status, COUNT(t) FROM Token t WHERE t.timeSlot.date = :date GROUP BY t.status")
        List<Object[]> getStatusCountsByDate(@Param("date") LocalDate date);
}
