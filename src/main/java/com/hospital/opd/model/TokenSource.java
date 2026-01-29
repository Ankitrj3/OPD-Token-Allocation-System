package com.hospital.opd.model;

public enum TokenSource {

    ONLINE_BOOKING("Online Booking", 2),
    WALK_IN("Walk-in OPD Desk", 1),
    PAID_PRIORITY("Paid Priority", 4),
    FOLLOW_UP("Follow-up Patient", 3),
    EMERGENCY("Emergency", 5);

    private final String displayName;
    private final int priorityLevel;

    TokenSource(String displayName, int priorityLevel) {
        this.displayName = displayName;
        this.priorityLevel = priorityLevel;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getPriorityLevel() {
        return priorityLevel;
    }
}
