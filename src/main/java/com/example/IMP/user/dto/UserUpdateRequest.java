package com.example.IMP.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Partial update — only non-null fields are applied, matching the
 * Asset/Incident update convention. Email, when present, is re-validated
 * for uniqueness.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserUpdateRequest {

    private String firstName;

    private String lastName;

    @Email(message = "Email must be a valid address")
    private String email;

    @Size(max = 30, message = "Phone number must be at most 30 characters")
    private String phoneNumber;

    private Boolean isActive;
}
