package com.hospital.opd.service;

import com.hospital.opd.dto.*;
import com.hospital.opd.model.TokenSource;
import com.hospital.opd.model.TokenStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class SimulationService {

    private static final Logger logger = LoggerFactory.getLogger(SimulationService.class);

    private final DoctorService doctorService;
    private final TimeSlotService timeSlotService;
    private final TokenAllocationService tokenAllocationService;
    private final com.hospital.opd.repository.DoctorRepository doctorRepository;

    public Map<String, Object> runDaySimulation() {
        logger.info("Starting day simulation...");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("simulationDate", LocalDate.now().toString());
        result.put("startTime", System.currentTimeMillis());

        try {
            // Setup doctors and their schedules
            List<DoctorResponse> doctors = setupDoctors();
            result.put("doctorsCreated", doctors.size());

            List<TimeSlotResponse> slots = setupTimeSlots(doctors);
            result.put("timeSlotsCreated", slots.size());

            // Run patient bookings
            List<TokenResponse> tokens = simulatePatientBookings(slots);
            result.put("tokensBooked", tokens.size());

            // Simulate churn (cancel/no-show)
            Map<String, Integer> statusChanges = simulateCancellationsAndNoShows(tokens);
            result.put("statusChanges", statusChanges);

            // Insert an emergency case
            TokenResponse emergencyToken = simulateEmergency(slots.get(0));
            result.put("emergencyToken", emergencyToken.getTokenNumber());

            // Simulate actual consultations happening
            Map<String, Object> consultationStats = simulateConsultations(slots.get(0).getId());
            result.put("consultationSimulation", consultationStats);

            // Final stats for each slot
            List<Map<String, Object>> slotStats = new ArrayList<>();
            for (TimeSlotResponse slot : slots) {
                slotStats.add(tokenAllocationService.getQueueStats(slot.getId()));
            }
            result.put("finalSlotStatistics", slotStats);

            result.put("status", "SUCCESS");
            result.put("endTime", System.currentTimeMillis());

            logger.info("Simulation complete.");

        } catch (Exception e) {
            logger.error("Simulation failed", e);
            result.put("status", "FAILED");
            result.put("error", e.getMessage());
        }

        return result;
    }

    private List<DoctorResponse> setupDoctors() {
        List<DoctorResponse> doctors = new ArrayList<>();
        String[][] doctorData = {
                { "Dr. Priya Sharma", "General Medicine", "MCI-12345", "OPD-101" },
                { "Dr. Rajesh Kumar", "Pediatrics", "MCI-23456", "OPD-102" },
                { "Dr. Anjali Gupta", "Orthopedics", "MCI-34567", "OPD-103" }
        };

        for (String[] data : doctorData) {
            doctors.add(doctorRepository.findByRegistrationNumber(data[2])
                    .map(doc -> doctorService.getDoctorById(doc.getId()))
                    .orElseGet(() -> doctorService.createDoctor(DoctorRequest.builder()
                            .name(data[0])
                            .specialization(data[1])
                            .registrationNumber(data[2])
                            .roomNumber(data[3])
                            .build())));
        }
        return doctors;
    }

    private List<TimeSlotResponse> setupTimeSlots(List<DoctorResponse> doctors) {
        List<TimeSlotResponse> slots = new ArrayList<>();
        LocalDate today = LocalDate.now();

        LocalTime[] startTimes = { LocalTime.of(9, 0), LocalTime.of(10, 0), LocalTime.of(11, 0) };
        LocalTime[] endTimes = { LocalTime.of(10, 0), LocalTime.of(11, 0), LocalTime.of(12, 0) };

        for (DoctorResponse doctor : doctors) {
            List<TimeSlotResponse> existing = timeSlotService.getSlotsByDoctorAndDate(doctor.getId(), today);
            if (existing.isEmpty()) {
                for (int i = 0; i < startTimes.length; i++) {
                    slots.add(timeSlotService.createTimeSlot(TimeSlotRequest.builder()
                            .doctorId(doctor.getId())
                            .date(today)
                            .startTime(startTimes[i])
                            .endTime(endTimes[i])
                            .maxCapacity(10)
                            .reservedForWalkin(2)
                            .reservedForEmergency(1)
                            .build()));
                }
            } else {
                slots.addAll(existing);
            }
        }
        return slots;
    }

    private List<TokenResponse> simulatePatientBookings(List<TimeSlotResponse> slots) {
        List<TokenResponse> tokens = new ArrayList<>();
        Random random = new Random(42);

        String[] patientNames = {
                "Amit Patel", "Sunita Verma", "Rahul Singh", "Meena Devi",
                "Vikram Joshi", "Kavita Agarwal", "Deepak Sharma", "Anita Reddy",
                "Suresh Kumar", "Pooja Nair", "Manoj Tiwari", "Rekha Gupta"
        };

        String[] reasons = {
                "Fever and cold", "Regular checkup", "Back pain", "Follow-up",
                "Headache", "Joint pain", "Skin allergy", "Stomach pain"
        };

        TokenSource[] sources = {
                TokenSource.ONLINE_BOOKING, TokenSource.ONLINE_BOOKING,
                TokenSource.WALK_IN, TokenSource.PAID_PRIORITY,
                TokenSource.FOLLOW_UP
        };

        for (TimeSlotResponse slot : slots) {
            int patientsToBook = 5 + random.nextInt(4);

            for (int i = 0; i < patientsToBook; i++) {
                try {
                    TokenSource source = sources[random.nextInt(sources.length)];
                    String patientName = patientNames[random.nextInt(patientNames.length)];
                    String reason = reasons[random.nextInt(reasons.length)];
                    int age = 20 + random.nextInt(50);

                    tokens.add(tokenAllocationService.bookToken(TokenBookingRequest.builder()
                            .timeSlotId(slot.getId())
                            .patientName(patientName)
                            .patientPhone("98765" + String.format("%05d", random.nextInt(100000)))
                            .patientAge(age)
                            .source(source)
                            .reasonForVisit(reason)
                            .build()));

                } catch (Exception e) {
                    // Ignore slot full errors for simulation
                }
            }
        }
        return tokens;
    }

    private Map<String, Integer> simulateCancellationsAndNoShows(List<TokenResponse> tokens) {
        Map<String, Integer> changes = new HashMap<>();
        Random random = new Random(42);
        int cancellations = 0;
        int noShows = 0;

        for (TokenResponse token : tokens) {
            if (random.nextDouble() < 0.15) { // 15% cancel/no-show rate
                try {
                    if (random.nextBoolean()) {
                        tokenAllocationService.cancelToken(token.getId(), "Patient personal issue");
                        cancellations++;
                    } else {
                        tokenAllocationService.markNoShow(token.getId());
                        noShows++;
                    }
                } catch (Exception ignored) {
                }
            }
        }

        changes.put("cancellations", cancellations);
        changes.put("noShows", noShows);
        return changes;
    }

    private TokenResponse simulateEmergency(TimeSlotResponse slot) {
        return tokenAllocationService.bookEmergencyToken(TokenBookingRequest.builder()
                .timeSlotId(slot.getId())
                .patientName("Ram Prasad (EMERGENCY)")
                .patientPhone("9999999999")
                .patientAge(55)
                .source(TokenSource.EMERGENCY)
                .reasonForVisit("Chest pain - possible cardiac case")
                .notes("Arrived by ambulance")
                .build());
    }

    private Map<String, Object> simulateConsultations(Long slotId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        int completed = 0;
        List<String> processedTokens = new ArrayList<>();

        for (int i = 0; i < 5; i++) { // Process first 5 patients
            try {
                TokenResponse calledToken = tokenAllocationService.callNextToken(slotId);
                TokenResponse completedToken = tokenAllocationService.completeToken(calledToken.getId());
                processedTokens.add(completedToken.getTokenNumber());
                completed++;
            } catch (Exception e) {
                break;
            }
        }

        stats.put("consultationsCompleted", completed);
        stats.put("tokensProcessed", processedTokens);
        return stats;
    }
}
