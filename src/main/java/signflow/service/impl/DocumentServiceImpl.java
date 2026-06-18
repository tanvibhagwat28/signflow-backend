package com.signflow.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.response.DocumentDownloadResponse;
import com.signflow.dto.response.DocumentResponse;
import com.signflow.entity.Document;
import com.signflow.entity.DocumentStatus;
import com.signflow.entity.Role;
import com.signflow.entity.User;
import com.signflow.exception.InvalidFileException;
import com.signflow.exception.ResourceNotFoundException;
import com.signflow.repository.DocumentRepository;
import com.signflow.service.DocumentService;
import com.signflow.service.FileStorageService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 * DocumentServiceImpl – Document Business Logic
 *
 * Upload flow: validate PDF → store on disk → persist metadata. Read flows:
 * load non-deleted doc → enforce owner/admin access. Soft delete: set
 * deleted=true (DB row and disk file remain).
 *
 * Access rule (checkOwnership): ───────────────────────────── A caller may
 * access a document only if they uploaded it OR they have ROLE_ADMIN. Otherwise
 * AccessDeniedException → HTTP 403.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024; // 20 MB
    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository documentRepository;
    private final FileStorageService fileStorageService;

    // ── Upload ─────────────────────────────────────────────────
    @Override
    @Transactional
    public DocumentResponse uploadDocument(MultipartFile file, String name, User currentUser) {
        validatePdf(file);

        String originalFileName = StringUtils.cleanPath(
                file.getOriginalFilename() == null ? "document.pdf" : file.getOriginalFilename());

        String storedFileName = fileStorageService.store(file);

        String displayName = (name != null && !name.isBlank())
                ? name.trim()
                : originalFileName;

        Document document = Document.builder()
                .name(displayName)
                .originalFileName(originalFileName)
                .storedFileName(storedFileName)
                .contentType(PDF_CONTENT_TYPE)
                .size(file.getSize())
                .uploadDate(LocalDateTime.now())
                .uploadedBy(currentUser)
                .status(DocumentStatus.UPLOADED)
                .deleted(false)
                .build();

        Document saved = documentRepository.save(document);
        log.info("Document uploaded: id={}, name='{}', by userId={}",
                saved.getId(), saved.getName(), currentUser.getId());

        return mapToResponse(saved);
    }

    // ── Get My Documents ───────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getMyDocuments(User currentUser) {
        return documentRepository.findByUploadedBy_IdAndDeletedFalse(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ── Get Document By Id ─────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(Long id, User currentUser) {
        Document document = findActiveOrThrow(id);
        checkOwnership(document, currentUser);
        return mapToResponse(document);
    }

    // ── Download Document ──────────────────────────────────────
    @Override
    @Transactional(readOnly = true)
    public DocumentDownloadResponse downloadDocument(Long id, User currentUser) {
        Document document = findActiveOrThrow(id);
        checkOwnership(document, currentUser);

        Resource resource = fileStorageService.loadAsResource(document.getStoredFileName());

        return DocumentDownloadResponse.builder()
                .resource(resource)
                .fileName(document.getOriginalFileName())
                .contentType(document.getContentType())
                .size(document.getSize())
                .build();
    }

    // ── Soft Delete ────────────────────────────────────────────
    @Override
    @Transactional
    public void softDeleteDocument(Long id, User currentUser) {
        Document document = findActiveOrThrow(id);
        checkOwnership(document, currentUser);

        document.setDeleted(true);
        documentRepository.save(document);
        log.info("Document soft-deleted: id={}, by userId={}", id, currentUser.getId());
    }

    // ── Private Helpers ────────────────────────────────────────
    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty. Please select a PDF file.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new InvalidFileException("File size exceeds the maximum allowed limit of 20MB.");
        }

        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();

        boolean contentTypeOk = PDF_CONTENT_TYPE.equalsIgnoreCase(contentType);
        boolean extensionOk = filename != null && filename.toLowerCase().endsWith(".pdf");

        if (!contentTypeOk || !extensionOk) {
            throw new InvalidFileException("Only PDF files are allowed.");
        }
    }

    private Document findActiveOrThrow(Long id) {
        return documentRepository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));
    }

    private void checkOwnership(Document document, User currentUser) {
        boolean isAdmin = currentUser.getRole() == Role.ROLE_ADMIN;
        boolean isOwner = document.getUploadedBy() != null
                && document.getUploadedBy().getId().equals(currentUser.getId());

        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You do not have permission to access this document.");
        }
    }

    private DocumentResponse mapToResponse(Document doc) {
        User owner = doc.getUploadedBy();
        return DocumentResponse.builder()
                .id(doc.getId())
                .name(doc.getName())
                .originalFileName(doc.getOriginalFileName())
                .storedFileName(doc.getStoredFileName())
                .contentType(doc.getContentType())
                .size(doc.getSize())
                .status(doc.getStatus())
                .deleted(doc.isDeleted())
                .uploadDate(doc.getUploadDate())
                .uploadedById(owner != null ? owner.getId() : null)
                .uploadedByName(owner != null ? owner.getFullName() : null)
                .uploadedByEmail(owner != null ? owner.getEmail() : null)
                .createdAt(doc.getCreatedAt())
                .updatedAt(doc.getUpdatedAt())
                .build();
    }
}
