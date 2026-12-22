package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.RegisteredVillage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface RegisteredVillageRepository extends JpaRepository<RegisteredVillage, Long> {
    @Query(value = """
        SELECT *, (6371 * acos(LEAST(1.0,
            cos(radians(:lat)) * cos(radians(latitude)) *
            cos(radians(longitude) - radians(:lng)) +
            sin(radians(:lat)) * sin(radians(latitude))
        ))) AS distance_km
        FROM registered_villages
        ORDER BY distance_km ASC
        LIMIT 1
        """, nativeQuery = true)
    List<RegisteredVillage> findNearestRegistered(@Param("lat") double lat, @Param("lng") double lng);
}
