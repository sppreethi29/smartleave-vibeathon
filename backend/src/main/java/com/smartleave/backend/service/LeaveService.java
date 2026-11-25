package com.smartleave.backend.service;

import com.smartleave.backend.dto.ApplyLeaveRequest;
import com.smartleave.backend.dto.LeaveResponse;
import com.smartleave.backend.exception.EmployeeNotFoundException;
import com.smartleave.backend.exception.InvalidLeaveRequestException;
import com.smartleave.backend.exception.LeaveRequestNotFoundException;
import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.LeaveRequest;
import com.smartleave.backend.model.LeaveStatus;
import com.smartleave.backend.model.LeaveType;
import com.smartleave.backend.repository.EmployeeRepository;
import com.smartleave.backend.repository.LeaveRequestRepository;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LeaveService {

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;

    public LeaveService(
            EmployeeRepository employeeRepository,
            LeaveRequestRepository leaveRequestRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    @Transactional
    public LeaveResponse applyLeave(ApplyLeaveRequest request) {
        Employee employee = employeeRepository.findByIdForUpdate(request.employeeId())
                .orElseThrow(() -> new EmployeeNotFoundException(request.employeeId()));

        if (request.startDate().isAfter(request.endDate())) {
            throw new InvalidLeaveRequestException("Start date cannot be after end date");
        }

        if (leaveRequestRepository
                .existsByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employee.getId(),
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        request.endDate(),
                        request.startDate()
                )) {
            throw new InvalidLeaveRequestException(
                    "This employee already has a pending or approved leave request "
                            + "that overlaps with these dates"
            );
        }

        int totalDays = (int) ChronoUnit.DAYS.between(
                request.startDate(),
                request.endDate()
        ) + 1;

        int availableBalance = switch (request.leaveType()) {
            case ANNUAL -> employee.getAnnualLeaveBalance();
            case SICK -> employee.getSickLeaveBalance();
            case CASUAL -> employee.getCasualLeaveBalance();
        };

        if (totalDays > availableBalance) {
            throw new InvalidLeaveRequestException(
                    "Not enough " + request.leaveType() + " leave balance"
            );
        }

        LeaveRequest leaveRequest = new LeaveRequest(
                employee,
                request.leaveType(),
                request.startDate(),
                request.endDate(),
                totalDays,
                request.reason(),
                LeaveStatus.PENDING
        );

        LeaveRequest savedRequest = leaveRequestRepository.save(leaveRequest);

        return toResponse(savedRequest);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getAllLeaveRequests() {
        return leaveRequestRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getEmployeeLeaveRequests(Long employeeId) {
        return leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LeaveResponse approveLeave(Long requestId, String managerComment) {
        LeaveRequest leaveRequest = findPendingRequest(requestId, "approved");
        Long employeeId = leaveRequest.getEmployee().getId();
        Employee employee = employeeRepository.findByIdForUpdate(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException(employeeId));

        if (leaveRequestRepository
                .existsByEmployeeIdAndIdNotAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                        employee.getId(),
                        leaveRequest.getId(),
                        List.of(LeaveStatus.PENDING, LeaveStatus.APPROVED),
                        leaveRequest.getEndDate(),
                        leaveRequest.getStartDate()
                )) {
            throw new InvalidLeaveRequestException(
                    "Cannot approve this leave request because another pending or approved "
                            + "leave request overlaps with these dates"
            );
        }

        deductLeaveBalance(employee, leaveRequest);
        leaveRequest.setStatus(LeaveStatus.APPROVED);
        leaveRequest.setManagerComment(managerComment);

        return toResponse(leaveRequestRepository.save(leaveRequest));
    }

    @Transactional
    public LeaveResponse rejectLeave(Long requestId, String managerComment) {
        LeaveRequest leaveRequest = findPendingRequest(requestId, "rejected");
        leaveRequest.setStatus(LeaveStatus.REJECTED);
        leaveRequest.setManagerComment(managerComment);

        return toResponse(leaveRequestRepository.save(leaveRequest));
    }

    private LeaveRequest findPendingRequest(Long requestId, String action) {
        LeaveRequest leaveRequest = leaveRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new LeaveRequestNotFoundException(requestId));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new InvalidLeaveRequestException(
                    "Only pending leave requests can be " + action
            );
        }

        return leaveRequest;
    }

    private void deductLeaveBalance(Employee employee, LeaveRequest leaveRequest) {
        int days = leaveRequest.getTotalDays();
        LeaveType leaveType = leaveRequest.getLeaveType();

        switch (leaveType) {
            case ANNUAL -> {
                if (employee.getAnnualLeaveBalance() < days) {
                    throw insufficientBalance(leaveType);
                }
                employee.setAnnualLeaveBalance(employee.getAnnualLeaveBalance() - days);
            }
            case SICK -> {
                if (employee.getSickLeaveBalance() < days) {
                    throw insufficientBalance(leaveType);
                }
                employee.setSickLeaveBalance(employee.getSickLeaveBalance() - days);
            }
            case CASUAL -> {
                if (employee.getCasualLeaveBalance() < days) {
                    throw insufficientBalance(leaveType);
                }
                employee.setCasualLeaveBalance(employee.getCasualLeaveBalance() - days);
            }
        }
    }

    private InvalidLeaveRequestException insufficientBalance(LeaveType leaveType) {
        return new InvalidLeaveRequestException(
                "Not enough " + leaveType + " leave balance to approve this request"
        );
    }

    private LeaveResponse toResponse(LeaveRequest leaveRequest) {
        Employee employee = leaveRequest.getEmployee();
        return new LeaveResponse(
                leaveRequest.getId(),
                employee.getId(),
                employee.getName(),
                leaveRequest.getLeaveType(),
                leaveRequest.getStartDate(),
                leaveRequest.getEndDate(),
                leaveRequest.getTotalDays(),
                leaveRequest.getReason(),
                leaveRequest.getStatus(),
                leaveRequest.getManagerComment()
        );
    }
}
