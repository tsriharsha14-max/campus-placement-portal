package com.campusplacement.portal.dto;

import com.campusplacement.portal.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ApplicationStatusUpdateRequest {
    @NotNull private ApplicationStatus status;
    private String note;
}
