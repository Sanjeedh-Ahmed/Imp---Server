package com.example.IMP.module.dto;

import com.example.IMP.module.entity.Incident;
import com.example.IMP.enums.IncidentPriority;
import com.example.IMP.enums.IncidentStatus;
import com.example.IMP.user.dto.UserSummaryResponse;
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
public class IncidentResponse {

    private Long id;
    private String title;
    private String description;
    private IncidentPriority priority;
    private IncidentStatus status;
    private Long assetId;
    private String assetName;
    private UserSummaryResponse creator;
    private Long assignedTechnicianId;
    private Long createdAt;
    private Long updatedAt;

    public static IncidentResponse from(Incident incident) {
        return IncidentResponse.builder()
            .id(incident.getId())
            .title(incident.getTitle())
            .description(incident.getDescription())
            .priority(incident.getPriority())
            .status(incident.getStatus())
            .assetId(incident.getAsset() != null ? incident.getAsset().getId() : null)
            .assetName(incident.getAsset() != null ? incident.getAsset().getName() : null)
            .creator(UserSummaryResponse.from(incident.getCreatedBy()))
            .assignedTechnicianId(incident.getAssignedTechnicianId())
            .createdAt(incident.getCreatedAt())
            .updatedAt(incident.getUpdatedAt())
            .build();
    }
}
