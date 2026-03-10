package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock private UserRepository userRepository;
    @InjectMocks private CustomUserDetailsService service;

    //Returns Spring Security User with ROLE_ADMIN when repository user has role ADMIN
    @Test
    void loadUserByUsername_returnsSpringUser_withRoleAdmin() {
        String email = "admin@example.com";
        User u = new User();
        u.setEmail(email);
        u.setPassword("$2a$10$hashHere");
        u.setRole("ADMIN");

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(u));

        UserDetails details = service.loadUserByUsername(email);

        assertThat(details.getUsername()).isEqualTo(email);
        assertThat(details.getPassword()).isEqualTo("$2a$10$hashHere");

        // assert on the authority strings to avoid generics hiccups
        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ADMIN");

        verify(userRepository, times(1)).findByEmail(email);
    }

    //Returns Spring Security User with ROLE_USER when repository user has role USER
    @Test
    void loadUserByUsername_returnsSpringUser_withRoleUser() {
        String email = "user@example.com";
        User u = new User();
        u.setEmail(email);
        u.setPassword("pwd");
        u.setRole("USER");

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(u));

        UserDetails details = service.loadUserByUsername(email);

        assertThat(details.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    //Throws UsernameNotFoundException with helpful message when user is missing
    @Test
    void loadUserByUsername_throws_whenNotFound() {
        String email = "missing@example.com";
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername(email))
                .isInstanceOf(UsernameNotFoundException.class)
                .hasMessageContaining("User not found");

        verify(userRepository, times(1)).findByEmail(email);
    }
}
