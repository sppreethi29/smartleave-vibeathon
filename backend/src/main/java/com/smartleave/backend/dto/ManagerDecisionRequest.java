package com.smartleave.backend.dto;

import jakarta.validation.constraints.Size;

public record ManagerDecisionRequest(
        @Size(max = 500, message = "Manager comment must be at most 500 characters")
        String managerComment
) {
}
