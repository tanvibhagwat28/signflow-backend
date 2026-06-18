package com.signflow.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.signflow.config.FileStorageProperties;
import com.signflow.exception.FileStorageException;
import com.signflow.exception.ResourceNotFoundException;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  FileStorageService – Disk persistence for uploaded files.
 *
 *  Responsibilities:
 *  ─────────────────
 *  • init()          → ensure the storage directory exists.
 *  • store(file)     → write bytes under a UUID filename, return it.
 *  • loadAsResource  → load a stored file for download.
 *  • delete          → physical delete (NOT used by soft delete).
 *
 *  Security:
 *  ─────────
 *  Stored filenames are server-generated UUIDs, and every resolved
 *  path is checked to remain inside the root directory, preventing
 *  path-traversal via crafted filenames.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private final FileStorageProperties properties;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        try {
            this.rootLocation = Paths.get(properties.getUploadDir())
                    .toAbsolutePath()
                    .normalize();
            Files.createDirectories(this.rootLocation);
            log.info("File storage initialized at: {}", this.rootLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not initialize the file storage directory.", e);
        }
    }

    /**
     * Stores the uploaded file under a unique UUID-based name.
     *
     * @param file the multipart file (already validated as PDF by the caller)
     * @return the generated stored filename (e.g. "f1c2...e9.pdf")
     */
    public String store(MultipartFile file) {
        String storedFileName = UUID.randomUUID() + ".pdf";
        Path destination = this.rootLocation.resolve(storedFileName).normalize();

        // Path-traversal guard: destination must live directly under root.
        if (!destination.getParent().equals(this.rootLocation)) {
            throw new FileStorageException("Cannot store file outside the storage directory.");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file: {} ({} bytes)", storedFileName, file.getSize());
            return storedFileName;
        } catch (IOException e) {
            throw new FileStorageException("Failed to store file on disk.", e);
        }
    }

    /**
     * Loads a stored file as a Spring Resource for download.
     */
    public Resource loadAsResource(String storedFileName) {
        try {
            Path filePath = this.rootLocation.resolve(storedFileName).normalize();
            Resource resource = new UrlResource(filePath.toUri());

            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("File not found on disk: " + storedFileName);
        } catch (MalformedURLException e) {
            throw new FileStorageException("Could not read file: " + storedFileName, e);
        }
    }

    /**
     * Physically deletes a stored file. Not invoked by soft delete —
     * provided for future hard-delete / cleanup flows.
     */
    public void delete(String storedFileName) {
        try {
            Path filePath = this.rootLocation.resolve(storedFileName).normalize();
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.warn("Could not delete file from disk: {}", storedFileName, e);
        }
    }
}
