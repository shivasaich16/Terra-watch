package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.DispatchAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DispatchAssignmentRepository extends JpaRepository<DispatchAssignment, Long> {
    @EntityGraph(attributePaths = {"incident", "rescueTeam", "assignedBy"})
    List<DispatchAssignment> findAllByOrderByDispatchedAtDesc();

    @EntityGraph(attributePaths = {"incident", "rescueTeam", "assignedBy"})
    List<DispatchAssignment> findByIncidentIdOrderByDispatchedAtDesc(Long incidentId);

    @EntityGraph(attributePaths = {"incident", "rescueTeam", "assignedBy"})
    Optional<DispatchAssignment> findWithDetailsById(Long id);
}
