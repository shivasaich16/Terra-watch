package com.terrawatch.disaster.repository;

import com.terrawatch.disaster.entity.FieldReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface FieldReportRepository extends JpaRepository<FieldReport, Long> {
    List<FieldReport> findAllByOrderByCreatedAtDesc();
}
