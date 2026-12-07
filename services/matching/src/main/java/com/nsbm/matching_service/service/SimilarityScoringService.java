package com.nsbm.matching_service.service;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class SimilarityScoringService {

    public double calculateSimilarity(
            String lostItem,
            String foundItem,
            String lostCategory,
            String foundCategory,
            String lostDescription,
            String foundDescription,
            String lostColour,
            String foundColour,
            String lostLocation,
            String foundLocation,
            LocalDate lostDate,
            LocalDate foundDate) {

        double totalScore = 0.0;
        double totalWeight = 0.0;

        // Item Name - 30%
        if (isAvailable(lostItem, foundItem)) {
            totalScore += compareText(lostItem, foundItem) * 30;
            totalWeight += 30;
        }

        // Category - 20%
        if (isAvailable(lostCategory, foundCategory)) {
            totalScore += compareText(lostCategory, foundCategory) * 20;
            totalWeight += 20;
        }

        // Description - 20%
        if (isAvailable(lostDescription, foundDescription)) {
            totalScore += compareText(lostDescription, foundDescription) * 20;
            totalWeight += 20;
        }

        // Colour - 10%
        if (isAvailable(lostColour, foundColour)) {
            totalScore += compareText(lostColour, foundColour) * 10;
            totalWeight += 10;
        }

        // Location - 10%
        if (isAvailable(lostLocation, foundLocation)) {
            totalScore += compareText(lostLocation, foundLocation) * 10;
            totalWeight += 10;
        }

        // Date - 10%
        if (lostDate != null && foundDate != null) {
            totalScore += compareDates(lostDate, foundDate) * 10;
            totalWeight += 10;
        }

        if (totalWeight == 0) {
            return 0.0;
        }

        return totalScore / totalWeight;
    }

    private boolean isAvailable(String first, String second) {
        return first != null && second != null
                && !first.trim().isEmpty()
                && !second.trim().isEmpty();
    }

    private double compareText(String first, String second) {

        first = first.trim().toLowerCase();
        second = second.trim().toLowerCase();

        if (first.equals(second)) {
            return 100.0;
        }

        if (first.contains(second) || second.contains(first)) {
            return 75.0;
        }

        return 0.0;
    }

    private double compareDates(LocalDate lostDate, LocalDate foundDate) {

        long days = Math.abs(
                ChronoUnit.DAYS.between(lostDate, foundDate)
        );

        if (days == 0) {
            return 100.0;
        } else if (days <= 1) {
            return 90.0;
        } else if (days <= 3) {
            return 70.0;
        } else if (days <= 7) {
            return 50.0;
        }

        return 0.0;
    }
}