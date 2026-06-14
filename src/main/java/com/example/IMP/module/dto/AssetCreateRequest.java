package com.example.IMP.module.dto;

import com.example.IMP.enums.AssetStatus;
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
public class AssetCreateRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String category;

    private String location;

    private String description;

    private Long installationDate;

    @NotNull(message = "Status is required")
    private AssetStatus status;

    // Ownership (createdBy) is derived from the authenticated user (JWT),
    // never supplied by the client.
}
