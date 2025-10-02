package com.foudhaili.users.util;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@AllArgsConstructor
@Service
public class EmailService implements EmailSender {
    
    private final JavaMailSender mailSender;

    @Override
    public void sendEmail(String to, String emailBody) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
            
            helper.setText(emailBody, true);
            helper.setTo(to);
            helper.setSubject("Confirm your email");
            helper.setFrom("nolomaudib@gmail.com"); // Use the same email as in configuration
            
            mailSender.send(mimeMessage);
            log.info("Verification email sent successfully to: {}", to);
            
        } catch (MessagingException e) {
            log.error("Failed to send email to: {}. Error: {}", to, e.getMessage());
            // Don't throw exception - just log it so registration can continue
            // You might want to implement a retry mechanism or queue for failed emails
        }
    }
}