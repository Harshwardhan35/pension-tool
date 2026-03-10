package com.pension.pension_Tool.security;

import com.pension.pension_Tool.security.jwt.JwtAuthFilter;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.impl.CustomUserDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private CustomUserDetailsService userDetailsService;
    @Mock private FilterChain chain;

    @InjectMocks
    private JwtAuthFilter filter;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    //Sets SecurityContext authentication when a valid Bearer token is provided
    @Test
    void doFilter_setsAuthentication_whenBearerTokenValid() throws ServletException, IOException {
        // given
        String token = "valid.jwt.token";
        String email = "user@example.com";

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse res = new MockHttpServletResponse();

        when(jwtUtil.extractUsername(token)).thenReturn(email);
        when(jwtUtil.validateToken(token)).thenReturn(true);

        User userDetails = new User(email, "pwd",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
        when(userDetailsService.loadUserByUsername(email)).thenReturn(userDetails);

        // when (call public doFilter, not protected doFilterInternal)
        filter.doFilter(req, res, chain);

        // then
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isInstanceOf(UsernamePasswordAuthenticationToken.class);
        assertThat(auth.isAuthenticated()).isTrue();
        assertThat(((User) auth.getPrincipal()).getUsername()).isEqualTo(email);
        assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_USER");

        verify(chain, times(1)).doFilter(eq(req), any(HttpServletResponse.class));
        verify(userDetailsService, times(1)).loadUserByUsername(email);
        verify(jwtUtil, times(1)).extractUsername(token);
        verify(jwtUtil, times(1)).validateToken(token);
    }

    //Leaves SecurityContext empty (no auth) when token is invalid
    @Test
    void doFilter_doesNotAuthenticate_whenTokenInvalid() throws ServletException, IOException {
        String token = "bad.jwt.token";
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse res = new MockHttpServletResponse();

        when(jwtUtil.extractUsername(token)).thenReturn("user@example.com");
        when(jwtUtil.validateToken(token)).thenReturn(false); // invalid

        filter.doFilter(req, res, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userDetailsService, never()).loadUserByUsername(anyString());
        verify(chain, times(1)).doFilter(eq(req), any(HttpServletResponse.class));
    }

    //With no Authorization header, the filter does nothing and context stays empty
    @Test
    void doFilter_noHeader_leavesContextEmpty() throws ServletException, IOException {
        MockHttpServletRequest req = new MockHttpServletRequest(); // no Authorization header
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(jwtUtil, userDetailsService);
        verify(chain, times(1)).doFilter(eq(req), any(HttpServletResponse.class));
    }

    //If an authentication already exists in the context, the filter skips loading user details
    @Test
    void doFilter_whenAuthAlreadyPresent_skipsLoadingUser() throws ServletException, IOException {
        // put an existing auth into the context
        var existing = new UsernamePasswordAuthenticationToken("preauth", null, List.of());
        SecurityContextHolder.getContext().setAuthentication(existing);

        String token = "whatever";
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse res = new MockHttpServletResponse();

        when(jwtUtil.extractUsername(token)).thenReturn("user@example.com");

        filter.doFilter(req, res, chain);

        // unchanged authentication
        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isSameAs(existing);

        // userDetailsService should not be called because auth already present
        verify(userDetailsService, never()).loadUserByUsername(anyString());
        verify(chain, times(1)).doFilter(eq(req), any(HttpServletResponse.class));
    }
}
