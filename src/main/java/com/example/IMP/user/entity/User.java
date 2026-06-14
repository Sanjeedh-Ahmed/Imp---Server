package com.example.IMP.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

/**
 * Application user. Owns the records (assets, incidents) they create.
 *
 * <p>Future expansion (Phase 3+): this model is intentionally shaped so the
 * following can be added later without restructuring — declare the field,
 * add a column in the migration, expose it in the DTOs:
 * <ul>
 *   <li>role                    — e.g. a {@code Role} enum mapped {@code @Enumerated(STRING)}</li>
 *   <li>password                — hashed credential column, never serialized in a response DTO</li>
 *   <li>accountStatus           — a richer status enum than the boolean {@link #isActive}</li>
 *   <li>lastLoginAt             — epoch-millis {@code Long}, matching the timestamp convention here</li>
 *   <li>notificationPreferences — a {@code @OneToOne} child entity or JSON column</li>
 * </ul>
 * None of these are implemented in this phase.
 */
@Entity
@Table(name = "Users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    @Column(nullable = false, unique = true)
    private String email;

    /**
     * BCrypt hash of the user's password — never the raw password. Nullable so
     * that users created via the admin user-management API (which has no
     * password field) can exist until a password is set; such users cannot log
     * in until they have a hash.
     */
    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @CreatedDate
    @Column(updatable = false)
    private Long createdAt;

    @LastModifiedDate
    private Long updatedAt;
}
