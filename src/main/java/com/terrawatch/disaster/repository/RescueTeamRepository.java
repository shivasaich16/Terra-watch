package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.RescueTeam;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RescueTeamRepository extends JpaRepository<RescueTeam, Long> {
    List<RescueTeam> findByStatusOrderByCallsignAsc(RescueTeam.Status status);
    List<RescueTeam> findAllByOrderByStatusAscCallsignAsc();
}
