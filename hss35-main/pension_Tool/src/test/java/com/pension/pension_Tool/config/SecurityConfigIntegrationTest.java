package com.pension.pension_Tool.config;

import com.pension.pension_Tool.repository.ContributionRequestRepository;
import com.pension.pension_Tool.repository.EmployerRepository;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.StatementService;
import com.pension.pension_Tool.service.impl.CustomUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user; // from spring-security-test
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigIntegrationTest {

    @Autowired MockMvc mvc;

    // Beans required in context
    @MockBean JwtUtil jwtUtil;
    @MockBean CustomUserDetailsService customUserDetailsService;

    // AdminController collaborators
    @MockBean UserRepository userRepository;
    @MockBean StatementService statementService;
    @MockBean ContributionRequestRepository contributionRequestRepository;
    @MockBean EmployerRepository employerRepository;

    //Verifies that public endpoints (auth/login) are accessible without 401/403
    @Test
    void permitAll_endpoints_doNotReturn401or403() throws Exception {
        int res1 = mvc.perform(get("/api/auth/login"))
                .andReturn().getResponse().getStatus();
        int res2 = mvc.perform(get("/index.html"))
                .andReturn().getResponse().getStatus();

        assertThat(res1).isNotIn(401, 403);
        assertThat(res2).isNotIn(401, 403);
    }

    //Ensures admin endpoint is forbidden (403) when accessed without authentication
    @Test
    void admin_withoutAuth_gets403() throws Exception {
        mvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden()); // 403 (anonymous denied)
    }
    //Confirms that an authenticated ADMIN user can access /api/admin/users successfully
    @Test
    void admin_withRoleAdmin_isAllowed() throws Exception {
        when(userRepository.findAll()).thenReturn(Collections.emptyList());

        mvc.perform(get("/api/admin/users").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    //Validates that /api/chat/* requires authentication and returns 403 if missing
    @Test
    void chat_requiresAuth_403WhenMissing() throws Exception {
        mvc.perform(get("/api/chat/anything"))
                .andExpect(status().isForbidden()); // 403 (anonymous denied)
    }

    //Checks that an authenticated USER can access /api/chat/* (not blocked by security, even if handler missing)
    @Test
    void chat_withAuthenticatedUser_isNotBlockedBySecurity() throws Exception {
        mvc.perform(get("/api/chat/anything").with(user("alice").roles("USER")))
                .andExpect(result -> {
                    int code = result.getResponse().getStatus();
                    // may be 404 if no handler, but must not be 401/403
                    assertThat(code).isNotIn(401, 403);
                });
    }

    //Ensures the app is stateless by not issuing a JSESSIONID cookie
    @Test
    void noSessionCookieIssued_stateless() throws Exception {
        mvc.perform(get("/api/auth/login"))
                .andExpect(cookie().doesNotExist("JSESSIONID"));
    }

    //Verifies CORS preflight request allows any origin, methods, and headers
    @Test
    void cors_preflight_allowsAnyOriginAndMethods() throws Exception {
        mvc.perform(options("/api/user/profile")
                        .header(HttpHeaders.ORIGIN, "http://example.com")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Content-Type")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "*"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS,
                        org.hamcrest.Matchers.containsString("GET")));
    }
}
