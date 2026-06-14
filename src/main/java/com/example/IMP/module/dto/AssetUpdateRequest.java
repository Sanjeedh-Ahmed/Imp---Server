package com.example.IMP.module.dto;

import com.example.IMP.enums.AssetStatus;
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
public class AssetUpdateRequest {

    private String name;
    private String category;
    private String location;
    private String description;
    private Long installationDate;
    private AssetStatus status;
}
