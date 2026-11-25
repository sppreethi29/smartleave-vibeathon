package com.smartleave.backend.controller;

import com.smartleave.backend.dto.EmployeeResponse;
import com.smartleave.backend.exception.EmployeeNotFoundException;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.repository.EmployeeRepository;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeRepository employeeRepository;

    public EmployeeController(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @GetMapping
    public List<EmployeeResponse> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(this::toEmployeeResponse)
                .toList();
    }

    @GetMapping("/me")
    public EmployeeResponse getCurrentEmployee(@AuthenticationPrincipal Jwt jwt) {
        Long employeeId = Long.valueOf(jwt.getClaimAsString("employeeId"));
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));
        return toEmployeeResponse(employee);
    }

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleEmployeeNotFound(
            EmployeeNotFoundException exception
    ) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", exception.getMessage()));
    }

    private EmployeeResponse toEmployeeResponse(Employee employee) {
        return new EmployeeResponse(
                employee.getId(),
                employee.getName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getRole(),
                employee.getAnnualLeaveBalance(),
                employee.getSickLeaveBalance(),
                employee.getCasualLeaveBalance(),
                employee.getCreatedAt()
        );
    }
}
