package com.signflow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.signflow.entity.RequestStatus;
import com.signflow.entity.SignRequest;

/**
 * Data access for sign requests.
 */
@Repository
public interface SignRequestRepository extends JpaRepository<SignRequest, Long> {

    /** Look up a request by its public token (used by the sign link). */
    Optional<SignRequest> findByToken(String token);

    /** True if the given email has a request in the given status for the document. */
    boolean existsByDocument_IdAndRecipientEmailIgnoreCaseAndStatus(
            Long documentId, String recipientEmail, RequestStatus status);

    /** All requests sent by a user, newest first. */
    List<SignRequest> findBySender_IdOrderByCreatedAtDesc(Long senderId);

    /** All requests for a document. */
    List<SignRequest> findByDocument_Id(Long documentId);
}
