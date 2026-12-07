package com.nsbm.matching_service;

import com.nsbm.matching_service.entity.MatchingResult;
import com.nsbm.matching_service.repository.MatchingResultRepository;
import com.nsbm.matching_service.service.MatchingService;
import com.nsbm.matching_service.service.PriorityScoringService;
import com.nsbm.matching_service.service.SimilarityScoringService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchingServiceTest {

    @Mock
    private SimilarityScoringService similarityScoringService;

    @Mock
    private PriorityScoringService priorityScoringService;

    @Mock
    private MatchingResultRepository matchingResultRepository;

    @InjectMocks
    private MatchingService matchingService;

    @Test
    void testCreateMatchSuccessfully() {

        when(matchingResultRepository
                .existsByLostReportIdAndFoundReportId(
                        "LOST001", "FOUND001"))
                .thenReturn(false);

        when(similarityScoringService.calculateSimilarity(
                anyString(), anyString(),
                anyString(), anyString(),
                anyString(), anyString(),
                anyString(), anyString(),
                anyString(), anyString(),
                any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(80.0);

        when(priorityScoringService.calculatePriority(
                anyDouble(), anyDouble(),
                anyDouble(), anyDouble()))
                .thenReturn(70.0);

        when(matchingResultRepository.save(any(MatchingResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MatchingResult result = matchingService.createMatch(
                "LOST001", "FOUND001",
                "Phone", "Phone",
                "Electronics", "Electronics",
                "Black phone", "Black phone",
                "Black", "Black",
                "Library", "Library",
                LocalDate.now(), LocalDate.now(),
                90, 80, 70, 60
        );

        assertNotNull(result);
        assertNotNull(result.getId());

        assertEquals(
                new BigDecimal("80.0"),
                result.getSimilarityScore()
        );

        assertEquals(
                new BigDecimal("70.0"),
                result.getPriorityScore()
        );

        assertEquals(
                new BigDecimal("77.0"),
                result.getFinalScore()
        );

        assertEquals("MEDIUM", result.getMatchLevel());

        verify(matchingResultRepository).save(any(MatchingResult.class));
    }

    @Test
    void testDuplicateMatchRejected() {

        when(matchingResultRepository
                .existsByLostReportIdAndFoundReportId(
                        "LOST001", "FOUND001"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.createMatch(
                        "LOST001", "FOUND001",
                        "Phone", "Phone",
                        "Electronics", "Electronics",
                        "Black phone", "Black phone",
                        "Black", "Black",
                        "Library", "Library",
                        LocalDate.now(), LocalDate.now(),
                        90, 80, 70, 60
                )
        );

        verify(matchingResultRepository, never())
                .save(any(MatchingResult.class));
    }

    @Test
    void testInvalidPriorityScoreRejected() {

        when(matchingResultRepository
                .existsByLostReportIdAndFoundReportId(
                        "LOST001", "FOUND001"))
                .thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.createMatch(
                        "LOST001", "FOUND001",
                        "Phone", "Phone",
                        "Electronics", "Electronics",
                        "Black phone", "Black phone",
                        "Black", "Black",
                        "Library", "Library",
                        LocalDate.now(), LocalDate.now(),
                        101, 80, 70, 60
                )
        );
    }

    @Test
    void testInvalidReportIdRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> matchingService.createMatch(
                        "", "FOUND001",
                        "Phone", "Phone",
                        "Electronics", "Electronics",
                        "Black phone", "Black phone",
                        "Black", "Black",
                        "Library", "Library",
                        LocalDate.now(), LocalDate.now(),
                        90, 80, 70, 60
                )
        );
    }

    @Test
    void testGetRankedMatches() {

        MatchingResult first = new MatchingResult();
        first.setFinalScore(new BigDecimal("95.0"));

        MatchingResult second = new MatchingResult();
        second.setFinalScore(new BigDecimal("80.0"));

        when(matchingResultRepository
                .findAllByOrderByFinalScoreDesc())
                .thenReturn(List.of(first, second));

        List<MatchingResult> results =
                matchingService.getRankedMatches();

        assertEquals(2, results.size());

        assertEquals(
                new BigDecimal("95.0"),
                results.get(0).getFinalScore()
        );

        assertEquals(
                new BigDecimal("80.0"),
                results.get(1).getFinalScore()
        );
    }
}
