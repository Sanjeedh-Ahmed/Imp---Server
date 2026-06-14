package com.example.IMP.module.dto;

import com.example.IMP.enums.IncidentPriority;
import com.example.IMP.enums.IncidentStatus;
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
public class IncidentUpdateRequest {

    private String title;
    private String description;
    private IncidentPriority priority;
    private IncidentStatus status;
    private Long assignedTechnicianId;
}
