package com.campusplacement.portal.repository;

import com.campusplacement.portal.entity.Application;
import com.campusplacement.portal.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    Optional<Application> findByStudentIdAndJobId(Long studentId, Long jobId);
    List<Application> findByStudentIdOrderByAppliedAtDesc(Long studentId);
    Page<Application> findByJobId(Long jobId, Pageable pageable);
    long countByStudentId(Long studentId);
    long countByStatus(ApplicationStatus status);
}
