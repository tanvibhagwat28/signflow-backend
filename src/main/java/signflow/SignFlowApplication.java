package com.signflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * ================================================================
 *  SignFlow – Digital Document Signature Platform
 *  Main Application Entry Point
 *
 *  @EnableJpaAuditing  → Enables @CreatedDate / @LastModifiedDate
 *                        on all JPA entities via BaseEntity.
 * ================================================================
 */
@SpringBootApplication
@EnableJpaAuditing
public class SignFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(SignFlowApplication.class, args);
    }
}
