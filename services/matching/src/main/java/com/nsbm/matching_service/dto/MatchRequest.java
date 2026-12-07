package com.nsbm.matching_service.dto;

import java.time.LocalDate;

public class MatchRequest {

    private String lostReportId;
    private String foundReportId;

    private String lostItem;
    private String foundItem;

    private String lostCategory;
    private String foundCategory;

    private String lostDescription;
    private String foundDescription;

    private String lostColour;
    private String foundColour;

    private String lostLocation;
    private String foundLocation;

    private LocalDate lostDate;
    private LocalDate foundDate;

    private double urgencyScore;
    private double importanceScore;
    private double valueScore;
    private double ageScore;

    public MatchRequest() {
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

    public String getLostItem() {
        return lostItem;
    }

    public void setLostItem(String lostItem) {
        this.lostItem = lostItem;
    }

    public String getFoundItem() {
        return foundItem;
    }

    public void setFoundItem(String foundItem) {
        this.foundItem = foundItem;
    }

    public String getLostCategory() {
        return lostCategory;
    }

    public void setLostCategory(String lostCategory) {
        this.lostCategory = lostCategory;
    }

    public String getFoundCategory() {
        return foundCategory;
    }

    public void setFoundCategory(String foundCategory) {
        this.foundCategory = foundCategory;
    }

    public String getLostDescription() {
        return lostDescription;
    }

    public void setLostDescription(String lostDescription) {
        this.lostDescription = lostDescription;
    }

    public String getFoundDescription() {
        return foundDescription;
    }

    public void setFoundDescription(String foundDescription) {
        this.foundDescription = foundDescription;
    }

    public String getLostColour() {
        return lostColour;
    }

    public void setLostColour(String lostColour) {
        this.lostColour = lostColour;
    }

    public String getFoundColour() {
        return foundColour;
    }

    public void setFoundColour(String foundColour) {
        this.foundColour = foundColour;
    }

    public String getLostLocation() {
        return lostLocation;
    }

    public void setLostLocation(String lostLocation) {
        this.lostLocation = lostLocation;
    }

    public String getFoundLocation() {
        return foundLocation;
    }

    public void setFoundLocation(String foundLocation) {
        this.foundLocation = foundLocation;
    }

    public LocalDate getLostDate() {
        return lostDate;
    }

    public void setLostDate(LocalDate lostDate) {
        this.lostDate = lostDate;
    }

    public LocalDate getFoundDate() {
        return foundDate;
    }

    public void setFoundDate(LocalDate foundDate) {
        this.foundDate = foundDate;
    }

    public double getUrgencyScore() {
        return urgencyScore;
    }

    public void setUrgencyScore(double urgencyScore) {
        this.urgencyScore = urgencyScore;
    }

    public double getImportanceScore() {
        return importanceScore;
    }

    public void setImportanceScore(double importanceScore) {
        this.importanceScore = importanceScore;
    }

    public double getValueScore() {
        return valueScore;
    }

    public void setValueScore(double valueScore) {
        this.valueScore = valueScore;
    }

    public double getAgeScore() {
        return ageScore;
    }

    public void setAgeScore(double ageScore) {
        this.ageScore = ageScore;
    }
}