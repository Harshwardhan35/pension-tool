//EmailServiceImpl handles sending HTML-based email verification messages to users during registration.
package com.pension.pension_Tool.service.impl;
import com.pension.pension_Tool.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    @Autowired
    private JavaMailSender mailSender; //Sends emails using Spring’s mail system

    @Autowired
    private Environment env; //Reads properties (like sender email) from application.properties

    //Sends a verification email to the user with a unique token link
    @Override
    public void sendVerificationEmail(String toEmail, String verificationToken) {
        String subject = "Verify your email - Pension Tool";
        String verificationUrl = "http://localhost:8080/api/auth/verify-email?token=" + verificationToken; //Create verification link using token
        String content = "<p>Hello,</p>"
                + "<p>Thank you for registering with Pension Tool.</p>"
                + "<p>Please click the link below to verify your email:</p>"
                + "<p><a href=\"" + verificationUrl + "\">VERIFY EMAIL</a></p>"
                + "<p>If you did not request this, please ignore this email.</p>";

        try {
            MimeMessage message = mailSender.createMimeMessage(); //Create a new email
            MimeMessageHelper helper = new MimeMessageHelper(message, true); //Helper to write HTML content

            //Set sender address from application properties
            String fromEmail = env.getProperty("spring.mail.username");
            System.out.println("👉 Sending verification email from: " + fromEmail + " to: " + toEmail);

            //Set email fields
            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(content, true); //Enable HTML

            mailSender.send(message);
            System.out.println("✅ Verification email sent successfully to: " + toEmail);
        } catch (MessagingException e) {
            System.err.println("❌ Failed to send email to: " + toEmail);
            e.printStackTrace();
            throw new RuntimeException("Failed to send verification email", e); //Rethrow error
        }
    }
}

