package com.signflow.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.signflow.config.AppProperties;
import com.signflow.dto.request.SendSignRequestRequest;
import com.signflow.dto.response.SignRequestResponse;
import com.signflow.entity.AuditAction;
import com.signflow.entity.Document;
import com.signflow.entity.DocumentStatus;
import com.signflow.entity.RequestStatus;
import com.signflow.entity.Role;
import com.signflow.entity.SignRequest;
import com.signflow.entity.User;
import com.signflow.exception.ResourceNotFoundException;
import com.signflow.repository.DocumentRepository;
import com.signflow.repository.SignRequestRepository;
import com.signflow.service.AuditService;
import com.signflow.service.EmailService;
import com.signflow.service.SignRequestService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * ================================================================
 *  SignRequestServiceImpl
 *
 *  send: owner/admin only → create PENDING request with UUID token,
 *  expiring in app.sign-request.expiry-days → set document PENDING →
 *  email the recipient (best-effort) → audit SIGN_REQUEST_SENT.
 * ================================================================
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignRequestServiceImpl implements SignRequestService {

    private final SignRequestRepository signRequestRepository;
    private final DocumentRepository documentRepository;
    private final EmailService emailService;
    private final AuditService auditService;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public SignRequestResponse sendSignRequest(Long documentId, SendSignRequestRequest request, User sender) {
        Document document = documentRepository.findByIdAndDeletedFalse(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        boolean isAdmin = sender.getRole() == Role.ROLE_ADMIN;
        boolean isOwner = document.getUploadedBy() != null
                && document.getUploadedBy().getId().equals(sender.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("You can only send sign requests for your own documents.");
        }

        String token = UUID.randomUUID().toString();
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusDays(appProperties.getSignRequest().getExpiryDays());

        SignRequest signRequest = SignRequest.builder()
                .document(document)
                .sender(sender)
                .recipientEmail(request.getRecipientEmail().toLowerCase().trim())
                .token(token)
                .status(RequestStatus.PENDING)
                .expiresAt(expiresAt)
                .build();

        SignRequest saved = signRequestRepository.save(signRequest);

        // Reflect that the document is awaiting a signature.
        document.setStatus(DocumentStatus.PENDING);
        documentRepository.save(document);

        // Best-effort email (never rolls back the request).
        emailService.sendSignRequestEmail(
                saved.getRecipientEmail(), token, document.getName(), sender.getFullName());

        auditService.record(AuditAction.SIGN_REQUEST_SENT, sender,
                "Sent sign request for document id=" + document.getId()
                        + " to " + saved.getRecipientEmail());

        log.info("Sign request created: id={}, document={}, recipient={}",
                saved.getId(), document.getId(), saved.getRecipientEmail());

        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SignRequestResponse> getMySentRequests(User sender) {
        return signRequestRepository.findBySender_IdOrderByCreatedAtDesc(sender.getId())
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // ── Mapping ────────────────────────────────────────────────
    private SignRequestResponse mapToResponse(SignRequest r) {
        Document doc = r.getDocument();
        User sender = r.getSender();
        return SignRequestResponse.builder()
                .id(r.getId())
                .documentId(doc != null ? doc.getId() : null)
                .documentName(doc != null ? doc.getName() : null)
                .senderId(sender != null ? sender.getId() : null)
                .senderName(sender != null ? sender.getFullName() : null)
                .recipientEmail(r.getRecipientEmail())
                .token(r.getToken())
                .status(r.getStatus())
                .expiresAt(r.getExpiresAt())
                .createdAt(r.getCreatedAt())
                .build();
    }
}
