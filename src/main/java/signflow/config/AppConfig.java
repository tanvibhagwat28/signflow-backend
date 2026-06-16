package com.signflow.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * ================================================================
 *  AppConfig – Miscellaneous Application Configuration
 *
 *  Creates application-level beans that don't belong in
 *  SecurityConfig or other specialized config classes:
 *   • File storage directory initialization
 * ================================================================
 */
@Configuration
public class AppConfig {

    @Value("${app.file.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.file.document-dir:./uploads/documents}")
    private String documentDir;

    @Value("${app.file.signature-dir:./uploads/signatures}")
    private String signatureDir;

    @Value("${app.file.signed-dir:./uploads/signed}")
    private String signedDir;

    /**
     * Creates all required upload directories at startup.
     * Returns the base upload path for injection into services.
     */
    @Bean
    public Path fileStorageLocation() throws IOException {
        Path[] directories = {
            Paths.get(uploadDir),
            Paths.get(documentDir),
            Paths.get(signatureDir),
            Paths.get(signedDir)
        };
        for (Path dir : directories) {
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        }
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }
}
