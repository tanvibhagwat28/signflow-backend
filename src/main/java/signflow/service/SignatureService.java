package com.signflow.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.response.SignatureResponse;
import com.signflow.entity.User;

/**
 * Signature image management (upload + listing). Placement on a PDF is
 * handled by PdfSignatureService.
 */
public interface SignatureService {

    SignatureResponse uploadSignature(MultipartFile file, User currentUser);

    List<SignatureResponse> getMySignatures(User currentUser);
}
