package com.goski.api.service;

import com.goski.api.entity.enums.BildirimTuru;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
@Slf4j
public class EmailBildirimService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String username;
    private final String from;
    private final String fromName;

    public EmailBildirimService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${app.mail.enabled:false}") boolean enabled,
            @Value("${spring.mail.username:}") String username,
            @Value("${app.mail.from:${spring.mail.username:}}") String from,
            @Value("${app.mail.from-name:GoSKİ Bildirim}") String fromName
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.username = username;
        this.from = from;
        this.fromName = fromName;
    }

    @Async
    public void epostaGonder(String aliciEmail, String baslik, String mesaj, BildirimTuru tur) {
        gonder(List.of(aliciEmail == null ? "" : aliciEmail), baslik, mesaj, tur);
    }

    @Async
    public void cokluEpostaGonder(List<String> aliciEmailler, String baslik, String mesaj, BildirimTuru tur) {
        gonder(aliciEmailler, baslik, mesaj, tur);
    }

    private void gonder(List<String> aliciEmailler, String baslik, String mesaj, BildirimTuru tur) {
        List<String> alicilar = aliciEmailler == null
                ? List.of()
                : aliciEmailler.stream()
                        .filter(Objects::nonNull)
                        .map(String::trim)
                        .filter(email -> !email.isEmpty())
                        .distinct()
                        .toList();
        if (!enabled || alicilar.isEmpty() || username == null || username.isBlank()) {
            log.debug("E-posta bildirimi gönderilmedi. enabled={}, aliciSayisi={}",
                    enabled, alicilar.size());
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.debug("E-posta bildirimi gönderilmedi; JavaMailSender bulunamadı.");
            return;
        }

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    false,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(from == null || from.isBlank() ? username : from, fromName);
            helper.setTo(alicilar.toArray(String[]::new));
            helper.setSubject(baslik);
            helper.setText(htmlIcerik(mesaj, tur), true);
            mailSender.send(mimeMessage);
        } catch (MailException | MessagingException | UnsupportedEncodingException exception) {
            log.warn("E-posta bildirimi gönderilemedi. aliciSayisi={}, tur={}",
                    alicilar.size(), tur, exception);
        }
    }

    private String htmlIcerik(String mesaj, BildirimTuru tur) {
        String turEtiketi = tur == null ? BildirimTuru.GENEL.name() : tur.name();
        String guvenliMesaj = HtmlUtils.htmlEscape(mesaj == null ? "" : mesaj)
                .replace("\r\n", "\n")
                .replace("\n", "<br>");
        return """
                <!doctype html>
                <html lang="tr">
                <body style="margin:0;padding:24px;background:#f3f6f8;font-family:Arial,sans-serif;color:#263238;">
                  <table role="presentation" style="max-width:600px;width:100%%;margin:0 auto;background:#ffffff;border-radius:8px;border-collapse:collapse;">
                    <tr><td style="padding:24px 28px;background:#00796b;color:#ffffff;border-radius:8px 8px 0 0;">
                      <h1 style="margin:0;font-size:22px;">GoSKİ</h1>
                      <p style="margin:6px 0 0;font-size:13px;">Abone Bildirim Sistemi</p>
                    </td></tr>
                    <tr><td style="padding:24px 28px;">
                      <span style="display:inline-block;padding:6px 10px;background:#e0f2f1;color:#00695c;border-radius:14px;font-size:12px;font-weight:bold;">%s</span>
                      <div style="padding-top:18px;font-size:15px;line-height:1.6;">%s</div>
                    </td></tr>
                    <tr><td style="padding:16px 28px;border-top:1px solid #e8eeee;color:#607d8b;font-size:12px;">
                      Bu e-posta GoSKİ Abone Bildirim Sistemi tarafından otomatik olarak gönderilmiştir.
                    </td></tr>
                  </table>
                </body>
                </html>
                """.formatted(HtmlUtils.htmlEscape(turEtiketi), guvenliMesaj);
    }
}
