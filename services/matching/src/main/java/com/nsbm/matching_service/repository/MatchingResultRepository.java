package com.nsbm.matching_service.repository;

import com.nsbm.matching_service.entity.MatchingResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MatchingResultRepository extends JpaRepository<MatchingResult, String> {

    List<MatchingResult> findAllByOrderByFinalScoreDesc();

    boolean existsByLostReportIdAndFoundReportId(
            String lostReportId,
            String foundReportId
    );

    Optional<MatchingResult> findByLostReportIdAndFoundReportId(
            String lostReportId,
            String foundReportId
    );

    @Query("""
            SELECT m FROM MatchingResult m
            WHERE (m.lostReportId = :reportId OR m.foundReportId = :reportId)
            AND m.finalScore >= 50
            ORDER BY m.finalScore DESC
            """)
    List<MatchingResult> findVisibleMatchesForReport(
            @Param("reportId") String reportId
    );
}