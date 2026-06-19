package com.signflow.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.response.ApiResponse;
import com.signflow.dto.response.SignatureResponse;
import com.signflow.entity.User;
import com.signflow.service.SignatureService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  SignatureController – signature image management.
 *
 *  Base URL: /signatures   (all endpoints require a valid JWT)
 *  (Project convention has no /api prefix — see AuthController /auth
 *   and DocumentController /documents.)
 *
 *  POST /signatures/upload → upload a PNG signature image
 *  GET  /signatures        → list my signature images / placements
 * ================================================================
 */
@Slf4j
@RestController
@RequestMapping("/signatures")
@RequiredArgsConstructor
@Tag(name = "Signatures", description = "Signature image upload and management")
@SecurityRequirement(name = "bearerAuth")
public class SignatureController {

    private final SignatureService signatureService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a PNG signature image",
            description = "Uploads a PNG (max 5MB) stored under uploads/signatures/. "
                    + "Returns the stored signature, including its path."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Signature uploaded"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Not a PNG / empty / too large"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Missing or invalid JWT")
    })
    public ResponseEntity<ApiResponse<SignatureResponse>> upload(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser
    ) {
        log.info("Signature upload from userId={}, filename={}", currentUser.getId(), file.getOriginalFilename());
        SignatureResponse response = signatureService.uploadSignature(file, currentUser);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Signature uploaded successfully", response));
    }

    @GetMapping
    @Operation(summary = "List my signatures", description = "Returns the caller's uploaded images and placed signatures.")
    public ResponseEntity<ApiResponse<List<SignatureResponse>>> getMySignatures(
            @AuthenticationPrincipal User currentUser
    ) {
        List<SignatureResponse> signatures = signatureService.getMySignatures(currentUser);
        return ResponseEntity.ok(
                ApiResponse.success("Signatures retrieved successfully", signatures)
        );
    }
}
