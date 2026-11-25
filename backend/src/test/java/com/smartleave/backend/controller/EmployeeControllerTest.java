package com.smartleave.backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartleave.backend.TestJwtSecret;
import com.smartleave.backend.config.SecurityConfig;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.repository.EmployeeRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(EmployeeController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class EmployeeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @DynamicPropertySource
    static void configureJwtSecret(DynamicPropertyRegistry registry) {
        TestJwtSecret.register(registry);
    }

    @Test
    void getAllEmployeesReturnsEmployeeListAsJson() throws Exception {
        Employee employee = new Employee(
                "Alex Rivera",
                "alex.employee@smartleave.com",
                "Engineering",
                Role.EMPLOYEE,
                15,
                10,
                5
        );
        employee.setId(1L);

        when(employeeRepository.findAll()).thenReturn(List.of(employee));

        mockMvc.perform(get("/api/employees").with(jwt("MANAGER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Alex Rivera"))
                .andExpect(jsonPath("$[0].email").value("alex.employee@smartleave.com"))
                .andExpect(jsonPath("$[0].department").value("Engineering"))
                .andExpect(jsonPath("$[0].role").value("EMPLOYEE"));
    }

    @Test
    void employeeCannotListEveryEmployee() throws Exception {
        mockMvc.perform(get("/api/employees").with(jwt("EMPLOYEE", null)))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCanRetrieveTheirOwnBalances() throws Exception {
        Employee employee = new Employee(
                "Alex Rivera",
                "alex.employee@smartleave.com",
                "Engineering",
                Role.EMPLOYEE,
                15,
                10,
                5
        );
        employee.setId(1L);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        mockMvc.perform(get("/api/employees/me").with(jwt("EMPLOYEE", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.annualLeaveBalance").value(15))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    private RequestPostProcessor jwt(String role, String employeeId) {
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(jwt -> {
                    jwt.tokenValue("mock-token");
                    if (employeeId != null) {
                        jwt.claim("employeeId", employeeId);
                    }
                })
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
