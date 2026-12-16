package com.nsbm.matching_service;

import com.nsbm.matching_service.dto.MatchingContextResponse;
import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.repository.MatchingResultRepository;
import com.nsbm.matching_service.service.AiSimilarityClient;
import com.nsbm.matching_service.service.MatchingService;
import com.nsbm.matching_service.service.ReportsClient;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private ReportsClient reportsClient;

    @Mock
    private MatchingResultRepository matchingResultRepository;

    // By default the mock answers with an empty map: "AI unavailable", so the rule score decides.
    @Mock
    private AiSimilarityClient aiSimilarityClient;

    @InjectMocks
    private MatchingService matchingService;

    private MatchingContextResponse createContext(
            String sourceId,
            String sourceType,
            String sourceStatus,
            String sourceOwner,
            String candidateId,
            String candidateType,
            String candidateStatus,
            String candidateOwner,
            String category,
            String location,
            Instant occurredAt
    ) {
        MatchingContextResponse.Entry source =
                new MatchingContextResponse.Entry(
                        sourceId,
                        "Laptop",
                        sourceType,
                        category,
                        location,
                        occurredAt,
                        sourceStatus,
                        sourceOwner
                );

        MatchingContextResponse.Entry candidate =
                new MatchingContextResponse.Entry(
                        candidateId,
                        "Laptop",
                        candidateType,
                        category,
                        location,
                        occurredAt,
                        candidateStatus,
                        candidateOwner
                );

        return new MatchingContextResponse(
                source,
                List.of(candidate)
        );
    }

    @Test
    void shouldSaveMatchWhenScoreIsAtLeast50() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "OPEN", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        when(reportsClient.getMatchingContext("lost-1"))
                .thenReturn(context);

        when(matchingResultRepository
                .findByLostReportIdAndFoundReportId("lost-1", "found-1"))
                .thenReturn(Optional.empty());

        when(matchingResultRepository.save(any(MatchingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<MatchingResult> results =
                matchingService.calculateMatchesForOwner("lost-1", "user-1");

        assertEquals(1, results.size());
        assertEquals(100, results.get(0).getFinalScore().intValue());

        verify(matchingResultRepository).save(any(MatchingResult.class));
    }

    @Test
    void shouldUseAiSimilarityForTheItemPartOfTheScore() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "OPEN", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        when(reportsClient.getMatchingContext("lost-1")).thenReturn(context);
        when(aiSimilarityClient.score(any(), any())).thenReturn(Map.of("found-1", 80.0));
        when(matchingResultRepository
                .findByLostReportIdAndFoundReportId("lost-1", "found-1"))
                .thenReturn(Optional.empty());
        when(matchingResultRepository.save(any(MatchingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<MatchingResult> results =
                matchingService.calculateMatchesForOwner("lost-1", "user-1");

        // AI 80 of 100 is 40 of the 50 item points, plus 30 for the place and 20 for the time
        assertEquals(1, results.size());
        assertEquals(90, results.get(0).getFinalScore().intValue());
    }

    @Test
    void shouldFallBackToTheRuleScoreWhenTheAiServiceIsUnavailable() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "OPEN", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        when(reportsClient.getMatchingContext("lost-1")).thenReturn(context);
        when(aiSimilarityClient.score(any(), any())).thenReturn(Map.of());
        when(matchingResultRepository
                .findByLostReportIdAndFoundReportId("lost-1", "found-1"))
                .thenReturn(Optional.empty());
        when(matchingResultRepository.save(any(MatchingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<MatchingResult> results =
                matchingService.calculateMatchesForOwner("lost-1", "user-1");

        // Same category 50 + same place 30 + times within 24 hours 20
        assertEquals(1, results.size());
        assertEquals(100, results.get(0).getFinalScore().intValue());
    }

    @Test
    void shouldReuseExistingMatchIdWhenPairIsRankedAgain() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "OPEN", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        MatchingResult existingMatch = new MatchingResult();
        existingMatch.setId("existing-match-id");

        when(reportsClient.getMatchingContext("lost-1"))
                .thenReturn(context);

        when(matchingResultRepository
                .findByLostReportIdAndFoundReportId("lost-1", "found-1"))
                .thenReturn(Optional.of(existingMatch));

        when(matchingResultRepository.save(any(MatchingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<MatchingResult> results =
                matchingService.calculateMatchesForOwner("lost-1", "user-1");

        assertEquals(1, results.size());
        assertEquals("existing-match-id", results.get(0).getId());
    }

    @Test
    void shouldRejectRequestFromDifferentOwner() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "OPEN", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        when(reportsClient.getMatchingContext("lost-1"))
                .thenReturn(context);

        assertThrows(
                SecurityException.class,
                () -> matchingService.calculateMatchesForOwner(
                        "lost-1",
                        "different-user"
                )
        );

        verify(matchingResultRepository, never())
                .save(any(MatchingResult.class));
    }

    @Test
    void shouldReturnNoMatchesForReturnedReport() {

        Instant time = Instant.parse("2026-12-15T10:00:00Z");

        MatchingContextResponse context = createContext(
                "lost-1", "LOST", "RETURNED", "user-1",
                "found-1", "FOUND", "OPEN", "user-2",
                "Electronics", "Library", time
        );

        when(reportsClient.getMatchingContext("lost-1"))
                .thenReturn(context);

        List<MatchingResult> results =
                matchingService.calculateMatchesForOwner("lost-1", "user-1");

        assertTrue(results.isEmpty());

        verify(matchingResultRepository, never())
                .save(any(MatchingResult.class));
    }
}