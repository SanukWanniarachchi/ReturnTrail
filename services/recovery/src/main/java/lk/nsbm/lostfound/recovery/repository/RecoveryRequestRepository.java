package lk.nsbm.lostfound.recovery.repository;

import lk.nsbm.lostfound.recovery.model.RecoveryRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecoveryRequestRepository extends JpaRepository<RecoveryRequest, String> {
    boolean existsByMatchId(String matchId);
    List<RecoveryRequest> findByMatchId(String matchId);
    List<RecoveryRequest> findByLostOwnerId(String lostOwnerId);
    List<RecoveryRequest> findByFoundOwnerId(String foundOwnerId);
}