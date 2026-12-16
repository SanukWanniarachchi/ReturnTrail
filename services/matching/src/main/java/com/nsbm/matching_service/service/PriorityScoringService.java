package com.nsbm.matching_service.service;

import org.springframework.stereotype.Service;

@Service
public class PriorityScoringService {

    public double calculatePriority(
            double urgencyScore,
            double importanceScore,
            double valueScore,
            double ageScore) {

        return (urgencyScore * 0.30)
                + (importanceScore * 0.30)
                + (valueScore * 0.20)
                + (ageScore * 0.20);
    }
}