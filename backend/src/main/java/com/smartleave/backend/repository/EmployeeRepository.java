package com.smartleave.backend.repository;

import com.smartleave.backend.model.Employee;
import com.smartleave.backend.model.Role;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Provides database CRUD and lookup operations for Employee entities.
 */
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);

    List<Employee> findByRole(Role role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Employee e where e.id = :employeeId")
    Optional<Employee> findByIdForUpdate(@Param("employeeId") Long employeeId);
}
