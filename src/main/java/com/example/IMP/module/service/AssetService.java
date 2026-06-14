package com.example.IMP.module.service;

import com.example.IMP.module.dto.AssetCreateRequest;
import com.example.IMP.module.dto.AssetResponse;
import com.example.IMP.module.dto.AssetUpdateRequest;
import com.example.IMP.auth.security.CurrentUserService;
import com.example.IMP.module.entity.Asset;
import com.example.IMP.exception.BusinessRuleException;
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
public class AssetService {

    private final AssetRepository assetRepository;
    private final IncidentRepository incidentRepository;
    private final CurrentUserService currentUserService;

    public AssetResponse create(AssetCreateRequest request) {
        Asset asset = Asset.builder()
            .name(request.getName())
            .category(request.getCategory())
            .location(request.getLocation())
            .description(request.getDescription())
            .installationDate(request.getInstallationDate())
            .status(request.getStatus())
            // Owner comes from the JWT-authenticated user, not the request.
            .createdBy(currentUserService.getCurrentUser())
            .build();
        return AssetResponse.from(assetRepository.save(asset));
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> findAll() {
        return assetRepository.findAll().stream()
            .map(AssetResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public AssetResponse findById(Long id) {
        return AssetResponse.from(getAssetOrThrow(id));
    }

    public AssetResponse update(Long id, AssetUpdateRequest request) {
        Asset asset = getAssetOrThrow(id);
        if (request.getName() != null) asset.setName(request.getName());
        if (request.getCategory() != null) asset.setCategory(request.getCategory());
        if (request.getLocation() != null) asset.setLocation(request.getLocation());
        if (request.getDescription() != null) asset.setDescription(request.getDescription());
        if (request.getInstallationDate() != null) asset.setInstallationDate(request.getInstallationDate());
        if (request.getStatus() != null) asset.setStatus(request.getStatus());
        return AssetResponse.from(asset);
    }

    public void delete(Long id) {
        Asset asset = getAssetOrThrow(id);
        if (incidentRepository.existsByAsset_Id(id)) {
            throw new BusinessRuleException(
                "Cannot delete asset '" + asset.getName() + "': it has linked incidents. Close or reassign them first."
            );
        }
        assetRepository.delete(asset);
    }

    private Asset getAssetOrThrow(Long id) {
        return assetRepository.findById(id)
            .orElseThrow(() -> ResourceNotFoundException.of("Asset", id));
    }
}
