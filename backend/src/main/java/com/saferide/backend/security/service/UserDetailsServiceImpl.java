package com.saferide.backend.security.service;

import com.saferide.backend.exception.ResourceNotFoundException;
import com.saferide.backend.model.User;
import com.saferide.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * UserDetailsService implementation for SafeRide.
 *
 * Spring Security calls {@link #loadUserByUsername} during authentication.
 * We load the user from the DB, map our role enum to a GrantedAuthority,
 * and return a UserDetails object so Spring can verify credentials.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Load a user by their email address (used as the "username" in SafeRide).
     *
     * @param email the email entered at login
     * @return UserDetails containing password hash and roles
     * @throws UsernameNotFoundException if no user exists with that email
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        log.debug("Loading user by email: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "No user found with email: " + email));

        // Map our domain role (e.g. RIDER) to Spring's ROLE_RIDER convention
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
        );

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash())
                .authorities(authorities)
                .accountExpired(false)
                .accountLocked(user.isSuspended())      // suspended riders are locked out
                .credentialsExpired(false)
                .disabled(!user.isActive())             // inactive accounts can't log in
                .build();
    }
}