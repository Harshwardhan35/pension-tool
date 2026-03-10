package com.pension.pension_Tool.service.impl;

import jakarta.mail.Address;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceImplTest {

    @Mock private JavaMailSender mailSender;
    @Mock private Environment env;

    @InjectMocks
    private EmailServiceImpl emailService;

    private MimeMessage message;

    //Initializes a mock MimeMessage and configures the from-address via spring.mail.username
    @BeforeEach
    void setUp() {
        message = mock(MimeMessage.class);
        when(mailSender.createMimeMessage()).thenReturn(message);
        when(env.getProperty("spring.mail.username")).thenReturn("noreply@pensiontool.com");
    }

    //Calls JavaMailSender#createMimeMessage and #send on a successful send
    @Test
    void sendVerificationEmail_ShouldCallMailSender_onSuccess() {
        emailService.sendVerificationEmail("test@domain.com", "TOKEN123");
        verify(mailSender, times(1)).createMimeMessage();
        verify(mailSender, times(1)).send(any(MimeMessage.class));
    }

    //Sets the expected subject line for the verification email
    @Test
    void sendVerificationEmail_ShouldSetExpectedSubject() throws Exception {
        emailService.sendVerificationEmail("user@demo.com", "ABC123");
        verify(message, times(1)).setSubject("Verify your email - Pension Tool");
    }

    //Uses the from address from Environment (spring.mail.username) and sets it on the message
    @Test
    void sendVerificationEmail_ShouldUseFromAddressFromEnv() throws Exception {
        emailService.sendVerificationEmail("user@demo.com", "ABC123");
        verify(env, times(1)).getProperty("spring.mail.username");
        verify(message, atLeastOnce()).setFrom(any(Address.class));
    }

    //Rethrows a RuntimeException on MessagingException and does not attempt to send
    @Test
    void sendVerificationEmail_ShouldRethrowRuntime_whenMessagingExceptionOccurs() throws Exception {
        doThrow(new MessagingException("boom"))
            .when(message)
            .setFrom(any(Address.class));

        assertThatThrownBy(() ->
            emailService.sendVerificationEmail("test@domain.com", "TOKEN123")
        )
        .isInstanceOf(RuntimeException.class)
        .hasMessageContaining("Failed to send verification email");

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}
