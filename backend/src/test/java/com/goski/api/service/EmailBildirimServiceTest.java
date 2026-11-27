package com.goski.api.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.goski.api.entity.enums.BildirimTuru;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.util.Properties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

@ExtendWith(MockitoExtension.class)
class EmailBildirimServiceTest {

    @Mock
    private ObjectProvider<JavaMailSender> mailSenderProvider;

    @Mock
    private JavaMailSender mailSender;

    private EmailBildirimService emailBildirimService;

    @BeforeEach
    void setUp() {
        emailBildirimService = new EmailBildirimService(
                mailSenderProvider,
                true,
                "sender@example.com",
                "sender@example.com",
                "GoSKİ Bildirim"
        );
    }

    @Test
    void epostaGonderGonderimEtkinVeAyarlarGecerliykenMailGonderir() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(
                new MimeMessage(Session.getInstance(new Properties()))
        );

        emailBildirimService.epostaGonder(
                "abone@example.com",
                "Fatura bildirimi",
                "Faturanız hazır.",
                BildirimTuru.FATURA
        );

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    void epostaGonderDevreDisiykenMailGondermez() {
        emailBildirimService = new EmailBildirimService(
                mailSenderProvider,
                false,
                "sender@example.com",
                "sender@example.com",
                "GoSKİ Bildirim"
        );

        emailBildirimService.epostaGonder(
                "abone@example.com",
                "Fatura bildirimi",
                "Faturanız hazır.",
                BildirimTuru.FATURA
        );

        verify(mailSenderProvider, never()).getIfAvailable();
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void epostaGonderMailSendExceptionDisariFirlatilmaz() {
        when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        when(mailSender.createMimeMessage()).thenReturn(
                new MimeMessage(Session.getInstance(new Properties()))
        );
        org.mockito.Mockito.doThrow(new MailSendException("SMTP bağlantısı başarısız"))
                .when(mailSender).send(any(MimeMessage.class));

        assertDoesNotThrow(() -> emailBildirimService.epostaGonder(
                "abone@example.com",
                "Fatura bildirimi",
                "Faturanız hazır.",
                BildirimTuru.FATURA
        ));
    }
}
