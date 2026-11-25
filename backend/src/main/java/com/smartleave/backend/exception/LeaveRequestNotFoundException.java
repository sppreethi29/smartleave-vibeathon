package com.smartleave.backend.exception;

public class LeaveRequestNotFoundException extends RuntimeException {

    public LeaveRequestNotFoundException(Long requestId) {
        super("Leave request not found with ID: " + requestId);
    }
}
