package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.UnregisteredVillage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface UnregisteredVillageRepository extends JpaRepository<UnregisteredVillage, Long> {
    List<UnregisteredVillage> findAllByOrderByDetectedAtDesc();
    List<UnregisteredVillage> findByVerificationStatusOrderByDetectedAtDesc(UnregisteredVillage.VerificationStatus status);
}
