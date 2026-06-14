package com.example.IMP.user.repository;

import com.example.IMP.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    /** Used by login and the JWT filter to resolve a user from their email. */
    Optional<User> findByEmail(String email);

    /** Active (non-soft-deleted) users, paginated and sorted. */
    Page<User> findByIsActiveTrue(Pageable pageable);
}
