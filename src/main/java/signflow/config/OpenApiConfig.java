package com.signflow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * ================================================================
 *  OpenApiConfig – Swagger UI Configuration
 *
 *  Configures SpringDoc OpenAPI to:
 *  1. Show API metadata (title, version, contact)
 *  2. Add a "Bearer Authentication" button in Swagger UI
 *     so you can paste a JWT and test protected endpoints.
 *
 *  Access Swagger UI at: http://localhost:8080/api/swagger-ui.html
 *  Access API docs at:   http://localhost:8080/api/v3/api-docs
 * ================================================================
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    @Bean
    public OpenAPI signFlowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("SignFlow API")
                        .description("Digital Document Signature Platform – REST API Documentation\n\n" +
                                "**How to authenticate:**\n" +
                                "1. Call `POST /api/auth/register` or `POST /api/auth/login`\n" +
                                "2. Copy the `access_token` from the response\n" +
                                "3. Click **Authorize** and paste: `<your-token>` (without 'Bearer ')\n" +
                                "4. All subsequent requests will include the Authorization header")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("SignFlow Team")
                                .email("support@signflow.com"))
                        .license(new License()
                                .name("Private License")))
                // ── JWT Security Scheme ────────────────────────────────
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME_NAME,
                                new SecurityScheme()
                                        .name(SECURITY_SCHEME_NAME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Paste your JWT access token here")));
    }
}
