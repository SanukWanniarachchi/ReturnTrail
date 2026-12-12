package lk.nsbm.lostfound.reports.service;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.mockito.Mockito.*;

class EmailServiceTest {

    @Test
    void shouldSendOtpEmail() {
        JavaMailSender mailSender = mock(JavaMailSender.class);

        EmailService emailService = new EmailService(mailSender);

        emailService.sendOtpEmail("YOUR_TEST_EMAIL@gmail.com", "123456");

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
