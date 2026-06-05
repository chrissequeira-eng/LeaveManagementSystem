package com.leavemanagementsystem.employeeservice.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(
        name = "employee_hierarchy",
        indexes = {
                @Index(name = "idx_hierarchy_descendant", columnList = "descendant_id"),
                @Index(name = "idx_hierarchy_ancestor", columnList = "ancestor_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class EmployeeHierarchy {

    @EmbeddedId
    private EmployeeHierarchyId id;

    @Column(nullable = false)
    private int depth;

    public EmployeeHierarchy(UUID ancestorId, UUID descendantId, int depth) {
        this.id = new EmployeeHierarchyId(ancestorId, descendantId);
        this.depth = depth;
    }

    public UUID getAncestorId() {
        return id.getAncestorId();
    }

    public UUID getDescendantId() {
        return id.getDescendantId();
    }
}
