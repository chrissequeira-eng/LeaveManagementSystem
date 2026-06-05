package com.leavemanagementsystem.employeeservice.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class EmployeeHierarchyId implements Serializable {

    @Column(name = "ancestor_id", nullable = false)
    private UUID ancestorId;

    @Column(name = "descendant_id", nullable = false)
    private UUID descendantId;
}
