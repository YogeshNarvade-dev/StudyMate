package com.studymate.repository;

import com.studymate.model.ResourceReport;
import com.studymate.model.ResourceReportStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResourceReportRepository extends JpaRepository<ResourceReport, Long> {
    List<ResourceReport> findAllByStatusOrderByCreatedAtAsc(ResourceReportStatus status);
    boolean existsByResource_IdAndReportedBy_Id(Long resourceId, Long reportedById);
}
