package com.signflow.service.impl;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.signflow.config.AppProperties;
import com.signflow.service.EmailService;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  EmailServiceImpl – HTML email via Spring Mail.
 *
 *  JavaMailSender is injected through an ObjectProvider: if no SMTP
 *  is configured (spring.mail.host unset), the bean is absent and we
 *  log a warning instead of crashing the app at startup. Send failures
 *  are caught so a mail problem never rolls back a sign request.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final AppProperties appProperties;

    @Override
    public void sendSignRequestEmail(String toEmail, String token, String documentName, String senderName) {
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("Mail not configured (spring.mail.host missing). "
                    + "Skipping email to {}. Sign link: {}/sign/{}",
                    toEmail, appProperties.getFrontendUrl(), token);
            return;
        }

        String signLink = appProperties.getFrontendUrl() + "/sign/" + token;
        String safeDoc = documentName == null ? "a document" : documentName;
        String safeSender = senderName == null ? "A SignFlow user" : senderName;

        String html = """
                <div style="font-family:Arial,sans-serif;max-width:560px;margin:auto;
                            border:1px solid #e5e7eb;border-radius:12px;padding:32px">
                  <h2 style="color:#111827;margin-top:0">Document Signature Request</h2>
                  <p style="color:#374151;font-size:15px">
                    %s has invited you to sign <strong>%s</strong>.
                  </p>
                  <p style="color:#374151;font-size:15px">Click the button below to review and sign:</p>
                  <p style="text-align:center;margin:28px 0">
                    <a href="%s"
                       style="background:#2563eb;color:#fff;text-decoration:none;
                              padding:12px 28px;border-radius:8px;font-size:15px;display:inline-block">
                      Sign Document
                    </a>
                  </p>
                  <p style="color:#6b7280;font-size:13px">
                    Or paste this link into your browser:<br>
                    <a href="%s">%s</a>
                  </p>
                  <p style="color:#9ca3af;font-size:12px;margin-top:24px">
                    This link expires in 7 days. If you weren't expecting this, you can ignore this email.
                  </p>
                </div>
                """.formatted(safeSender, safeDoc, signLink, signLink, signLink);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(appProperties.getMailFrom());
            helper.setTo(toEmail);
            helper.setSubject("Document Signature Request");
            helper.setText(html, true);
            mailSender.send(message);
            log.info("Sign-request email sent to {}", toEmail);
        } catch (Exception ex) {
            log.error("Failed to send sign-request email to {}: {}", toEmail, ex.getMessage());
        }
    }
}
