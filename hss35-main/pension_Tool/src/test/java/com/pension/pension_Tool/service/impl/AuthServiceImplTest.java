package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.dto.UserDTO;
import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.VerificationTokenRepository;
import com.pension.pension_Tool.security.jwt.JwtUtil;
import com.pension.pension_Tool.service.EmailService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private JwtUtil jwtUtil;
    @Mock private BCryptPasswordEncoder passwordEncoder;
    @Mock private EmailService emailService;
    @Mock private VerificationTokenRepository tokenRepository;

    @InjectMocks
    private AuthServiceImpl authService;

    private UserDTO regDto;
    private User existingUser;

    //Initializes common registration DTO and an existing verified user for reuse
    @BeforeEach
    void setup() {
        regDto = new UserDTO();
        regDto.setFullName("Harsh Sonawane");
        regDto.setEmail("test@example.com");
        regDto.setPassword("plainPass!");
        regDto.setPensionSchemeType("Workplace Pension");
        regDto.setEmployerId("EMP123");
        regDto.setSalary(45000.0);
        regDto.setPersonalPensionRate(0.05);

        existingUser = new User();
        existingUser.setEmail("test@example.com");
        existingUser.setPassword("$2a$10$hash");
        existingUser.setRole("USER");
        existingUser.setEmailVerified(true);
    }

    // --------------------- register(...) ---------------------
    @Nested
    class RegisterTests {

        //Creates a new user, persists token, sends verification email, and returns success message
        @Test
        @DisplayName("register(): creates user, saves token, sends email, returns success message")
        void registerSuccess() {
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
            when(passwordEncoder.encode("plainPass!")).thenReturn("$2a$ENCODED");

            String msg = authService.register(regDto);

            assertThat(msg).contains("Registration successful");
            // password encoded and user saved with correct fields
            ArgumentCaptor<User> userCap = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCap.capture());
            User saved = userCap.getValue();
            assertThat(saved.getEmail()).isEqualTo("test@example.com");
            assertThat(saved.getPassword()).isEqualTo("$2a$ENCODED");
            assertThat(saved.isEmailVerified()).isFalse();
            assertThat(saved.getEmployerId()).isEqualTo("EMP123");

            // token persisted and email sent
            verify(tokenRepository).save(any());
            verify(emailService).sendVerificationEmail(eq("test@example.com"), anyString());
        }

        //Throws 409 CONFLICT when attempting to register an email that already exists
        @Test
        @DisplayName("register(): throws 409 when email already exists")
        void registerEmailExists() {
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(existingUser));

            assertThatThrownBy(() -> authService.register(regDto))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode().value())
                        .isEqualTo(HttpStatus.CONFLICT.value()));

            verifyNoMoreInteractions(passwordEncoder, tokenRepository, emailService);
        }

        //Returns a failure message if sending the verification email throws an exception
        @Test
        @DisplayName("register(): returns failure message when email sending throws")
        void registerEmailSendFails() {
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.empty());
            when(passwordEncoder.encode("plainPass!")).thenReturn("$2a$ENCODED");
            doThrow(new RuntimeException("SMTP down"))
                .when(emailService).sendVerificationEmail(eq("test@example.com"), anyString());

            String msg = authService.register(regDto);

            assertThat(msg).contains("Registration failed");
            verify(userRepository).save(any());
            verify(tokenRepository).save(any());
            verify(emailService).sendVerificationEmail(eq("test@example.com"), anyString());
        }
    }

    // --------------------- login(...) ---------------------
    @Nested
    class LoginTests {

        //Returns a JWT when credentials are correct and user is verified
        @Test
        @DisplayName("login(): success returns JWT for verified user")
        void loginSuccess() {
            User u = new User();
            u.setEmail("test@example.com");
            u.setPassword("$2a$hash");
            u.setRole("USER");
            u.setEmailVerified(true);

            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("secret123", "$2a$hash")).thenReturn(true);
            when(jwtUtil.generateToken("test@example.com")).thenReturn("JWT_TOKEN");

            UserDTO dto = new UserDTO();
            dto.setEmail("test@example.com");
            dto.setPassword("secret123");

            String token = authService.login(dto);

            assertThat(token).isEqualTo("JWT_TOKEN");
        }

        //Returns null when the user cannot be found by email
        @Test
        @DisplayName("login(): returns null when user not found")
        void loginUserNotFound() {
            when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
            UserDTO dto = new UserDTO();
            dto.setEmail("unknown@example.com");
            dto.setPassword("x");

            String token = authService.login(dto);
            assertThat(token).isNull();
            verifyNoInteractions(jwtUtil);
        }

        //Returns null when the password is incorrect
        @Test
        @DisplayName("login(): returns null for wrong password")
        void loginWrongPassword() {
            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(existingUser));
            when(passwordEncoder.matches("WRONG", existingUser.getPassword())).thenReturn(false);

            UserDTO dto = new UserDTO();
            dto.setEmail("test@example.com");
            dto.setPassword("WRONG");

            String token = authService.login(dto);
            assertThat(token).isNull();
            verifyNoInteractions(jwtUtil);
        }

        //Returns null if email is unverified and role is not ADMIN
        @Test
        @DisplayName("login(): returns null when email not verified and role != ADMIN")
        void loginUnverifiedNonAdmin() {
            User u = new User();
            u.setEmail("test@example.com");
            u.setPassword("$2a$hash");
            u.setRole("USER");
            u.setEmailVerified(false);

            when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(u));
            when(passwordEncoder.matches("secret123", "$2a$hash")).thenReturn(true);

            UserDTO dto = new UserDTO();
            dto.setEmail("test@example.com");
            dto.setPassword("secret123");

            String token = authService.login(dto);
            assertThat(token).isNull();
            verifyNoInteractions(jwtUtil);
        }

        //Allows ADMIN to log in even if email is unverified and returns a JWT
        @Test
        @DisplayName("login(): ADMIN can login even if unverified")
        void loginAdminUnverifiedAllowed() {
            User admin = new User();
            admin.setEmail("admin@example.com");
            admin.setPassword("$2a$hash");
            admin.setRole("ADMIN");
            admin.setEmailVerified(false);

            when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
            when(passwordEncoder.matches("adminPass", "$2a$hash")).thenReturn(true);
            when(jwtUtil.generateToken("admin@example.com")).thenReturn("ADMIN_JWT");

            UserDTO dto = new UserDTO();
            dto.setEmail("admin@example.com");
            dto.setPassword("adminPass");

            String token = authService.login(dto);
            assertThat(token).isEqualTo("ADMIN_JWT");
        }
    }

    // --------------------- updateProfile(...) ---------------------
    @Nested
    class UpdateProfileTests {

        //Updates user fields from DTO and persists the changes
        @Test
        @DisplayName("updateProfile(): updates fields and saves user")
        void updateProfileSuccess() {
            User existing = new User();
            existing.setEmail("u@e.com");
            when(userRepository.findByEmail("u@e.com")).thenReturn(Optional.of(existing));

            UserDTO dto = new UserDTO();
            dto.setFullName("New Name");
            dto.setPensionSchemeType("Workplace Pension");
            dto.setEmployerId("EMP777");
            dto.setSalary(60000.0);
            dto.setPersonalPensionRate(0.06);

            String msg = authService.updateProfile("u@e.com", dto);

            assertThat(msg).contains("successfully");
            ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(cap.capture());
            User saved = cap.getValue();
            assertThat(saved.getFullName()).isEqualTo("New Name");
            assertThat(saved.getEmployerId()).isEqualTo("EMP777");
            assertThat(saved.getSalary()).isEqualTo(60000.0);
            assertThat(saved.getPersonalPensionRate()).isEqualTo(0.06);
        }

        //Returns "User not found" and does not save when the email does not exist
        @Test
        @DisplayName("updateProfile(): returns 'User not found' when email not present")
        void updateProfileUserNotFound() {
            when(userRepository.findByEmail("no@user.com")).thenReturn(Optional.empty());

            String msg = authService.updateProfile("no@user.com", new UserDTO());
            assertThat(msg).isEqualTo("User not found");
            verify(userRepository, never()).save(any());
        }
    }
}
