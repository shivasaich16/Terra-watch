package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.DisasterIncident;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DisasterIncidentRepository extends JpaRepository<DisasterIncident, Long> {
    @EntityGraph(attributePaths = {"unregisteredVillage", "reportedBy"})
    List<DisasterIncident> findAllByOrderByReportedAtDesc();

    @EntityGraph(attributePaths = {"unregisteredVillage", "reportedBy"})
    List<DisasterIncident> findByStatusOrderByReportedAtDesc(DisasterIncident.Status status);

    @EntityGraph(attributePaths = {"unregisteredVillage", "reportedBy"})
    Optional<DisasterIncident> findWithDetailsById(Long id);
}
