package com.smartleave.backend.dto;

import com.smartleave.backend.model.Role;
import java.time.LocalDateTime;

public record EmployeeResponse(
        Long id,
        String name,
        String email,
        String department,
        Role role,
        Integer annualLeaveBalance,
        Integer sickLeaveBalance,
        Integer casualLeaveBalance,
        LocalDateTime createdAt
) {
}
