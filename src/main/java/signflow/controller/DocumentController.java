package com.signflow.controller;

import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.request.SendSignRequestRequest;
import com.signflow.dto.request.SignDocumentRequest;
import com.signflow.dto.response.ApiResponse;
import com.signflow.dto.response.DocumentDownloadResponse;
import com.signflow.dto.response.DocumentResponse;
import com.signflow.dto.response.SignRequestResponse;
import com.signflow.entity.User;
import com.signflow.service.DocumentService;
import com.signflow.service.PdfSignatureService;
import com.signflow.service.SignRequestService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  DocumentController – Document REST API
 *
 *  Base URL: /documents   (all endpoints require a valid JWT)
 *
 *  POST   /documents               → upload a PDF
 *  GET    /documents               → list my documents
 *  GET    /documents/{id}          → get one document's metadata
 *  GET    /documents/{id}/download → download the (latest) file
 *  DELETE /documents/{id}          → soft delete
 *  POST   /documents/{id}/sign     → stamp a signature onto the PDF   (Phase 3)
 *  POST   /documents/{id}/send     → send a sign request by email     (Phase 3)
 * ================================================================
 */
@Slf4j
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Document upload, signing and sign-request endpoints")
@SecurityRequirement(name = "bearerAuth")
public class DocumentController {

    private final DocumentService documentService;
    private final PdfSignatureService pdfSignatureService;
    private final SignRequestService signRequestService;

    // ── POST /documents ────────────────────────────────────────
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a PDF document",
            description = "Uploads a PDF (max 20MB). Stores the file on disk and metadata in MySQL.")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Document uploaded"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Not a PDF / empty / too large"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid JWT")
    })
    public ResponseEntity<ApiResponse<DocumentResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "name", required = false) String name,
            @AuthenticationPrincipal User currentUser
    ) {
        log.info("Upload request from userId={}, filename={}", currentUser.getId(), file.getOriginalFilename());
        DocumentResponse response = documentService.uploadDocument(file, name, currentUser);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Document uploaded successfully", response));
    }

    // ── GET /documents ─────────────────────────────────────────
    @GetMapping
    @Operation(summary = "Get my documents", description = "Returns the caller's own non-deleted documents.")
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getMyDocuments(
            @AuthenticationPrincipal User currentUser
    ) {
        List<DocumentResponse> documents = documentService.getMyDocuments(currentUser);
        return ResponseEntity.ok(ApiResponse.success("Documents retrieved successfully", documents));
    }

    // ── GET /documents/{id} ────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Get document by ID", description = "Owner or ADMIN only. 403 otherwise, 404 if not found.")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not owner / not admin"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found")
    })
    public ResponseEntity<ApiResponse<DocumentResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        DocumentResponse document = documentService.getDocumentById(id, currentUser);
        return ResponseEntity.ok(ApiResponse.success("Document retrieved successfully", document));
    }

    // ── GET /documents/{id}/download ───────────────────────────
    @GetMapping("/{id}/download")
    @Operation(summary = "Download document file", description = "Streams the stored PDF. Owner or ADMIN only.")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        DocumentDownloadResponse download = documentService.downloadDocument(id, currentUser);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + download.getFileName() + "\"")
                .body(download.getResource());
    }

    // ── DELETE /documents/{id} ─────────────────────────────────
    @DeleteMapping("/{id}")
    @Operation(summary = "Soft delete a document", description = "Sets deleted=true. The DB row and disk file are kept.")
    public ResponseEntity<ApiResponse<Void>> softDelete(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        documentService.softDeleteDocument(id, currentUser);
        return ResponseEntity.ok(ApiResponse.<Void>success("Document deleted successfully", null));
    }

    // ── POST /documents/{id}/sign ──────────────────────────────
    @PostMapping("/{id}/sign")
    @Operation(summary = "Sign a document",
            description = "Stamps the signer's signature image onto the given page/coordinates, "
                    + "saves the signed PDF, and sets status to SIGNED. "
                    + "Allowed for the owner, an ADMIN, or an invited signer (pending sign request).")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document signed"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error / page out of range"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not authorized to sign"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document or signature image not found")
    })
    public ResponseEntity<ApiResponse<DocumentResponse>> sign(
            @PathVariable Long id,
            @Valid @RequestBody SignDocumentRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        log.info("Sign request for documentId={} by userId={}", id, currentUser.getId());
        DocumentResponse signed = pdfSignatureService.signDocument(id, request, currentUser);
        return ResponseEntity.ok(ApiResponse.success("Document signed successfully", signed));
    }

    // ── POST /documents/{id}/send ──────────────────────────────
    @PostMapping("/{id}/send")
    @Operation(summary = "Send a sign request",
            description = "Creates a tokenised sign request (valid 7 days) and emails the recipient. "
                    + "Owner or ADMIN only.")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Sign request created"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation error"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not owner / not admin"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found")
    })
    public ResponseEntity<ApiResponse<SignRequestResponse>> send(
            @PathVariable Long id,
            @Valid @RequestBody SendSignRequestRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        log.info("Send sign request for documentId={} by userId={}", id, currentUser.getId());
        SignRequestResponse response = signRequestService.sendSignRequest(id, request, currentUser);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Sign request sent successfully", response));
    }
}
