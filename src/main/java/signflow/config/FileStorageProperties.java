package com.signflow.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

/**
 * ================================================================
 *  FileStorageProperties – binds the `file.*` configuration.
 *
 *  file.upload-dir → uploadDir (Spring relaxed binding).
 *  Defaulted to ./signflow-uploads so storage works out of the box.
 * ================================================================
 */
@Component
@ConfigurationProperties(prefix = "file")
@Getter
@Setter
public class FileStorageProperties {

    private String uploadDir = "./signflow-uploads";
}
