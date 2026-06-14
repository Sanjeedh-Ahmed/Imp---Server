package com.example.IMP.module.dto;

import com.example.IMP.module.entity.Asset;
import com.example.IMP.enums.AssetStatus;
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
public class AssetResponse {

    private Long id;
    private String name;
    private String category;
    private String location;
    private String description;
    private Long installationDate;
    private AssetStatus status;
    private UserSummaryResponse creator;
    private Long createdAt;
    private Long updatedAt;

    public static AssetResponse from(Asset asset) {
        return AssetResponse.builder()
            .id(asset.getId())
            .name(asset.getName())
            .category(asset.getCategory())
            .location(asset.getLocation())
            .description(asset.getDescription())
            .installationDate(asset.getInstallationDate())
            .status(asset.getStatus())
            .creator(UserSummaryResponse.from(asset.getCreatedBy()))
            .createdAt(asset.getCreatedAt())
            .updatedAt(asset.getUpdatedAt())
            .build();
    }
}
