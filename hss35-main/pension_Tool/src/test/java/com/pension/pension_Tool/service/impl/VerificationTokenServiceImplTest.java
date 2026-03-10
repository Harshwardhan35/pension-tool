package com.pension.pension_Tool.service.impl;

import com.pension.pension_Tool.entity.User;
import com.pension.pension_Tool.entity.VerificationToken;
import com.pension.pension_Tool.repository.UserRepository;
import com.pension.pension_Tool.repository.VerificationTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationTokenServiceImplTest {

    @Mock private VerificationTokenRepository tokenRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private VerificationTokenServiceImpl service;

    private User user;
    private VerificationToken token;

    //Initializes a non-verified user and a (by default) non-expired token
    @BeforeEach
    void setUp() {
        user = new User();
        user.setEmail("verify@demo.com");
        user.setEmailVerified(false);

        token = new VerificationToken();
        token.setToken("ABC123");
        token.setUser(user);
        token.setExpiryDate(LocalDateTime.now().plusMinutes(30));
    }

    //Returns false when token is not found and performs no user changes/deletions
    @Test
    void verifyToken_ReturnsFalse_WhenTokenNotFound() {
        when(tokenRepository.findByToken("MISSING")).thenReturn(Optional.empty());

        boolean ok = service.verifyToken("MISSING");

        assertThat(ok).isFalse();
        verify(tokenRepository, never()).delete(any());
        verifyNoInteractions(userRepository);
    }

    //Deletes expired token, returns false, and leaves user unverified
    @Test
    void verifyToken_DeletesAndReturnsFalse_WhenTokenExpired() {
        token.setExpiryDate(LocalDateTime.now().minusSeconds(1)); // expired
        when(tokenRepository.findByToken("ABC123")).thenReturn(Optional.of(token));

        boolean ok = service.verifyToken("ABC123");

        assertThat(ok).isFalse();
        verify(tokenRepository, times(1)).delete(token);
        verifyNoInteractions(userRepository);
        // user should still be unverified
        assertThat(user.isEmailVerified()).isFalse();
    }

    //Marks user verified, saves user, deletes token, and returns true when token is valid
    @Test
    void verifyToken_MarksUserVerified_SavesAndDeletesToken_WhenValid() {
        when(tokenRepository.findByToken("ABC123")).thenReturn(Optional.of(token));

        boolean ok = service.verifyToken("ABC123");

        assertThat(ok).isTrue();

        // user marked verified and saved
        ArgumentCaptor<User> userCap = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(1)).save(userCap.capture());
        User saved = userCap.getValue();
        assertThat(saved.isEmailVerified()).isTrue();

        // token removed after success
        verify(tokenRepository, times(1)).delete(token);
    }
}
