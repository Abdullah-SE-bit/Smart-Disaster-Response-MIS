package com.disasterresponse.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Server-side JWT blacklist for logout invalidation — UC-02.
 * On logout, the token is added here so it cannot be reused
 * even before its natural JWT expiry time.
 * Periodically purge expired tokens to keep this table small.
 */
@Entity
@Table(name = "TokenBlacklist")
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class TokenBlacklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "token_id")
    private Long tokenId;

    @Column(nullable = false, unique = true, length = 512)
    private String token;

    @Column(name = "blacklisted_at")
    private LocalDateTime blacklistedAt;

    @PrePersist
    protected void onCreate() { this.blacklistedAt = LocalDateTime.now(); }
}
