package com.smartleave.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartleave.backend.dto.AuthResponse;
import com.smartleave.backend.dto.EmployeeResponse;
import com.smartleave.backend.dto.LoginRequest;
import com.smartleave.backend.dto.RegisterRequest;
import com.smartleave.backend.exception.InvalidCredentialsException;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.repository.EmployeeRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private JwtTokenService jwtTokenService;

    private PasswordEncoder passwordEncoder;
    private AuthService authService;
    private final String testPassword = UUID.randomUUID().toString();

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        authService = new AuthService(employeeRepository, passwordEncoder, jwtTokenService);
    }

    @Test
    void registrationHashesPasswordAndAlwaysCreatesEmployeeRole() {
        RegisterRequest request = new RegisterRequest(
                "Alex Rivera",
                "alex@example.com",
                "Engineering",
                testPassword
        );
        when(employeeRepository.existsByEmail("alex@example.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee employee = invocation.getArgument(0);
            employee.setId(1L);
            return employee;
        });

        EmployeeResponse response = authService.register(request);

        assertEquals(Role.EMPLOYEE, response.role());
        ArgumentCaptor<Employee> employeeCaptor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(employeeCaptor.capture());
        Employee savedEmployee = employeeCaptor.getValue();
        assertNotEquals(testPassword, savedEmployee.getPasswordHash());
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches(testPassword, savedEmployee.getPasswordHash())
        );
    }

    @Test
    void loginIssuesTokenForCorrectCredentials() {
        Employee employee = employee(Role.MANAGER, "manager@example.com");
        employee.setPasswordHash(passwordEncoder.encode(testPassword));
        when(employeeRepository.findByEmail("manager@example.com"))
                .thenReturn(Optional.of(employee));
        when(jwtTokenService.createToken(employee)).thenReturn("signed-jwt");

        AuthResponse response = authService.login(
                new LoginRequest("MANAGER@example.com", testPassword)
        );

        assertEquals("signed-jwt", response.accessToken());
        assertEquals(Role.MANAGER, response.role());
        assertEquals(1L, response.employeeId());
    }

    @Test
    void loginRejectsIncorrectPassword() {
        Employee employee = employee(Role.EMPLOYEE, "alex@example.com");
        employee.setPasswordHash(passwordEncoder.encode(testPassword));
        when(employeeRepository.findByEmail("alex@example.com"))
                .thenReturn(Optional.of(employee));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        new LoginRequest("alex@example.com", UUID.randomUUID().toString())
                )
        );
        verify(jwtTokenService, never()).createToken(any(Employee.class));
    }

    private Employee employee(Role role, String email) {
        Employee employee = new Employee(
                "Test User",
                email,
                "Engineering",
                role,
                15,
                10,
                5
        );
        employee.setId(1L);
        return employee;
    }
}
