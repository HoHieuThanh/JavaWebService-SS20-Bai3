package com.example.bai3ss20.repository;

import com.example.bai3ss20.entity.UserToken;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserTokenRepository extends JpaRepository<UserToken, Long> {

    Optional<UserToken> findByRefreshToken(String refreshToken);

    List<UserToken> findAllByUser_IdAndRevokedFalseAndExpiredFalse(Long userId);

    boolean existsByUser_IdAndRevokedFalseAndExpiredFalse(Long userId);
}
