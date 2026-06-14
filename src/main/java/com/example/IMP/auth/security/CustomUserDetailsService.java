package com.example.IMP.auth.security;

import com.example.IMP.user.entity.User;
import com.example.IMP.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security's bridge to our user store. Given a login identifier (email),
 * it loads the {@link User} and wraps it as a {@link UserPrincipal}.
 *
 * <p>The JWT filter calls this to rebuild the principal from the email carried
 * in a validated token.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("No user with email: " + email));
        return new UserPrincipal(user);
    }
}
