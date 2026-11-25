package com.smartleave.backend.dto;

import com.smartleave.backend.model.LeaveStatus;
import com.smartleave.backend.model.LeaveType;
import java.time.LocalDate;

public record LeaveResponse(
        Long id,
        Long employeeId,
        String employeeName,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        Integer totalDays,
        String reason,
        LeaveStatus status,
        String managerComment
) {
}
