package com.example.IMP.module.dto;

import com.example.IMP.enums.IncidentPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentCreateRequest {

    @NotBlank(message = "Title is required")
    private String title;

    private String description;

    @NotNull(message = "Priority is required")
    private IncidentPriority priority;

    @NotNull(message = "Asset ID is required")
    private Long assetId;

    // Ownership (createdBy) is derived from the authenticated user (JWT),
    // never supplied by the client.
}
