package com.hospital.opd;

import com.hospital.opd.dto.*;
import com.hospital.opd.model.TokenSource;
import com.hospital.opd.model.TokenStatus;
import com.hospital.opd.service.DoctorService;
import com.hospital.opd.service.TimeSlotService;
import com.hospital.opd.service.TokenAllocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the OPD Token Allocation Engine.
 * Tests the core token allocation algorithm and edge cases.
 */
@SpringBootTest
@Transactional
class TokenAllocationTests {

        @Autowired
        private DoctorService doctorService;

        @Autowired
        private TimeSlotService timeSlotService;

        @Autowired
        private TokenAllocationService tokenAllocationService;

        private DoctorResponse testDoctor;
        private TimeSlotResponse testSlot;

        @BeforeEach
        void setUp() {
                // Create a test doctor with unique registration number
                testDoctor = doctorService.createDoctor(DoctorRequest.builder()
                                .name("Dr. Test Doctor")
                                .specialization("General Medicine")
                                .registrationNumber("TEST-" + UUID.randomUUID().toString().substring(0, 8))
                                .roomNumber("Test-101")
                                .build());

                // Create a test time slot
                testSlot = timeSlotService.createTimeSlot(TimeSlotRequest.builder()
                                .doctorId(testDoctor.getId())
                                .date(LocalDate.now())
                                .startTime(LocalTime.of(9, 0))
                                .endTime(LocalTime.of(10, 0))
                                .maxCapacity(5)
                                .reservedForWalkin(1)
                                .reservedForEmergency(1)
                                .build());
        }

        @Test
        @DisplayName("Test basic token booking")
        void testBasicTokenBooking() {
                TokenResponse token = tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Test Patient")
                                .patientPhone("1234567890")
                                .patientAge(30)
                                .source(TokenSource.ONLINE_BOOKING)
                                .reasonForVisit("Test visit")
                                .build());

                assertNotNull(token);
                assertEquals("T001", token.getTokenNumber());
                assertEquals(TokenStatus.WAITING, token.getStatus());
                assertEquals(1, token.getQueuePosition());
        }

        @Test
        @DisplayName("Test priority-based queue ordering")
        void testPriorityOrdering() {
                // Book a walk-in (low priority)
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Walk-in Patient")
                                .source(TokenSource.WALK_IN)
                                .build());

                // Book an online booking (standard priority)
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Online Patient")
                                .source(TokenSource.ONLINE_BOOKING)
                                .build());

                // Book a paid priority patient (high priority)
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Priority Patient")
                                .source(TokenSource.PAID_PRIORITY)
                                .build());

                List<TokenResponse> queue = tokenAllocationService.getCurrentQueue(testSlot.getId());

                // Priority patient should be first in queue
                assertEquals("Priority Patient", queue.get(0).getPatientName());
                assertEquals(TokenSource.PAID_PRIORITY, queue.get(0).getSource());
        }

        @Test
        @DisplayName("Test emergency token insertion")
        void testEmergencyInsertion() {
                // Book some regular tokens first
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Regular Patient 1")
                                .source(TokenSource.ONLINE_BOOKING)
                                .build());

                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Regular Patient 2")
                                .source(TokenSource.PAID_PRIORITY)
                                .build());

                // Book emergency - should go to front
                TokenResponse emergency = tokenAllocationService.bookEmergencyToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Emergency Patient")
                                .reasonForVisit("Critical condition")
                                .build());

                assertEquals(TokenSource.EMERGENCY, emergency.getSource());
                assertEquals(1, emergency.getQueuePosition());

                // Verify emergency is at front of queue
                List<TokenResponse> queue = tokenAllocationService.getCurrentQueue(testSlot.getId());
                assertEquals("Emergency Patient", queue.get(0).getPatientName());
        }

        @Test
        @DisplayName("Test token cancellation")
        void testTokenCancellation() {
                TokenResponse token = tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Cancel Test Patient")
                                .source(TokenSource.ONLINE_BOOKING)
                                .build());

                TokenResponse cancelled = tokenAllocationService.cancelToken(token.getId(), "Patient request");

                assertEquals(TokenStatus.CANCELLED, cancelled.getStatus());
                assertTrue(cancelled.getNotes().contains("Patient request"));
        }

        @Test
        @DisplayName("Test no-show handling")
        void testNoShowHandling() {
                TokenResponse token = tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("No Show Patient")
                                .source(TokenSource.WALK_IN)
                                .build());

                TokenResponse noShow = tokenAllocationService.markNoShow(token.getId());

                assertEquals(TokenStatus.NO_SHOW, noShow.getStatus());
        }

        @Test
        @DisplayName("Test consultation flow")
        void testConsultationFlow() {
                // Book a token
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Consultation Test")
                                .source(TokenSource.ONLINE_BOOKING)
                                .build());

                // Call next token
                TokenResponse called = tokenAllocationService.callNextToken(testSlot.getId());
                assertEquals(TokenStatus.IN_CONSULTATION, called.getStatus());
                assertNotNull(called.getCalledAt());

                // Complete the token
                TokenResponse completed = tokenAllocationService.completeToken(called.getId());
                assertEquals(TokenStatus.COMPLETED, completed.getStatus());
                assertNotNull(completed.getCompletedAt());
        }

        @Test
        @DisplayName("Test queue statistics")
        void testQueueStatistics() {
                // Book multiple tokens
                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Patient 1")
                                .source(TokenSource.ONLINE_BOOKING)
                                .build());

                tokenAllocationService.bookToken(TokenBookingRequest.builder()
                                .timeSlotId(testSlot.getId())
                                .patientName("Patient 2")
                                .source(TokenSource.WALK_IN)
                                .build());

                var stats = tokenAllocationService.getQueueStats(testSlot.getId());

                assertEquals(2L, stats.get("totalTokens"));
                assertEquals(2L, stats.get("waitingCount"));
                assertNotNull(stats.get("sourceBreakdown"));
        }

        @Test
        @DisplayName("Test slot delay handling")
        void testSlotDelayHandling() {
                TimeSlotResponse delayed = timeSlotService.markSlotDelayed(testSlot.getId(), 15);

                assertTrue(delayed.isDelayed());
                assertEquals(15, delayed.getDelayMinutes());

                // Clear delay
                TimeSlotResponse cleared = timeSlotService.clearSlotDelay(testSlot.getId());
                assertFalse(cleared.isDelayed());
                assertEquals(0, cleared.getDelayMinutes());
        }
}
