package com.signflow.entity;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ================================================================ User Entity
 *
 * Implements Spring Security's UserDetails so this entity can be used DIRECTLY
 * as the authentication principal — no adapter class needed. The
 * UserDetailsService simply loads this entity and returns it.
 *
 * Table: users
 *
 * Key Design Decisions: ───────────────────── • id uses IDENTITY strategy
 * (MySQL AUTO_INCREMENT). • email is the unique login identifier (not
 * username). • role is stored as a STRING enum (readable in DB). • isEnabled /
 * isAccountNonLocked support soft-disable flows. • Implements UserDetails to
 * integrate cleanly with Spring Security's AuthenticationManager pipeline.
 * ================================================================
 */
@Entity
@Table(
        name = "users",
        uniqueConstraints = {
            @UniqueConstraint(columnNames = "email", name = "uk_users_email")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ── Personal Info ──────────────────────────────────────────
    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @Column(name = "phone", length = 20)
    private String phone;

    // ── Profile ────────────────────────────────────────────────
    @Column(name = "profile_picture_url")
    private String profilePictureUrl;

    // ── Role (RBAC) ────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.ROLE_USER;

    // ── Account Status ─────────────────────────────────────────
    @Column(name = "is_enabled", nullable = false)
    @Builder.Default
    private boolean isEnabled = true;

    @Column(name = "is_account_non_expired", nullable = false)
    @Builder.Default
    private boolean isAccountNonExpired = true;

    @Column(name = "is_account_non_locked", nullable = false)
    @Builder.Default
    private boolean isAccountNonLocked = true;

    @Column(name = "is_credentials_non_expired", nullable = false)
    @Builder.Default
    private boolean isCredentialsNonExpired = true;

    // ================================================================
    //  UserDetails Contract Implementation
    // ================================================================
    /**
     * Returns a single GrantedAuthority derived from the Role enum. Spring
     * Security's hasRole("USER") strips the "ROLE_" prefix, so ROLE_USER in the
     * DB maps to hasRole("USER") in annotations.
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.name()));
    }

    /**
     * Spring Security uses getUsername() as the principal identifier. We use
     * email as the login identifier.
     */
    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return isAccountNonExpired;
    }

    @Override
    public boolean isAccountNonLocked() {
        return isAccountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return isCredentialsNonExpired;
    }

    @Override
    public boolean isEnabled() {
        return isEnabled;
    }

    // ── Convenience Helpers ────────────────────────────────────
    public String getFullName() {
        return firstName + " " + lastName;
    }
}
