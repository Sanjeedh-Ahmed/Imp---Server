package com.example.IMP.auth.security;

import com.example.IMP.user.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * Single source of truth for "who is making this request". Reads the
 * authenticated principal that {@link com.example.IMP.auth.jwt.JwtAuthenticationFilter}
 * placed in the {@code SecurityContext}.
 *
 * <p>This is how ownership (Asset/Incident {@code createdBy}) is derived from
 * the JWT instead of being trusted from the request body.
 */
@Service
public class CurrentUserService {

    /** @return the authenticated user, never null on a secured endpoint. */
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
            || !authentication.isAuthenticated()
            || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new IllegalStateException("No authenticated user found in the security context");
        }
        return principal.getUser();
    }

    public Long getCurrentUserId() {
        return getCurrentUser().getId();
    }
}
