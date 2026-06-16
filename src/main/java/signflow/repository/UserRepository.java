package com.signflow.repository;

import com.signflow.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * ================================================================
 *  UserRepository – Data Access Layer
 *
 *  Extends JpaRepository to inherit all standard CRUD operations.
 *  Custom queries are added for auth and profile lookups.
 *
 *  Spring Data JPA generates the implementation at runtime —
 *  no @Impl class needed.
 * ================================================================
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Find a user by email (the primary login identifier).
     * Used by UserDetailsService during authentication.
     *
     * @param email the user's email address
     * @return Optional<User> — empty if not found
     */
    Optional<User> findByEmail(String email);

    /**
     * Check if an email address already exists in the system.
     * Used during registration to prevent duplicate accounts.
     *
     * @param email the email to check
     * @return true if a user with this email exists
     */
    boolean existsByEmail(String email);

    /**
     * Find user by email, loading only non-deleted / enabled accounts.
     * Useful when you want to ensure only active accounts can log in.
     */
    @Query("SELECT u FROM User u WHERE u.email = :email AND u.isEnabled = true")
    Optional<User> findActiveByEmail(String email);
}
