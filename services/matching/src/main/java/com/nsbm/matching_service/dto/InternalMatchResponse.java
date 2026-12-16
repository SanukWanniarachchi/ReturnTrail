package com.nsbm.matching_service.dto;

public record InternalMatchResponse(
        String id,
        String lostReportId,
        String foundReportId,
        String lostOwnerId,
        String foundOwnerId
) {
}