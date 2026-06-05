package com.leavemanagementsystem.employeeservice.domain.repository;

import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByUserId(Long userId);

    Optional<Employee> findByEmail(String email);

    boolean existsByUserId(Long userId);

    Page<Employee> findByActiveTrue(Pageable pageable);

    List<Employee> findByManagerIdAndActiveTrue(UUID managerId);
}
