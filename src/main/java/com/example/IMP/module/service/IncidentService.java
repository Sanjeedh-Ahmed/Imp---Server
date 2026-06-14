package com.example.IMP.module.service;

import com.example.IMP.module.dto.IncidentCreateRequest;
import com.example.IMP.module.dto.IncidentResponse;
import com.example.IMP.module.dto.IncidentUpdateRequest;
import com.example.IMP.auth.security.CurrentUserService;
import com.example.IMP.module.entity.Asset;
import com.example.IMP.module.entity.Incident;
import com.example.IMP.enums.IncidentStatus;
import com.example.IMP.exception.ResourceNotFoundException;
import com.example.IMP.module.repository.AssetRepository;
import com.example.IMP.module.repository.IncidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class IncidentService {

    private final IncidentRepository incidentRepository;
    private final AssetRepository assetRepository;
    private final CurrentUserService currentUserService;

    public IncidentResponse create(IncidentCreateRequest request) {
        Asset asset = assetRepository.findById(request.getAssetId())
            .orElseThrow(() -> ResourceNotFoundException.of("Asset", request.getAssetId()));

        Incident incident = Incident.builder()
            .title(request.getTitle())
            .description(request.getDescription())
            .priority(request.getPriority())
            .status(IncidentStatus.REPORTED)
            .asset(asset)
            // Owner comes from the JWT-authenticated user, not the request.
            .createdBy(currentUserService.getCurrentUser())
            .build();
        return IncidentResponse.from(incidentRepository.save(incident));
    }

    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll() {
        return incidentRepository.findAll().stream()
            .map(IncidentResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public IncidentResponse findById(Long id) {
        return IncidentResponse.from(getIncidentOrThrow(id));
    }

    public IncidentResponse update(Long id, IncidentUpdateRequest request) {
        Incident incident = getIncidentOrThrow(id);
        if (request.getTitle() != null) incident.setTitle(request.getTitle());
        if (request.getDescription() != null) incident.setDescription(request.getDescription());
        if (request.getPriority() != null) incident.setPriority(request.getPriority());
        if (request.getStatus() != null) incident.setStatus(request.getStatus());
        if (request.getAssignedTechnicianId() != null) incident.setAssignedTechnicianId(request.getAssignedTechnicianId());
        return IncidentResponse.from(incident);
    }

    public void delete(Long id) {
        Incident incident = getIncidentOrThrow(id);
        incidentRepository.delete(incident);
    }

    private Incident getIncidentOrThrow(Long id) {
        return incidentRepository.findById(id)
            .orElseThrow(() -> ResourceNotFoundException.of("Incident", id));
    }
}
