package com.nsbm.matching_service.repository;

import com.nsbm.matching_service.entity.MatchingResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MatchingResultRepository extends JpaRepository<MatchingResult, String> {

    List<MatchingResult> findAllByOrderByFinalScoreDesc();

    boolean existsByLostReportIdAndFoundReportId(
            String lostReportId,
            String foundReportId
    );

}