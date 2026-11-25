package com.smartleave.backend.config;

import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.LeaveRequest;
import com.smartleave.backend.model.LeaveStatus;
import com.smartleave.backend.model.LeaveType;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.repository.EmployeeRepository;
import com.smartleave.backend.repository.LeaveRequestRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
@ConditionalOnProperty(name = "smartleave.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    public DataSeeder(
            EmployeeRepository employeeRepository,
            LeaveRequestRepository leaveRequestRepository,
            PasswordEncoder passwordEncoder,
            Environment environment
    ) {
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    public void run(String... args) {
        Employee manager = seedAccount(
                "Sarah Jenkins",
                "smartleave.seed.manager.email",
                "smartleave.seed.manager.password",
                Role.MANAGER,
                15,
                10,
                5
        );
        Employee alex = seedAccount(
                "Alex Rivera",
                "smartleave.seed.employee-one.email",
                "smartleave.seed.employee-one.password",
                Role.EMPLOYEE,
                15,
                10,
                5
        );
        Employee priya = seedAccount(
                "Priya Patel",
                "smartleave.seed.employee-two.email",
                "smartleave.seed.employee-two.password",
                Role.EMPLOYEE,
                15,
                9,
                5
        );

        if (leaveRequestRepository.count() == 0) {
            seedLeaveRequests(alex, priya);
        }

        log.info("Development accounts are available; password values were not logged.");
    }

    private Employee seedAccount(
            String name,
            String emailProperty,
            String passwordProperty,
            Role role,
            int annualBalance,
            int sickBalance,
            int casualBalance
    ) {
        String email = requiredProperty(emailProperty).trim().toLowerCase(Locale.ROOT);
        String password = requiredProperty(passwordProperty);
        int passwordByteLength = password.getBytes(StandardCharsets.UTF_8).length;
        if (passwordByteLength < 12 || passwordByteLength > 72) {
            throw new IllegalStateException(
                    passwordProperty + " must be between 12 and 72 UTF-8 bytes"
            );
        }

        Employee employee = employeeRepository.findByEmail(email)
                .orElseGet(() -> new Employee(
                        name,
                        email,
                        "Engineering",
                        role,
                        annualBalance,
                        sickBalance,
                        casualBalance
                ));

        if (employee.getRole() != role) {
            throw new IllegalStateException(
                    "The seeded account for " + emailProperty + " has an unexpected role"
            );
        }

        if (employee.getPasswordHash() == null) {
            employee.setPasswordHash(passwordEncoder.encode(password));
            employee = employeeRepository.save(employee);
        }
        return employee;
    }

    private String requiredProperty(String propertyName) {
        String value = environment.getProperty(propertyName);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Set " + propertyName.replace('.', '_').toUpperCase()
                            + " when SMARTLEAVE_SEED_ENABLED is true"
            );
        }
        return value;
    }

    private void seedLeaveRequests(Employee alex, Employee priya) {
        LocalDate today = LocalDate.now();
        LeaveRequest pendingRequest = new LeaveRequest(
                alex,
                LeaveType.ANNUAL,
                today.plusDays(7),
                today.plusDays(9),
                3,
                "Family trip out of town",
                LeaveStatus.PENDING
        );
        LeaveRequest approvedRequest = new LeaveRequest(
                priya,
                LeaveType.SICK,
                today.minusDays(5),
                today.minusDays(5),
                1,
                "Dental appointment and recovery",
                LeaveStatus.APPROVED
        );
        approvedRequest.setManagerComment("Approved. Feel better soon!");
        leaveRequestRepository.saveAll(List.of(pendingRequest, approvedRequest));
    }
}
