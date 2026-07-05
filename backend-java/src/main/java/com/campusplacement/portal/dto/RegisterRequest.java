package com.campusplacement.portal.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import java.math.BigDecimal;

/**
 * Public student registration payload.
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RegisterRequest {

    @NotBlank @Size(max = 120)
    private String fullName;

    @NotBlank @Email @Size(max = 150)
    private String email;

    @NotBlank @Size(min = 6, max = 100)
    private String password;

    @NotBlank @Size(max = 40)
    private String rollNumber;

    @Pattern(regexp = "^[0-9+\\-\\s]{7,20}$", message = "Invalid mobile number")
    private String mobile;

    @Size(max = 80)
    private String branch;

    @Size(max = 80)
    private String department;

    @Min(2000) @Max(2100)
    private Integer year;

    @DecimalMin(value = "0.0") @DecimalMax(value = "10.0")
    private BigDecimal cgpa;
}
