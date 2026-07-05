package com.campusplacement.portal.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ResetPasswordRequest {
    @NotBlank @Email private String email;
    @NotBlank @Size(min = 6, max = 100) private String newPassword;
}
