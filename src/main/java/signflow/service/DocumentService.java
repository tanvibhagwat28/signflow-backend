package com.signflow.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.signflow.dto.response.DocumentDownloadResponse;
import com.signflow.dto.response.DocumentResponse;
import com.signflow.entity.User;

/**
 * ================================================================
 *  DocumentService – Document business operations.
 *  currentUser is the authenticated principal, used for ownership
 *  and admin-override access control.
 * ================================================================
 */
public interface DocumentService {

    DocumentResponse uploadDocument(MultipartFile file, String name, User currentUser);

    List<DocumentResponse> getMyDocuments(User currentUser);

    DocumentResponse getDocumentById(Long id, User currentUser);

    DocumentDownloadResponse downloadDocument(Long id, User currentUser);

    void softDeleteDocument(Long id, User currentUser);
}
