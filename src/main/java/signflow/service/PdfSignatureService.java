package com.signflow.service;

import com.signflow.dto.request.SignDocumentRequest;
import com.signflow.dto.response.DocumentResponse;
import com.signflow.entity.User;

/**
 * Stamps a signature image onto a PDF using Apache PDFBox, persists the
 * signed file, records the placed Signature, and marks the document SIGNED.
 */
public interface PdfSignatureService {

    DocumentResponse signDocument(Long documentId, SignDocumentRequest request, User signer);
}
