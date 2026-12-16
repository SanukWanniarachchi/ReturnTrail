package com.nsbm.matching_service.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "matching_results")
public class MatchingResult {

    @Id
    @Column(name = "id", length = 36)
    private String id;

    @Column(name = "lost_report_id", nullable = false, length = 36)
    private String lostReportId;

    @Column(name = "found_report_id", nullable = false, length = 36)
    private String foundReportId;

    @Column(name = "similarity_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal similarityScore;

    @Column(name = "priority_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal priorityScore;

    @Column(name = "category_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal categoryScore;

    @Column(name = "location_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal locationScore;

    @Column(name = "time_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal timeScore;

    @Column(name = "final_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal finalScore;

    @Column(name = "match_level", nullable = false, length = 10)
    private String matchLevel;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public MatchingResult() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLostReportId() {
        return lostReportId;
    }

    public void setLostReportId(String lostReportId) {
        this.lostReportId = lostReportId;
    }

    public String getFoundReportId() {
        return foundReportId;
    }

    public void setFoundReportId(String foundReportId) {
        this.foundReportId = foundReportId;
    }

    public BigDecimal getSimilarityScore() {
        return similarityScore;
    }

    public void setSimilarityScore(BigDecimal similarityScore) {
        this.similarityScore = similarityScore;
    }

    public BigDecimal getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(BigDecimal priorityScore) {
        this.priorityScore = priorityScore;
    }

    public BigDecimal getCategoryScore() {
        return categoryScore;
    }

    public void setCategoryScore(BigDecimal categoryScore) {
        this.categoryScore = categoryScore;
    }

    public BigDecimal getLocationScore() {
        return locationScore;
    }

    public void setLocationScore(BigDecimal locationScore) {
        this.locationScore = locationScore;
    }

    public BigDecimal getTimeScore() {
        return timeScore;
    }

    public void setTimeScore(BigDecimal timeScore) {
        this.timeScore = timeScore;
    }

    public BigDecimal getFinalScore() {
        return finalScore;
    }

    public void setFinalScore(BigDecimal finalScore) {
        this.finalScore = finalScore;
    }

    public String getMatchLevel() {
        return matchLevel;
    }

    public void setMatchLevel(String matchLevel) {
        this.matchLevel = matchLevel;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}