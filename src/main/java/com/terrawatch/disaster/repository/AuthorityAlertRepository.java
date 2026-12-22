package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.AuthorityAlert;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AuthorityAlertRepository extends JpaRepository<AuthorityAlert, Long> {
    @EntityGraph(attributePaths = {"incident", "unregisteredVillage", "acknowledgedBy"})
    List<AuthorityAlert> findTop50ByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"incident", "unregisteredVillage", "acknowledgedBy"})
    List<AuthorityAlert> findByAcknowledgedFalseOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"incident", "unregisteredVillage", "acknowledgedBy"})
    Optional<AuthorityAlert> findWithDetailsById(Long id);

    long countByAcknowledgedFalse();
}
