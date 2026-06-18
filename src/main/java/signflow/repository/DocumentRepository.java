package com.signflow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.signflow.entity.Document;

/**
 * ================================================================
 *  DocumentRepository – Data Access Layer for documents.
 *
 *  All finders exclude soft-deleted rows (deleted = false) so the
 *  rest of the application never sees logically-deleted documents.
 * ================================================================
 */
@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    /** All non-deleted documents owned by the given user (My Documents). */
    List<Document> findByUploadedBy_IdAndDeletedFalse(Long userId);

    /** All non-deleted documents (admin-wide listing, if needed later). */
    List<Document> findByDeletedFalse();

    /** A single non-deleted document by id. */
    Optional<Document> findByIdAndDeletedFalse(Long id);
}
