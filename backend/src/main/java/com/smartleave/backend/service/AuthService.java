package com.smartleave.backend.service;

import com.smartleave.backend.dto.AuthResponse;
import com.smartleave.backend.dto.EmployeeResponse;
import com.smartleave.backend.dto.LoginRequest;
import com.smartleave.backend.dto.RegisterRequest;
import com.smartleave.backend.exception.EmailAlreadyRegisteredException;
import com.smartleave.backend.exception.InvalidCredentialsException;
import com.smartleave.backend.exception.InvalidRegistrationException;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.repository.EmployeeRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(
            EmployeeRepository employeeRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService
    ) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional
    public EmployeeResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (employeeRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new InvalidRegistrationException(
                    "Password must not exceed 72 UTF-8 bytes"
            );
        }

        Employee employee = new Employee(
                request.name().trim(),
                email,
                request.department().trim(),
                Role.EMPLOYEE,
                Employee.DEFAULT_ANNUAL_BALANCE,
                Employee.DEFAULT_SICK_BALANCE,
                Employee.DEFAULT_CASUAL_BALANCE
        );
        employee.setPasswordHash(passwordEncoder.encode(request.password()));

        return toEmployeeResponse(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Employee employee = employeeRepository.findByEmail(normalizeEmail(request.email()))
                .orElseThrow(InvalidCredentialsException::new);

        String passwordHash = employee.getPasswordHash();
        if (passwordHash == null || !passwordEncoder.matches(request.password(), passwordHash)) {
            throw new InvalidCredentialsException();
        }

        return new AuthResponse(
                jwtTokenService.createToken(employee),
                "Bearer",
                JwtTokenService.TOKEN_LIFETIME_SECONDS,
                employee.getId(),
                employee.getEmail(),
                employee.getRole()
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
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
