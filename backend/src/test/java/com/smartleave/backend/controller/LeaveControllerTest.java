package com.smartleave.backend.controller;

import com.smartleave.backend.TestJwtSecret;
import com.smartleave.backend.config.SecurityConfig;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartleave.backend.dto.LeaveResponse;
import com.smartleave.backend.exception.InvalidLeaveRequestException;
import com.smartleave.backend.exception.LeaveRequestNotFoundException;
import com.smartleave.backend.model.LeaveStatus;
import com.smartleave.backend.model.LeaveType;
import com.smartleave.backend.service.LeaveService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.context.annotation.Import;

@WebMvcTest(LeaveController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
@ActiveProfiles("test")
class LeaveControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LeaveService leaveService;

    @DynamicPropertySource
    static void configureJwtSecret(DynamicPropertyRegistry registry) {
        TestJwtSecret.register(registry);
    }

    @Test
    void getAllLeaveRequestsReturnsRequestDetailsAsJson() throws Exception {
        LeaveResponse response = new LeaveResponse(
                20L,
                1L,
                "Alex Rivera",
                LeaveType.ANNUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3),
                3,
                "Family trip",
                LeaveStatus.APPROVED,
                "Approved for testing"
        );
        when(leaveService.getAllLeaveRequests()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/leaves").with(jwt("MANAGER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].employeeId").value(1))
                .andExpect(jsonPath("$[0].employeeName").value("Alex Rivera"))
                .andExpect(jsonPath("$[0].leaveType").value("ANNUAL"))
                .andExpect(jsonPath("$[0].startDate").value("2026-12-01"))
                .andExpect(jsonPath("$[0].endDate").value("2026-12-03"))
                .andExpect(jsonPath("$[0].totalDays").value(3))
                .andExpect(jsonPath("$[0].reason").value("Family trip"))
                .andExpect(jsonPath("$[0].status").value("APPROVED"))
                .andExpect(jsonPath("$[0].managerComment").value("Approved for testing"));
    }

    @Test
    void getAllLeaveRequestsReturnsEmptyJsonArrayWhenThereAreNoRequests() throws Exception {
        when(leaveService.getAllLeaveRequests()).thenReturn(List.of());

        mockMvc.perform(get("/api/leaves").with(jwt("MANAGER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void overlappingApplyRequestReturnsBadRequest() throws Exception {
        when(leaveService.applyLeave(any()))
                .thenThrow(new InvalidLeaveRequestException(
                        "This employee already has a pending or approved leave request "
                                + "that overlaps with these dates"
                ));

        mockMvc.perform(post("/api/leaves")
                        .with(jwt("EMPLOYEE", "1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "leaveType": "ANNUAL",
                                  "startDate": "2026-12-01",
                                  "endDate": "2026-12-02",
                                  "reason": "Holiday"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "This employee already has a pending or approved leave request "
                                + "that overlaps with these dates"
                ));
    }

    @Test
    void approveAndRejectEndpointsAcceptManagerComments() throws Exception {
        when(leaveService.approveLeave(20L, "Approved"))
                .thenReturn(leaveResponse(LeaveStatus.APPROVED, "Approved"));
        when(leaveService.rejectLeave(21L, null))
                .thenReturn(leaveResponse(LeaveStatus.REJECTED, null));

        mockMvc.perform(put("/api/leaves/20/approve")
                        .with(jwt("MANAGER", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"managerComment\":\"Approved\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.managerComment").value("Approved"));

        mockMvc.perform(put("/api/leaves/21/reject").with(jwt("MANAGER", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(leaveService).approveLeave(20L, "Approved");
        verify(leaveService).rejectLeave(21L, null);
    }

    @Test
    void missingLeaveRequestReturnsNotFound() throws Exception {
        when(leaveService.approveLeave(404L, null))
                .thenThrow(new LeaveRequestNotFoundException(404L));

        mockMvc.perform(put("/api/leaves/404/approve").with(jwt("MANAGER", null)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Leave request not found with ID: 404"));
    }

    @Test
    void alreadyProcessedLeaveRequestReturnsBadRequest() throws Exception {
        when(leaveService.rejectLeave(20L, null))
                .thenThrow(new InvalidLeaveRequestException(
                        "Only pending leave requests can be rejected"
                ));

        mockMvc.perform(put("/api/leaves/20/reject").with(jwt("MANAGER", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "Only pending leave requests can be rejected"
                ));
    }

    @Test
    void approvalWithAnotherOverlappingRequestReturnsBadRequest() throws Exception {
        when(leaveService.approveLeave(20L, null))
                .thenThrow(new InvalidLeaveRequestException(
                        "Cannot approve this leave request because another pending or approved "
                                + "leave request overlaps with these dates"
                ));

        mockMvc.perform(put("/api/leaves/20/approve").with(jwt("MANAGER", null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(
                        "Cannot approve this leave request because another pending or approved "
                                + "leave request overlaps with these dates"
                ));
    }

    private LeaveResponse leaveResponse(LeaveStatus status, String managerComment) {
        return new LeaveResponse(
                20L,
                1L,
                "Alex Rivera",
                LeaveType.ANNUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2),
                2,
                "Family trip",
                status,
                managerComment
        );
    }

    @Test
    void employeeCanOnlyReadTheirOwnLeaveRequests() throws Exception {
        when(leaveService.getEmployeeLeaveRequests(1L))
                .thenReturn(List.of(leaveResponse(LeaveStatus.PENDING, null)));

        mockMvc.perform(get("/api/leaves/mine").with(jwt("EMPLOYEE", "1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].employeeId").value(1));

        verify(leaveService).getEmployeeLeaveRequests(1L);
    }

    @Test
    void employeesCannotApproveAndManagersCannotApply() throws Exception {
        mockMvc.perform(put("/api/leaves/20/approve").with(jwt("EMPLOYEE", "1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/leaves")
                        .with(jwt("MANAGER", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "leaveType": "ANNUAL",
                                  "startDate": "2026-12-01",
                                  "endDate": "2026-12-02",
                                  "reason": "Holiday"
                                }
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void employeeCannotSubmitLeaveForAnotherEmployee() throws Exception {
        mockMvc.perform(post("/api/leaves")
                        .with(jwt("EMPLOYEE", "1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 2,
                                  "leaveType": "ANNUAL",
                                  "startDate": "2026-12-01",
                                  "endDate": "2026-12-02",
                                  "reason": "Holiday"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value(
                        "Employees can only apply for their own leave"
                ));
    }

    @Test
    void leaveListRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/leaves"))
                .andExpect(status().isUnauthorized());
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
