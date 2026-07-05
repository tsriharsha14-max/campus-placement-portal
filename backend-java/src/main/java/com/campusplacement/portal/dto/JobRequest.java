package com.campusplacement.portal.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Job create/update payload used by Admin. */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class JobRequest {
    @NotBlank @Size(max = 150) private String title;
    @NotBlank @Size(max = 150) private String companyName;
    @Size(max = 150) private String location;
    @Size(max = 40) private String jobType;
    @Size(max = 40) private String packageOffered;
    @DecimalMin("0.0") @DecimalMax("10.0") private BigDecimal minCgpa;
    @Size(max = 300) private String eligibleBranches;
    @Min(2000) @Max(2100) private Integer eligibleYear;
    @Size(max = 1000) private String requiredSkills;
    @Size(max = 4000) private String description;
    @Size(max = 2000) private String responsibilities;
    @Min(1) private Integer vacancies;
    private LocalDate deadline;
    @Pattern(regexp = "OPEN|CLOSED") private String status;
}
