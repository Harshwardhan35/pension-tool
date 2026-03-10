package com.pension.pension_Tool.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pension.pension_Tool.dto.UserDTO;
import com.pension.pension_Tool.entity.ContributionRequest;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.ContributionRequestRepository;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.AuthService;
import com.pension.pension_Tool.service.ContributionService;
import com.pension.pension_Tool.service.VerificationTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthControllerStandaloneTest {

    @InjectMocks private AuthController controller;

    @Mock private AuthService authService;
    @Mock private UserRepository userRepository;
    @Mock private JwtUtil jwtUtil;
    @Mock private ContributionService contributionService;
    @Mock private ContributionRequestRepository contributionRequestRepository;
    @Mock private VerificationTokenService verificationTokenService;

    private MockMvc mvc;
    private final ObjectMapper om = new ObjectMapper();

    private User existingUser;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();

        existingUser = new User();
        existingUser.setId("u1");
        existingUser.setEmail("user@example.com");
        existingUser.setFullName("User One");
        existingUser.setSalary(50000.0);
        existingUser.setPensionSchemeType("Personal Pension");
        existingUser.setPersonalPensionRate(10.0);
        existingUser.setEmailVerified(true);
    }

    

    //Ensures /register returns the message provided by the AuthService
    @Test
    void register_returnsMessageFromService() throws Exception {
        when(authService.register(any(UserDTO.class))).thenReturn("ok!");

        var dto = Map.of("email","new@ex.com","password","p@ss","fullName","New User");

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(content().string("ok!"));
    }

    

    //Verifies login rejects unverified email with 401 and a verification prompt
    @Test
    void login_rejectsWhenEmailNotVerified() throws Exception {
        User unverified = new User();
        unverified.setEmail("u@ex.com");
        unverified.setEmailVerified(false);
        when(userRepository.findByEmail("u@ex.com")).thenReturn(Optional.of(unverified));

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("email","u@ex.com","password","x"))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("verify your email")));
    }

    //Confirms login returns JWT token when authentication succeeds
    @Test
    void login_returnsJwtToken_whenServiceAuthenticates() throws Exception {
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));
        when(authService.login(any(UserDTO.class))).thenReturn("JWT_TOKEN");

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("email",existingUser.getEmail(),"password","x"))))
                .andExpect(status().isOk())
                .andExpect(content().string("JWT_TOKEN"));
    }

    //Ensures login with invalid credentials returns 401 Unauthorized
    @Test
    void login_invalidCredentials_returns401() throws Exception {
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));
        when(authService.login(any(UserDTO.class))).thenReturn(null);

        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("email",existingUser.getEmail(),"password","bad"))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Invalid credentials"));
    }

    // ---------- /verify-email ----------

    //Checks verify-email returns 200 for a valid token and 400 for an invalid/expired token
    @Test
    void verifyEmail_okAndBadRequest() throws Exception {
        when(verificationTokenService.verifyToken("GOOD")).thenReturn(true);
        when(verificationTokenService.verifyToken("BAD")).thenReturn(false);

        mvc.perform(get("/api/auth/verify-email").param("token","GOOD"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("verified")));

        mvc.perform(get("/api/auth/verify-email").param("token","BAD"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Invalid or expired")));
    }

    // ---------- /profile (GET) ----------

    //Ensures profile endpoint returns 400 if Authorization header is missing
    @Test
    void profile_missingHeader_returns400() throws Exception {
        mvc.perform(get("/api/auth/profile"))
                .andExpect(status().isBadRequest()); // 400 because @RequestHeader required=true
    }

    //Confirms profile returns UserDTO details when valid token is provided
    @Test
    void profile_returnsUserDTO_whenFound() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));

        mvc.perform(get("/api/auth/profile").header("Authorization","Bearer tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(existingUser.getEmail()))
                .andExpect(jsonPath("$.fullName").value(existingUser.getFullName()));
    }

    // ---------- /update (PUT) ----------

    //Ensures update endpoint returns 400 when Authorization header is missing
    @Test
    void update_missingHeader_returns400() throws Exception {
        mvc.perform(put("/api/auth/update")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of())))
                .andExpect(status().isBadRequest()); // 400 because header missing
    }

    //Verifies update modifies fields, saves user, and adds salary history when salary changes
    @Test
    void update_updatesFields_saves_salaryHistoryAdded_whenChanged() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));

        var updated = Map.of(
                "fullName","User One Updated",
                "workStartDate","2020-01-01",
                "retirementDate","2060-01-01",
                "pensionSchemeType","Workplace Pension",
                "salary",51000,
                "personalPensionRate",8,
                "employerId","emp123"
        );

        mvc.perform(put("/api/auth/update")
                        .header("Authorization","Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(updated)))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("updated")));

        ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(cap.capture());
        User saved = cap.getValue();

        assertThat(saved.getFullName()).isEqualTo("User One Updated");
        assertThat(saved.getPensionSchemeType()).isEqualTo("Workplace Pension");
        assertThat(saved.getSalary()).isEqualTo(51000.0);
        assertThat(saved.getEmployerId()).isEqualTo("emp123");
        assertThat(saved.getSalaryHistory()).hasSize(1);
        assertThat(saved.getSalaryHistory().get(0).getAmount()).isEqualTo(50000.0);
        assertThat(saved.getSalaryHistory().get(0).getUpdatedAt()).isInstanceOf(Date.class);
    }

    // ---------- /user/request-contribution ----------

    //Ensures contribution request returns 400 when Authorization header is missing
    @Test
    void requestContribution_missingHeader_400() throws Exception {
        mvc.perform(post("/api/auth/user/request-contribution")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of())))
                .andExpect(status().isBadRequest()); // 400 because header missing
    }

    //Validates personal pension request requires a numeric amount (400 for missing/invalid)
    @Test
    void requestContribution_personal_requiresAmount_and_validatesFormat() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));

        // missing amount -> 400
        mvc.perform(post("/api/auth/user/request-contribution")
                        .header("Authorization","Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("schemeType","Personal Pension"))))
                .andExpect(status().isBadRequest());

        // invalid amount -> 400
        mvc.perform(post("/api/auth/user/request-contribution")
                        .header("Authorization","Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("schemeType","Personal Pension","amount","xx"))))
                .andExpect(status().isBadRequest());
    }

    //Checks valid personal pension request calls service with the rounded amount
    @Test
    void requestContribution_personal_valid_callsService_withRoundedAmount() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));
        when(contributionService.requestContribution(eq(existingUser.getEmail()),
                eq("Personal Pension"), any(BigDecimal.class))).thenReturn("OK");

        mvc.perform(post("/api/auth/user/request-contribution")
                        .header("Authorization","Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("schemeType","Personal Pension","amount","123.456"))))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));

        var amt = ArgumentCaptor.forClass(BigDecimal.class);
        verify(contributionService).requestContribution(eq(existingUser.getEmail()),
                eq("Personal Pension"), amt.capture());
        assertThat(amt.getValue()).isEqualByComparingTo(new BigDecimal("123.46"));
    }

    //Ensures workplace pension request sends zero amount to the service
    @Test
    void requestContribution_workplace_sendsZeroAmount() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));
        when(contributionService.requestContribution(eq(existingUser.getEmail()),
                eq("Workplace Pension"), any(BigDecimal.class))).thenReturn("OK");

        mvc.perform(post("/api/auth/user/request-contribution")
                        .header("Authorization","Bearer tok")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(om.writeValueAsString(Map.of("schemeType","Workplace Pension"))))
                .andExpect(status().isOk())
                .andExpect(content().string("OK"));

        var amt = ArgumentCaptor.forClass(BigDecimal.class);
        verify(contributionService).requestContribution(eq(existingUser.getEmail()),
                eq("Workplace Pension"), amt.capture());
        assertThat(amt.getValue()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    // ---------- /user/contribution-status ----------

    //Ensures contribution status returns 400 if Authorization header is missing
    @Test
    void contributionStatus_missingHeader_400() throws Exception {
        mvc.perform(get("/api/auth/user/contribution-status"))
                .andExpect(status().isBadRequest()); // 400 because header missing
    }

    //Confirms contribution status returns 204 No Content if no latest request exists
    @Test
    void contributionStatus_returns204_whenNoLatest() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));
        when(contributionRequestRepository.findFirstByUserEmailOrderByCreatedAtDesc(existingUser.getEmail()))
                .thenReturn(Optional.empty());

        mvc.perform(get("/api/auth/user/contribution-status")
                        .header("Authorization","Bearer tok"))
                .andExpect(status().isNoContent());
    }

    //Verifies contribution status returns the latest request details when available
    @Test
    void contributionStatus_returnsLatestDetails() throws Exception {
        when(jwtUtil.extractUsername("tok")).thenReturn(existingUser.getEmail());
        when(userRepository.findByEmail(existingUser.getEmail())).thenReturn(Optional.of(existingUser));

        ContributionRequest cr = new ContributionRequest();
        cr.setUserEmail(existingUser.getEmail());
        cr.setSchemeType("Personal Pension");
        cr.setAmount(new BigDecimal("150"));
        cr.setStatus("Pending");
        cr.setDeductedAmount(new BigDecimal("0"));
        cr.setCreatedAt(LocalDateTime.now());

        when(contributionRequestRepository.findFirstByUserEmailOrderByCreatedAtDesc(existingUser.getEmail()))
                .thenReturn(Optional.of(cr));

        mvc.perform(get("/api/auth/user/contribution-status")
                        .header("Authorization","Bearer tok"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemeType").value("Personal Pension"))
                .andExpect(jsonPath("$.amount").value(150))
                .andExpect(jsonPath("$.status").value("Pending"))
                .andExpect(jsonPath("$.deductedAmount").value(0));
    }
}
