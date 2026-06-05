package com.leavemanagementsystem.employeeservice.domain.repository;

import com.leavemanagementsystem.employeeservice.domain.entity.EmployeeHierarchy;
import com.leavemanagementsystem.employeeservice.domain.entity.EmployeeHierarchyId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EmployeeHierarchyRepository extends JpaRepository<EmployeeHierarchy, EmployeeHierarchyId> {

    @Query("""
            SELECT h FROM EmployeeHierarchy h
            WHERE h.id.descendantId = :descendantId AND h.depth > 0
            ORDER BY h.depth ASC
            """)
    List<EmployeeHierarchy> findAncestors(@Param("descendantId") UUID descendantId);

    @Query("""
            SELECT h FROM EmployeeHierarchy h
            WHERE h.id.ancestorId = :ancestorId AND h.depth = 1
            """)
    List<EmployeeHierarchy> findDirectDescendants(@Param("ancestorId") UUID ancestorId);

    @Modifying
    @Query("""
            DELETE FROM EmployeeHierarchy h
            WHERE h.id.descendantId = :descendantId AND h.depth > 0
            """)
    void deleteNonSelfByDescendantId(@Param("descendantId") UUID descendantId);

    @Query("""
            SELECT CASE WHEN COUNT(h) > 0 THEN true ELSE false END
            FROM EmployeeHierarchy h
            WHERE h.id.ancestorId = :descendantId AND h.id.descendantId = :ancestorId
            """)
    boolean existsPathFromDescendantToAncestor(
            @Param("descendantId") UUID descendantId,
            @Param("ancestorId") UUID ancestorId
    );

    List<EmployeeHierarchy> findAllByIdDescendantId(UUID descendantId);
}
