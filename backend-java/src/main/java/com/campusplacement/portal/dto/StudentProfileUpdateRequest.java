package com.campusplacement.portal.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

/** Student profile update (partial) */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StudentProfileUpdateRequest {
    @Size(max = 120) private String fullName;
    @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$") private String mobile;
    @Size(max = 80) private String branch;
    @Size(max = 80) private String department;
    @Min(2000) @Max(2100) private Integer year;
    @DecimalMin("0.0") @DecimalMax("10.0") private BigDecimal cgpa;
    @Size(max = 1000) private String skills;
    @Size(max = 2000) private String about;
}
