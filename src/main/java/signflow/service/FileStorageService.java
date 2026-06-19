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
 *  FileStorageService – disk persistence for all SignFlow files.
 *
 *  Layout under file.upload-dir (default ./signflow-uploads):
 *    <root>/<uuid>.pdf              → uploaded PDFs
 *    <root>/<uuid>-signed.pdf       → signed PDFs
 *    <root>/signatures/<uuid>.png   → uploaded signature images
 *
 *  All stored names are server-generated UUIDs and every resolved
 *  path is verified to remain inside <root> (path-traversal guard).
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final String SIGNATURE_SUBDIR = "signatures";

    private final FileStorageProperties properties;

    private Path rootLocation;

    @PostConstruct
    public void init() {
        try {
            this.rootLocation = Paths.get(properties.getUploadDir())
                    .toAbsolutePath()
                    .normalize();
            Files.createDirectories(this.rootLocation);
            Files.createDirectories(this.rootLocation.resolve(SIGNATURE_SUBDIR));
            log.info("File storage initialized at: {}", this.rootLocation);
        } catch (IOException e) {
            throw new FileStorageException("Could not initialize the file storage directory.", e);
        }
    }

    // ── PDF upload (unchanged contract) ────────────────────────
    /**
     * Stores an uploaded PDF under a UUID name. Returns the stored name.
     */
    public String store(MultipartFile file) {
        String storedFileName = UUID.randomUUID() + ".pdf";
        Path destination = resolveInside(storedFileName);
        copy(file, destination);
        log.info("Stored PDF: {} ({} bytes)", storedFileName, file.getSize());
        return storedFileName;
    }

    // ── Signature image upload ─────────────────────────────────
    /**
     * Stores an uploaded PNG signature image under signatures/<uuid>.png.
     * @return relative stored path, e.g. "signatures/ab12...e9.png"
     */
    public String storeSignatureImage(MultipartFile file) {
        String relative = SIGNATURE_SUBDIR + "/" + UUID.randomUUID() + ".png";
        Path destination = resolveInside(relative);
        copy(file, destination);
        log.info("Stored signature image: {} ({} bytes)", relative, file.getSize());
        return relative;
    }

    // ── Signed PDF naming ──────────────────────────────────────
    /**
     * Reserves a new stored name for a signed PDF (does not create the file).
     */
    public String newSignedPdfName() {
        return UUID.randomUUID() + "-signed.pdf";
    }

    // ── Path resolution ────────────────────────────────────────
    /**
     * Resolves a stored (possibly sub-folder) name to an absolute path,
     * guaranteeing the result stays within the storage root.
     */
    public Path resolvePath(String relativeName) {
        return resolveInside(relativeName);
    }

    // ── Download ───────────────────────────────────────────────
    public Resource loadAsResource(String relativeName) {
        try {
            Path filePath = resolveInside(relativeName);
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResourceNotFoundException("File not found on disk: " + relativeName);
        } catch (MalformedURLException e) {
            throw new FileStorageException("Could not read file: " + relativeName, e);
        }
    }

    // ── Physical delete (not used by soft delete) ──────────────
    public void delete(String relativeName) {
        try {
            Files.deleteIfExists(resolveInside(relativeName));
        } catch (IOException e) {
            log.warn("Could not delete file from disk: {}", relativeName, e);
        }
    }

    // ── Internals ──────────────────────────────────────────────
    private Path resolveInside(String relativeName) {
        Path destination = this.rootLocation.resolve(relativeName).normalize();
        if (!destination.startsWith(this.rootLocation)) {
            throw new FileStorageException("Resolved path escapes the storage directory.");
        }
        return destination;
    }

    private void copy(MultipartFile file, Path destination) {
        try {
            Files.createDirectories(destination.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new FileStorageException("Failed to store file on disk.", e);
        }
    }
}
