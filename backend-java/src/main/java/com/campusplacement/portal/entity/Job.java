package com.campusplacement.portal.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Job posting created by Admin on behalf of a company.
 */
@Entity
@Table(name = "jobs", indexes = {
        @Index(name = "idx_jobs_status", columnList = "status"),
        @Index(name = "idx_jobs_company", columnList = "companyName")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Job {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 150)
    private String companyName;

    @Column(length = 150)
    private String location;

    /** Full-time / Internship / Contract */
    @Column(length = 40)
    private String jobType;

    /** LPA (Lakhs Per Annum) e.g. "12 LPA" */
    @Column(length = 40)
    private String packageOffered;

    /** Minimum CGPA to be eligible */
    @Column(precision = 4, scale = 2)
    private BigDecimal minCgpa;

    /** Eligible branch(es) as comma-separated string, empty => all */
    @Column(length = 300)
    private String eligibleBranches;

    /** Eligible graduation year */
    private Integer eligibleYear;

    /** Comma-separated required skills */
    @Column(length = 1000)
    private String requiredSkills;

    @Column(length = 4000)
    private String description;

    @Column(length = 2000)
    private String responsibilities;

    private Integer vacancies;

    private LocalDate deadline;

    /** OPEN or CLOSED */
    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = LocalDateTime.now(); }
}
