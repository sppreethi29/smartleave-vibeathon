package com.smartleave.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.smartleave.backend.dto.ApplyLeaveRequest;
import com.smartleave.backend.dto.LeaveResponse;
import com.smartleave.backend.exception.EmployeeNotFoundException;
import com.smartleave.backend.exception.InvalidLeaveRequestException;
import com.smartleave.backend.exception.LeaveRequestNotFoundException;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.LeaveRequest;
import com.smartleave.backend.model.LeaveStatus;
import com.smartleave.backend.model.LeaveType;
import com.smartleave.backend.model.Role;
import com.smartleave.backend.repository.EmployeeRepository;
import com.smartleave.backend.repository.LeaveRequestRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    private LeaveService leaveService;
    private Employee employee;

    @BeforeEach
    void setUp() {
        leaveService = new LeaveService(employeeRepository, leaveRequestRepository);
        employee = new Employee(
                "Alex Rivera",
                "alex.employee@smartleave.com",
                "Engineering",
                Role.EMPLOYEE,
                15,
                10,
                5
        );
        employee.setId(1L);
    }

    @Test
    void appliesLeaveAndKeepsItPending() {
        ApplyLeaveRequest request = new ApplyLeaveRequest(
                1L,
                LeaveType.ANNUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3),
                "Holiday"
        );

        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        eq(1L),
                        eq(List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED)),
                        eq(LocalDate.of(2026, 12, 3)),
                        eq(LocalDate.of(2026, 12, 1))
                )).thenReturn(false);
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> {
                    LeaveRequest saved = invocation.getArgument(0);
                    saved.setId(20L);
                    return saved;
                });

        LeaveResponse response = leaveService.applyLeave(request);

        assertEquals(20L, response.id());
        assertEquals(1L, response.employeeId());
        assertEquals(3, response.totalDays());
        assertEquals(LeaveStatus.PENDING, response.status());
        assertEquals(15, employee.getAnnualLeaveBalance());
        verify(leaveRequestRepository)
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        LocalDate.of(2026, 12, 3),
                        LocalDate.of(2026, 12, 1)
                );
        verify(leaveRequestRepository).save(any(LeaveRequest.class));
    }

    @Test
    void rejectsWhenEmployeeDoesNotExist() {
        ApplyLeaveRequest request = validRequest();
        when(employeeRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        ApplyLeaveRequest missingEmployeeRequest = new ApplyLeaveRequest(
                99L,
                request.leaveType(),
                request.startDate(),
                request.endDate(),
                request.reason()
        );

        assertThrows(
                EmployeeNotFoundException.class,
                () -> leaveService.applyLeave(missingEmployeeRequest)
        );
        verifyNoInteractions(leaveRequestRepository);
    }

    @Test
    void rejectsStartDateAfterEndDate() {
        ApplyLeaveRequest request = new ApplyLeaveRequest(
                1L,
                LeaveType.SICK,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 3),
                "Sick leave"
        );
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));

        assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.applyLeave(request)
        );
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void rejectsWhenLeaveBalanceIsTooLow() {
        ApplyLeaveRequest request = new ApplyLeaveRequest(
                1L,
                LeaveType.CASUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 7),
                "Personal leave"
        );
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        eq(1L),
                        eq(List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED)),
                        eq(LocalDate.of(2026, 12, 7)),
                        eq(LocalDate.of(2026, 12, 1))
                )).thenReturn(false);

        assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.applyLeave(request)
        );
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void rejectsWhenDatesOverlapAnExistingPendingOrApprovedRequest() {
        ApplyLeaveRequest request = validRequest();
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        eq(1L),
                        eq(List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED)),
                        eq(request.endDate()),
                        eq(request.startDate())
                )).thenReturn(true);

        InvalidLeaveRequestException exception = assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.applyLeave(request)
        );

        assertEquals(
                "This employee already has a pending or approved leave request "
                        + "that overlaps with these dates",
                exception.getMessage()
        );
        verify(leaveRequestRepository)
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.endDate(),
                        request.startDate()
                );
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void allowsRequestWhenDatesDoNotOverlap() {
        ApplyLeaveRequest request = new ApplyLeaveRequest(
                1L,
                LeaveType.ANNUAL,
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 1, 2),
                "Holiday"
        );
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.endDate(),
                        request.startDate()
                )).thenReturn(false);
        when(leaveRequestRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> {
                    LeaveRequest saved = invocation.getArgument(0);
                    saved.setId(21L);
                    return saved;
                });

        LeaveResponse response = leaveService.applyLeave(request);

        assertEquals(21L, response.id());
        assertEquals(LeaveStatus.PENDING, response.status());
        verify(leaveRequestRepository).save(any(LeaveRequest.class));
    }

    @Test
    void returnsLeaveRequestDetailsForAllRequests() {
        LeaveRequest leaveRequest = new LeaveRequest(
                employee,
                LeaveType.ANNUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3),
                3,
                "Family trip",
                LeaveStatus.APPROVED
        );
        leaveRequest.setId(20L);
        leaveRequest.setManagerComment("Approved");
        when(leaveRequestRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(leaveRequest));

        List<LeaveResponse> responses = leaveService.getAllLeaveRequests();

        assertEquals(1, responses.size());
        LeaveResponse response = responses.get(0);
        assertEquals(20L, response.id());
        assertEquals(1L, response.employeeId());
        assertEquals("Alex Rivera", response.employeeName());
        assertEquals(LeaveType.ANNUAL, response.leaveType());
        assertEquals(LocalDate.of(2026, 12, 1), response.startDate());
        assertEquals(LocalDate.of(2026, 12, 3), response.endDate());
        assertEquals(3, response.totalDays());
        assertEquals("Family trip", response.reason());
        assertEquals(LeaveStatus.APPROVED, response.status());
        assertEquals("Approved", response.managerComment());
    }

    @Test
    void returnsEmptyListWhenThereAreNoLeaveRequests() {
        when(leaveRequestRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of());

        assertEquals(List.of(), leaveService.getAllLeaveRequests());
    }

    @Test
    void approvesPendingRequestAndDeductsMatchingBalance() {
        LeaveRequest request = pendingRequest(LeaveType.ANNUAL, 3);
        when(leaveRequestRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(request));
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndIdNotAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        20L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.getEndDate(),
                        request.getStartDate()
                )).thenReturn(false);
        when(leaveRequestRepository.save(request)).thenReturn(request);

        LeaveResponse response = leaveService.approveLeave(20L, "Approved");

        assertEquals(LeaveStatus.APPROVED, response.status());
        assertEquals("Approved", response.managerComment());
        assertEquals(12, employee.getAnnualLeaveBalance());
        assertEquals(10, employee.getSickLeaveBalance());
        assertEquals(5, employee.getCasualLeaveBalance());
        verify(leaveRequestRepository)
                .existsByEmployeeIdAndIdNotAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        20L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.getEndDate(),
                        request.getStartDate()
                );
        verify(leaveRequestRepository).save(request);
    }

    @Test
    void approvalFailsWhenAnotherPendingOrApprovedRequestOverlaps() {
        LeaveRequest request = pendingRequest(LeaveType.ANNUAL, 3);
        when(leaveRequestRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(request));
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository
                .existsByEmployeeIdAndIdNotAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        1L,
                        20L,
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.getEndDate(),
                        request.getStartDate()
                )).thenReturn(true);

        InvalidLeaveRequestException exception = assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.approveLeave(20L, "Approved")
        );

        assertEquals(
                "Cannot approve this leave request because another pending or approved "
                        + "leave request overlaps with these dates",
                exception.getMessage()
        );
        assertEquals(LeaveStatus.PENDING, request.getStatus());
        assertEquals(15, employee.getAnnualLeaveBalance());
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void rejectsPendingRequestWithoutDeductingBalance() {
        LeaveRequest request = pendingRequest(LeaveType.SICK, 2);
        when(leaveRequestRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(request));
        when(leaveRequestRepository.save(request)).thenReturn(request);

        LeaveResponse response = leaveService.rejectLeave(20L, "Not approved");

        assertEquals(LeaveStatus.REJECTED, response.status());
        assertEquals("Not approved", response.managerComment());
        assertEquals(15, employee.getAnnualLeaveBalance());
        assertEquals(10, employee.getSickLeaveBalance());
        assertEquals(5, employee.getCasualLeaveBalance());
        verify(leaveRequestRepository).save(request);
    }

    @Test
    void approvalFailsWhenCurrentBalanceIsInsufficient() {
        employee.setCasualLeaveBalance(1);
        LeaveRequest request = pendingRequest(LeaveType.CASUAL, 2);
        when(leaveRequestRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(request));
        when(employeeRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(employee));

        InvalidLeaveRequestException exception = assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.approveLeave(20L, "Approved")
        );

        assertEquals("Not enough CASUAL leave balance to approve this request",
                exception.getMessage());
        assertEquals(LeaveStatus.PENDING, request.getStatus());
        assertEquals(1, employee.getCasualLeaveBalance());
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void approvalFailsWhenRequestDoesNotExist() {
        when(leaveRequestRepository.findByIdForUpdate(404L)).thenReturn(Optional.empty());

        assertThrows(
                LeaveRequestNotFoundException.class,
                () -> leaveService.approveLeave(404L, null)
        );
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    @Test
    void cannotApproveOrRejectARequestThatWasAlreadyProcessed() {
        LeaveRequest request = pendingRequest(LeaveType.ANNUAL, 1);
        request.setStatus(LeaveStatus.APPROVED);
        when(leaveRequestRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(request));

        assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.approveLeave(20L, "Again")
        );

        request.setStatus(LeaveStatus.REJECTED);
        assertThrows(
                InvalidLeaveRequestException.class,
                () -> leaveService.rejectLeave(20L, "Again")
        );
        verify(leaveRequestRepository, never()).save(any(LeaveRequest.class));
    }

    private LeaveRequest pendingRequest(LeaveType leaveType, int totalDays) {
        LeaveRequest request = new LeaveRequest(
                employee,
                leaveType,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, totalDays),
                totalDays,
                "Test leave",
                LeaveStatus.PENDING
        );
        request.setId(20L);
        return request;
    }

    private ApplyLeaveRequest validRequest() {
        return new ApplyLeaveRequest(
                1L,
                LeaveType.ANNUAL,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2),
                "Holiday"
        );
    }
}
