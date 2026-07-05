package com.campusplacement.portal.repository;

import com.campusplacement.portal.entity.Job;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface JobRepository extends JpaRepository<Job, Long> {

    @Query("SELECT j FROM Job j WHERE " +
            "(:q IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :q, '%')) " +
            "  OR LOWER(j.companyName) LIKE LOWER(CONCAT('%', :q, '%')) " +
            "  OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :q, '%'))) " +
            "AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%'))) " +
            "AND (:jobType IS NULL OR LOWER(j.jobType) = LOWER(:jobType)) " +
            "AND (:status IS NULL OR j.status = :status)")
    Page<Job> search(@Param("q") String q,
                     @Param("location") String location,
                     @Param("jobType") String jobType,
                     @Param("status") String status,
                     Pageable pageable);

    long countByStatus(String status);
}
