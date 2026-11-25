package com.smartleave.backend.controller;

import com.smartleave.backend.dto.ApplyLeaveRequest;
import com.smartleave.backend.dto.LeaveResponse;
import com.smartleave.backend.dto.ManagerDecisionRequest;
import com.smartleave.backend.exception.EmployeeNotFoundException;
import com.smartleave.backend.exception.InvalidLeaveRequestException;
import com.smartleave.backend.exception.LeaveRequestNotFoundException;
import com.smartleave.backend.service.LeaveService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.MethodArgumentNotValidException;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @PostMapping
    public ResponseEntity<LeaveResponse> applyLeave(
            @Valid @RequestBody ApplyLeaveRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long authenticatedEmployeeId = Long.valueOf(jwt.getClaimAsString("employeeId"));
        if (!Objects.equals(request.employeeId(), authenticatedEmployeeId)) {
            throw new AccessDeniedException("Employees can only apply for their own leave");
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.applyLeave(request));
    }

    @GetMapping
    public List<LeaveResponse> getAllLeaveRequests() {
        return leaveService.getAllLeaveRequests();
    }

    @GetMapping("/mine")
    public List<LeaveResponse> getMyLeaveRequests(@AuthenticationPrincipal Jwt jwt) {
        Long employeeId = Long.valueOf(jwt.getClaimAsString("employeeId"));
        return leaveService.getEmployeeLeaveRequests(employeeId);
    }

    @PutMapping("/{id}/approve")
    public LeaveResponse approveLeave(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ManagerDecisionRequest request
    ) {
        return leaveService.approveLeave(
                id,
                request == null ? null : request.managerComment()
        );
    }

    @PutMapping("/{id}/reject")
    public LeaveResponse rejectLeave(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) ManagerDecisionRequest request
    ) {
        return leaveService.rejectLeave(
                id,
                request == null ? null : request.managerComment()
        );
    }

    @ExceptionHandler(LeaveRequestNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleLeaveRequestNotFound(
            LeaveRequestNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(
            AccessDeniedException exception
    ) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleEmployeeNotFound(
            EmployeeNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(InvalidLeaveRequestException.class)
    public ResponseEntity<Map<String, String>> handleInvalidLeaveRequest(
            InvalidLeaveRequestException exception
    ) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(
            MethodArgumentNotValidException exception
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Invalid leave request");

        return ResponseEntity.badRequest()
                .body(Map.of("error", message));
    }
}
