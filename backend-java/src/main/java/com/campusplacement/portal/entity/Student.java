package com.campusplacement.portal.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Student profile (linked 1-1 to User via user_id FK).
 * Skills stored as comma-separated string for simplicity (MVP).
 */
@Entity
@Table(name = "students",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "roll_number"),
                @UniqueConstraint(columnNames = "user_id")
        })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Student {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "roll_number", nullable = false, unique = true, length = 40)
    private String rollNumber;

    @Column(length = 20)
    private String mobile;

    @Column(length = 80)
    private String branch;

    @Column(length = 80)
    private String department;

    /** Graduation year e.g. 2026 */
    private Integer year;

    @Column(precision = 4, scale = 2)
    private BigDecimal cgpa;

    /** Comma-separated skills: "Java,Spring Boot,MySQL" */
    @Column(length = 1000)
    private String skills;

    @Column(length = 500)
    private String resumeUrl;

    @Column(length = 500)
    private String profilePictureUrl;

    @Column(length = 2000)
    private String about;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    void onUpdate() { this.updatedAt = LocalDateTime.now(); }
}
