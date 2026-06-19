package com.signflow.service.impl;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.signflow.dto.request.SignDocumentRequest;
import com.signflow.dto.response.DocumentResponse;
import com.signflow.entity.AuditAction;
import com.signflow.entity.Document;
import com.signflow.entity.DocumentStatus;
import com.signflow.entity.RequestStatus;
import com.signflow.entity.Role;
import com.signflow.entity.Signature;
import com.signflow.entity.User;
import com.signflow.exception.DocumentSigningException;
import com.signflow.exception.ResourceNotFoundException;
import com.signflow.repository.DocumentRepository;
import com.signflow.repository.SignRequestRepository;
import com.signflow.repository.SignatureRepository;
import com.signflow.service.AuditService;
import com.signflow.service.FileStorageService;
import com.signflow.service.PdfSignatureService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  PdfSignatureServiceImpl – stamps a PNG signature onto a PDF.
 *
 *  Flow:
 *   1. Load non-deleted document; authorize (owner / admin / invited signer).
 *   2. Resolve the signer's signature image (explicit id or latest upload).
 *   3. Open the PDF (PDFBox 3.x Loader), draw the image at (x, y) on the page.
 *   4. Save as a NEW signed file; point the document at it; status = SIGNED.
 *   5. Persist a placed Signature record; write an audit log.
 *
 *  Coordinates: PDF origin is BOTTOM-LEFT, units are points (1/72 inch).
 *  The signature image is scaled to a fixed width preserving aspect ratio.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PdfSignatureServiceImpl implements PdfSignatureService {

    private static final float SIGNATURE_TARGET_WIDTH = 150f; // points

    private final DocumentRepository documentRepository;
    private final SignatureRepository signatureRepository;
    private final SignRequestRepository signRequestRepository;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    @Override
    @Transactional
    public DocumentResponse signDocument(Long documentId, SignDocumentRequest request, User signer) {
        Document document = documentRepository.findByIdAndDeletedFalse(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        authorizeSigner(document, signer);

        Signature signatureImage = resolveSignatureImage(request.getSignatureId(), signer);
        String imageRelativePath = signatureImage.getSignatureImagePath();

        String signedStoredName = fileStorageService.newSignedPdfName();
        stampPdf(document.getStoredFileName(), imageRelativePath, signedStoredName,
                request.getPageNumber(), request.getXCoordinate(), request.getYCoordinate());

        // Repoint the document at the signed file and mark it SIGNED.
        document.setStoredFileName(signedStoredName);
        document.setStatus(DocumentStatus.SIGNED);
        Document savedDoc = documentRepository.save(document);

        // Record the placed signature.
        Signature placed = Signature.builder()
                .document(savedDoc)
                .signer(signer)
                .signatureImagePath(imageRelativePath)
                .pageNumber(request.getPageNumber())
                .xCoordinate(request.getXCoordinate())
                .yCoordinate(request.getYCoordinate())
                .signedAt(LocalDateTime.now())
                .build();
        signatureRepository.save(placed);

        auditService.record(AuditAction.DOCUMENT_SIGNED, signer,
                "Signed document id=" + savedDoc.getId() + " on page " + request.getPageNumber());

        log.info("Document signed: id={}, by userId={}", savedDoc.getId(), signer.getId());
        return mapToResponse(savedDoc);
    }

    // ── Authorization ──────────────────────────────────────────
    private void authorizeSigner(Document document, User signer) {
        boolean isAdmin = signer.getRole() == Role.ROLE_ADMIN;
        boolean isOwner = document.getUploadedBy() != null
                && document.getUploadedBy().getId().equals(signer.getId());
        boolean isInvited = signRequestRepository
                .existsByDocument_IdAndRecipientEmailIgnoreCaseAndStatus(
                        document.getId(), signer.getEmail(), RequestStatus.PENDING);

        if (!isAdmin && !isOwner && !isInvited) {
            throw new AccessDeniedException("You are not authorized to sign this document.");
        }
    }

    private Signature resolveSignatureImage(Long signatureId, User signer) {
        if (signatureId != null) {
            Signature sig = signatureRepository.findById(signatureId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Signature image not found with id: " + signatureId));
            if (sig.getSigner() == null || !sig.getSigner().getId().equals(signer.getId())) {
                throw new AccessDeniedException("That signature image does not belong to you.");
            }
            return sig;
        }
        return signatureRepository
                .findFirstBySigner_IdAndDocumentIsNullOrderByCreatedAtDesc(signer.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No signature image found. Upload one via /signatures/upload first."));
    }

    // ── PDFBox stamping ────────────────────────────────────────
    private void stampPdf(String sourcePdfName, String signatureImageName, String targetPdfName,
                          int pageNumber, float x, float y) {
        Path sourcePdf = fileStorageService.resolvePath(sourcePdfName);
        Path imagePath = fileStorageService.resolvePath(signatureImageName);
        Path targetPdf = fileStorageService.resolvePath(targetPdfName);

        try (PDDocument pdf = Loader.loadPDF(sourcePdf.toFile())) {
            int pageCount = pdf.getNumberOfPages();
            if (pageNumber < 1 || pageNumber > pageCount) {
                throw new DocumentSigningException(
                        "pageNumber " + pageNumber + " is out of range (document has " + pageCount + " pages).");
            }

            PDPage page = pdf.getPage(pageNumber - 1);
            PDImageXObject image = PDImageXObject.createFromFile(imagePath.toString(), pdf);

            float scale = SIGNATURE_TARGET_WIDTH / image.getWidth();
            float drawWidth = image.getWidth() * scale;
            float drawHeight = image.getHeight() * scale;

            try (PDPageContentStream cs =
                         new PDPageContentStream(pdf, page, AppendMode.APPEND, true, true)) {
                cs.drawImage(image, x, y, drawWidth, drawHeight);
            }

            pdf.save(targetPdf.toFile());
        } catch (IOException e) {
            throw new DocumentSigningException("Failed to sign the PDF document.", e);
        }
    }

    // ── Mapping (kept in sync with DocumentServiceImpl) ────────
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
