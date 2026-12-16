package com.nsbm.matching_service.dto;

import java.time.Instant;
import java.util.List;

public record MatchingContextResponse(
        Entry source,
        List<Entry> candidates
) {

    public record Entry(
            String id,
            String itemName,
            String reportType,
            String category,
            String campusLocation,
            Instant occurredAt,
            String status,
            String ownerId,
            String description
    ) {
        /** Entry without a description (older Reports responses and existing tests). */
        public Entry(String id, String itemName, String reportType, String category,
                     String campusLocation, Instant occurredAt, String status, String ownerId) {
            this(id, itemName, reportType, category, campusLocation, occurredAt, status, ownerId, null);
        }
    }
}