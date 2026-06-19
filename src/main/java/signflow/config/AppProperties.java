package com.signflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/**
 * Binds the `app.*` configuration block.
 *  app.frontend-url            → used to build the sign link in emails
 *  app.mail-from               → From address on outgoing mail
 *  app.sign-request.expiry-days→ how long a sign request stays valid
 */
@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private String frontendUrl = "https://localhost:3000";
    private String mailFrom = "no-reply@signflow.local";
    private SignRequest signRequest = new SignRequest();

    @Getter
    @Setter
    public static class SignRequest {
        private int expiryDays = 7;
    }
}
