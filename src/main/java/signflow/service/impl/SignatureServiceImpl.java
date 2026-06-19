package com.signflow.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.response.SignatureResponse;
import com.signflow.entity.Signature;
import com.signflow.entity.User;
import com.signflow.exception.InvalidFileException;
import com.signflow.repository.SignatureRepository;
import com.signflow.service.FileStorageService;
import com.signflow.service.SignatureService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  SignatureServiceImpl
 *
 *  Upload: validate PNG ≤ 5MB → store under signatures/ → create a
 *  Signature row with no placement yet (document/coords/signedAt null).
 *  This row is the signer's reusable signature image.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignatureServiceImpl implements SignatureService {

    private static final long MAX_SIGNATURE_SIZE = 5L * 1024 * 1024; // 5 MB
    private static final String PNG_CONTENT_TYPE = "image/png";

    private final SignatureRepository signatureRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public SignatureResponse uploadSignature(MultipartFile file, User currentUser) {
        validatePng(file);

        String storedPath = fileStorageService.storeSignatureImage(file);

        Signature signature = Signature.builder()
                .signer(currentUser)
                .signatureImagePath(storedPath)
                .build();

        Signature saved = signatureRepository.save(signature);
        log.info("Signature image uploaded: id={}, by userId={}", saved.getId(), currentUser.getId());

        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SignatureResponse> getMySignatures(User currentUser) {
        return signatureRepository.findBySigner_IdOrderByCreatedAtDesc(currentUser.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ── Helpers ────────────────────────────────────────────────
    private void validatePng(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Uploaded file is empty. Please select a PNG image.");
        }
        if (file.getSize() > MAX_SIGNATURE_SIZE) {
            throw new InvalidFileException("Signature image exceeds the maximum allowed size of 5MB.");
        }
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        boolean typeOk = PNG_CONTENT_TYPE.equalsIgnoreCase(contentType);
        boolean extOk = filename != null && filename.toLowerCase().endsWith(".png");
        if (!typeOk || !extOk) {
            throw new InvalidFileException("Only PNG signature images are allowed.");
        }
    }

    private SignatureResponse mapToResponse(Signature s) {
        return SignatureResponse.builder()
                .id(s.getId())
                .documentId(s.getDocument() != null ? s.getDocument().getId() : null)
                .signerId(s.getSigner() != null ? s.getSigner().getId() : null)
                .signerName(s.getSigner() != null ? s.getSigner().getFullName() : null)
                .signatureImagePath(s.getSignatureImagePath())
                .pageNumber(s.getPageNumber())
                .xCoordinate(s.getXCoordinate())
                .yCoordinate(s.getYCoordinate())
                .signedAt(s.getSignedAt())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
