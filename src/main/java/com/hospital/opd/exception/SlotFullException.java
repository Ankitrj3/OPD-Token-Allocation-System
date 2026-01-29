package com.hospital.opd.exception;

/**
 * Exception thrown when slot capacity is exceeded
 */
public class SlotFullException extends RuntimeException {

    public SlotFullException(String message) {
        super(message);
    }

    public SlotFullException(Long slotId) {
        super(String.format("Time slot %d has reached maximum capacity", slotId));
    }
}
