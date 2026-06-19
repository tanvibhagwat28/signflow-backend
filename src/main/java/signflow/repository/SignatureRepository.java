package com.signflow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.signflow.entity.Signature;

/**
 * Data access for signatures (uploaded image assets and placed signatures).
 */
@Repository
public interface SignatureRepository extends JpaRepository<Signature, Long> {

    /** All placed signatures on a document. */
    List<Signature> findByDocument_Id(Long documentId);

    /** All signatures (assets + placements) belonging to a signer, newest first. */
    List<Signature> findBySigner_IdOrderByCreatedAtDesc(Long signerId);

    /** The signer's most recently uploaded, not-yet-placed signature image. */
    Optional<Signature> findFirstBySigner_IdAndDocumentIsNullOrderByCreatedAtDesc(Long signerId);
}
