package com.trosmart.backend.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "Refresh_Token") // <-- SỬA THÀNH CÓ DẤU GẠCH DƯỚI ĐỂ KHỚP VỚI SQL ĐÃ TẠO
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "refresh_token_id") // <-- ĐỊNH NGHĨA RÕ TÊN CỘT KHÓA CHÍNH KHỚP VỚI DB
    private Long id;

    // Lưu token dạng hash SHA-256 để tránh lộ raw token trong DB
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false) // Trường user_id viết thường hoàn toàn khớp
    private User user;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "revoked", nullable = false)
    private boolean revoked = false;

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isValid() {
        return !revoked && !isExpired();
    }
}