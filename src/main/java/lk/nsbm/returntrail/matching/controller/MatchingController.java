package lk.nsbm.returntrail.matching.controller;

import jakarta.validation.Valid;
import lk.nsbm.returntrail.matching.dto.SimilarityRequest;
import lk.nsbm.returntrail.matching.dto.SimilarityResult;
import lk.nsbm.returntrail.matching.service.MatchingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** The internal service token is enforced by InternalTokenFilter before this controller runs. */
@RestController
@RequestMapping("/api/similarity")
public class MatchingController {
    private final MatchingService service;

    public MatchingController(MatchingService service) { this.service = service; }

    @PostMapping
    public List<SimilarityResult> score(@Valid @RequestBody SimilarityRequest request) {
        return service.score(request);
    }
}
