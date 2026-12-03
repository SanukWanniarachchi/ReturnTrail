package lk.nsbm.lostfound.reports.repository;

import lk.nsbm.lostfound.reports.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetRepository extends JpaRepository<PasswordResetToken, String> {

    Optional<PasswordResetToken> findTopByUserIdOrderByCreatedAtDesc(String userId);

    Optional<PasswordResetToken> findByResetTokenHash(String resetTokenHash);

    void deleteByUserId(String userId);
}
