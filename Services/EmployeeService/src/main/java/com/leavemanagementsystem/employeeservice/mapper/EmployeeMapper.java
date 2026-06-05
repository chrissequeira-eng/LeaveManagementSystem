package com.leavemanagementsystem.employeeservice.mapper;

import com.leavemanagementsystem.employeeservice.domain.entity.Department;
import com.leavemanagementsystem.employeeservice.domain.entity.Employee;
import com.leavemanagementsystem.employeeservice.dto.DepartmentResponse;
import com.leavemanagementsystem.employeeservice.dto.EmployeeRequest;
import com.leavemanagementsystem.employeeservice.dto.EmployeeResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface EmployeeMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "department", ignore = true)
    @Mapping(target = "active", constant = "true")
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Employee toEntity(EmployeeRequest request);

    @Mapping(target = "department", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(EmployeeRequest request, @MappingTarget Employee employee);

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    EmployeeResponse toResponse(Employee employee);

    DepartmentResponse toResponse(Department department);
}
