package com.hospital.opd.service;

import com.hospital.opd.dto.TokenBookingRequest;
import com.hospital.opd.dto.TokenResponse;
import com.hospital.opd.exception.InvalidOperationException;
import com.hospital.opd.exception.ResourceNotFoundException;
import com.hospital.opd.exception.SlotFullException;
import com.hospital.opd.model.*;
import com.hospital.opd.repository.TimeSlotRepository;
import com.hospital.opd.repository.TokenRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TokenAllocationService {

    private static final Logger logger = LoggerFactory.getLogger(TokenAllocationService.class);

    // Assume 10 mins per patient for wait time calculation
    private static final int AVG_CONSULTATION_TIME = 10;

    private final TokenRepository tokenRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Transactional
    public TokenResponse bookToken(TokenBookingRequest request) {
        TimeSlot slot = timeSlotRepository.findById(request.getTimeSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", request.getTimeSlotId()));

        if (slot.getDate().isBefore(LocalDate.now())) {
            throw new InvalidOperationException("Cannot book token for past dates");
        }

        validateCapacity(slot, request.getSource());

        String tokenNumber = generateTokenNumber(slot);
        int queuePosition = calculateQueuePosition(slot, request.getSource());

        Token token = Token.builder()
                .tokenNumber(tokenNumber)
                .timeSlot(slot)
                .patientName(request.getPatientName())
                .patientPhone(request.getPatientPhone())
                .patientAge(request.getPatientAge())
                .source(request.getSource())
                .status(TokenStatus.WAITING)
                .queuePosition(queuePosition)
                .reasonForVisit(request.getReasonForVisit())
                .notes(request.getNotes())
                .createdAt(LocalDateTime.now())
                .build();

        Token savedToken = tokenRepository.save(token);

        // Reorder queue if this is a priority patient
        if (request.getSource().getPriorityLevel() >= TokenSource.FOLLOW_UP.getPriorityLevel()) {
            reorderQueue(slot.getId());
        }

        logger.info("Token {} booked for patient {}", tokenNumber, request.getPatientName());
        return mapToResponse(savedToken);
    }

    @Transactional
    public TokenResponse bookEmergencyToken(TokenBookingRequest request) {
        request.setSource(TokenSource.EMERGENCY);

        TimeSlot slot = timeSlotRepository.findById(request.getTimeSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", request.getTimeSlotId()));

        String tokenNumber = generateTokenNumber(slot);

        // Emergency goes to front (pos 1 or 2 if someone is already inside)
        int queuePosition = 1;
        List<Token> currentQueue = tokenRepository.findActiveTokensByTimeSlot(slot.getId());

        boolean hasInConsultation = currentQueue.stream()
                .anyMatch(t -> t.getStatus() == TokenStatus.IN_CONSULTATION);
        if (hasInConsultation) {
            queuePosition = 2;
        }

        Token token = Token.builder()
                .tokenNumber(tokenNumber)
                .timeSlot(slot)
                .patientName(request.getPatientName())
                .patientPhone(request.getPatientPhone())
                .patientAge(request.getPatientAge())
                .source(TokenSource.EMERGENCY)
                .status(TokenStatus.WAITING)
                .queuePosition(queuePosition)
                .reasonForVisit(request.getReasonForVisit())
                .notes("EMERGENCY: " + (request.getNotes() != null ? request.getNotes() : ""))
                .createdAt(LocalDateTime.now())
                .build();

        Token savedToken = tokenRepository.save(token);

        // Bump everyone else down
        shiftQueuePositions(slot.getId(), queuePosition, savedToken.getId());

        logger.warn("Emergency token {} created", tokenNumber);
        return mapToResponse(savedToken);
    }

    public List<TokenResponse> getTokensBySlot(Long slotId) {
        if (!timeSlotRepository.existsById(slotId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }

        return tokenRepository.findActiveTokensByTimeSlot(slotId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public List<TokenResponse> getCurrentQueue(Long slotId) {
        if (!timeSlotRepository.existsById(slotId)) {
            throw new ResourceNotFoundException("TimeSlot", slotId);
        }

        return tokenRepository.findWaitingTokens(slotId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public TokenResponse getTokenById(Long tokenId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token", tokenId));
        return mapToResponse(token);
    }

    @Transactional
    public TokenResponse callNextToken(Long slotId) {
        List<Token> waitingTokens = tokenRepository.findWaitingTokens(slotId);

        if (waitingTokens.isEmpty()) {
            throw new InvalidOperationException("No waiting tokens found");
        }

        Token nextToken = waitingTokens.get(0);
        nextToken.setStatus(TokenStatus.IN_CONSULTATION);
        nextToken.setCalledAt(LocalDateTime.now());

        Token updatedToken = tokenRepository.save(nextToken);
        logger.info("Calling token {}", nextToken.getTokenNumber());

        return mapToResponse(updatedToken);
    }

    @Transactional
    public TokenResponse completeToken(Long tokenId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token", tokenId));

        if (token.getStatus() != TokenStatus.IN_CONSULTATION) {
            throw new InvalidOperationException("Patient must be in consultation first");
        }

        token.setStatus(TokenStatus.COMPLETED);
        token.setCompletedAt(LocalDateTime.now());

        Token updatedToken = tokenRepository.save(token);
        logger.info("Completed token {}", token.getTokenNumber());

        return mapToResponse(updatedToken);
    }

    @Transactional
    public TokenResponse cancelToken(Long tokenId, String reason) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token", tokenId));

        if (token.getStatus() == TokenStatus.COMPLETED) {
            throw new InvalidOperationException("Cannot cancel a completed token");
        }

        token.cancel(reason);
        Token updatedToken = tokenRepository.save(token);

        reorderQueue(token.getTimeSlot().getId());
        return mapToResponse(updatedToken);
    }

    @Transactional
    public TokenResponse markNoShow(Long tokenId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token", tokenId));

        if (token.getStatus() != TokenStatus.WAITING) {
            throw new InvalidOperationException("Only waiting tokens can be marked as no-show");
        }

        token.markNoShow();
        Token updatedToken = tokenRepository.save(token);

        reorderQueue(token.getTimeSlot().getId());
        return mapToResponse(updatedToken);
    }

    @Transactional
    public TokenResponse rescheduleToken(Long tokenId, Long newSlotId) {
        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new ResourceNotFoundException("Token", tokenId));

        if (token.getStatus() != TokenStatus.WAITING) {
            throw new InvalidOperationException("Only waiting tokens can be rescheduled");
        }

        TimeSlot newSlot = timeSlotRepository.findById(newSlotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", newSlotId));

        validateCapacity(newSlot, token.getSource());

        Long oldSlotId = token.getTimeSlot().getId();

        token.setTimeSlot(newSlot);
        token.setQueuePosition(calculateQueuePosition(newSlot, token.getSource()));
        token.setNotes((token.getNotes() != null ? token.getNotes() + " | " : "") + "Rescheduled");
        token.setStatus(TokenStatus.WAITING);

        Token updatedToken = tokenRepository.save(token);

        reorderQueue(oldSlotId);
        reorderQueue(newSlotId);

        return mapToResponse(updatedToken);
    }

    public Map<String, Object> getQueueStats(Long slotId) {
        TimeSlot slot = timeSlotRepository.findById(slotId)
                .orElseThrow(() -> new ResourceNotFoundException("TimeSlot", slotId));

        List<Token> allTokens = tokenRepository.findByTimeSlotIdOrderByQueuePosition(slotId);

        Map<String, Object> stats = new HashMap<>();
        stats.put("slotId", slotId);
        stats.put("totalTokens", (long) allTokens.size());
        stats.put("activeTokens", slot.getActiveTokenCount());
        stats.put("waitingCount", allTokens.stream().filter(t -> t.getStatus() == TokenStatus.WAITING).count());
        stats.put("completedCount", allTokens.stream().filter(t -> t.getStatus() == TokenStatus.COMPLETED).count());
        stats.put("cancelledCount", allTokens.stream().filter(t -> t.getStatus() == TokenStatus.CANCELLED).count());
        stats.put("noShowCount", allTokens.stream().filter(t -> t.getStatus() == TokenStatus.NO_SHOW).count());
        stats.put("availableCapacity", slot.getMaxCapacity() - slot.getActiveTokenCount());
        stats.put("isDelayed", slot.isDelayed());
        stats.put("delayMinutes", slot.getDelayMinutes());

        Map<String, Long> sourceBreakdown = allTokens.stream()
                .filter(t -> t.getStatus() != TokenStatus.CANCELLED && t.getStatus() != TokenStatus.NO_SHOW)
                .collect(Collectors.groupingBy(t -> t.getSource().getDisplayName(), Collectors.counting()));
        stats.put("sourceBreakdown", sourceBreakdown);

        return stats;
    }

    private void validateCapacity(TimeSlot slot, TokenSource source) {
        long currentActive = slot.getActiveTokenCount();
        int maxCapacity = slot.getMaxCapacity();

        switch (source) {
            case EMERGENCY:
                return;

            case WALK_IN:
                long walkinCount = tokenRepository.countBySlotAndSource(slot.getId(), TokenSource.WALK_IN);
                if (walkinCount >= slot.getReservedForWalkin() && currentActive >= maxCapacity) {
                    throw new SlotFullException("No walk-in slots left");
                }
                break;

            case ONLINE_BOOKING:
                int onlineCapacity = slot.getOnlineBookingCapacity();
                long onlineCount = tokenRepository.countBySlotAndSource(slot.getId(), TokenSource.ONLINE_BOOKING);
                if (onlineCount >= onlineCapacity && currentActive >= maxCapacity) {
                    throw new SlotFullException("Online booking full");
                }
                break;

            default:
                if (currentActive >= maxCapacity) {
                    throw new SlotFullException(slot.getId());
                }
        }
    }

    private String generateTokenNumber(TimeSlot slot) {
        long count = tokenRepository.countTokensByDoctorAndDate(slot.getDoctor().getId(), slot.getDate());
        return String.format("T%03d", count + 1);
    }

    private int calculateQueuePosition(TimeSlot slot, TokenSource source) {
        List<Token> activeTokens = tokenRepository.findActiveTokensByTimeSlot(slot.getId());

        if (activeTokens.isEmpty())
            return 1;

        int priorityLevel = source.getPriorityLevel();
        int insertPosition = 1;

        // Find where this priority level fits in the current queue
        for (Token token : activeTokens) {
            if (token.getSource().getPriorityLevel() >= priorityLevel) {
                insertPosition = token.getQueuePosition() + 1;
            }
        }

        int maxPosition = tokenRepository.getMaxQueuePosition(slot.getId());
        return (insertPosition > maxPosition) ? maxPosition + 1 : insertPosition;
    }

    private void reorderQueue(Long slotId) {
        List<Token> activeTokens = tokenRepository.findActiveTokensByTimeSlot(slotId);

        // Sort: Consultations first, then priority, then time created
        activeTokens.sort((t1, t2) -> {
            if (t1.getStatus() == TokenStatus.IN_CONSULTATION)
                return -1;
            if (t2.getStatus() == TokenStatus.IN_CONSULTATION)
                return 1;

            int priorityCompare = Integer.compare(t2.getSource().getPriorityLevel(), t1.getSource().getPriorityLevel());
            if (priorityCompare != 0)
                return priorityCompare;

            return t1.getCreatedAt().compareTo(t2.getCreatedAt());
        });

        int position = 1;
        for (Token token : activeTokens) {
            if (token.getQueuePosition() != position) {
                token.setQueuePosition(position);
                tokenRepository.save(token);
            }
            position++;
        }
    }

    private void shiftQueuePositions(Long slotId, int fromPosition, Long excludeTokenId) {
        List<Token> tokensToShift = tokenRepository.findActiveTokensByTimeSlot(slotId).stream()
                .filter(t -> t.getQueuePosition() >= fromPosition && !t.getId().equals(excludeTokenId))
                .collect(Collectors.toList());

        for (Token token : tokensToShift) {
            token.setQueuePosition(token.getQueuePosition() + 1);
            tokenRepository.save(token);
        }
    }

    private int calculateEstimatedWaitTime(Token token) {
        List<Token> queue = tokenRepository.findWaitingTokens(token.getTimeSlot().getId());

        int positionInQueue = 0;
        for (int i = 0; i < queue.size(); i++) {
            if (queue.get(i).getId().equals(token.getId())) {
                positionInQueue = i;
                break;
            }
        }

        int waitTime = positionInQueue * AVG_CONSULTATION_TIME;
        if (token.getTimeSlot().isDelayed()) {
            waitTime += token.getTimeSlot().getDelayMinutes();
        }
        return waitTime;
    }

    private TokenResponse mapToResponse(Token token) {
        Integer estimatedWait = null;
        if (token.getStatus() == TokenStatus.WAITING) {
            estimatedWait = calculateEstimatedWaitTime(token);
        }

        return TokenResponse.builder()
                .id(token.getId())
                .tokenNumber(token.getTokenNumber())
                .patientName(token.getPatientName())
                .patientPhone(token.getPatientPhone())
                .patientAge(token.getPatientAge())
                .source(token.getSource())
                .status(token.getStatus())
                .queuePosition(token.getQueuePosition())
                .createdAt(token.getCreatedAt())
                .calledAt(token.getCalledAt())
                .completedAt(token.getCompletedAt())
                .notes(token.getNotes())
                .reasonForVisit(token.getReasonForVisit())
                .timeSlotId(token.getTimeSlot().getId())
                .slotStartTime(token.getTimeSlot().getStartTime())
                .slotEndTime(token.getTimeSlot().getEndTime())
                .doctorName(token.getTimeSlot().getDoctor().getName())
                .roomNumber(token.getTimeSlot().getDoctor().getRoomNumber())
                .estimatedWaitMinutes(estimatedWait)
                .build();
    }
}
