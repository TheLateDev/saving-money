package com.example.savingmoney.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SavingsEntryResponse {

    private Long id;
    private Integer amount;
    private String bucketLabel;
    private LocalDate savedDate;
    private LocalDateTime createdAt;

    public SavingsEntryResponse() {
    }

    public SavingsEntryResponse(Long id, Integer amount, String bucketLabel, LocalDate savedDate, LocalDateTime createdAt) {
        this.id = id;
        this.amount = amount;
        this.bucketLabel = bucketLabel;
        this.savedDate = savedDate;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public String getBucketLabel() {
        return bucketLabel;
    }

    public void setBucketLabel(String bucketLabel) {
        this.bucketLabel = bucketLabel;
    }

    public LocalDate getSavedDate() {
        return savedDate;
    }

    public void setSavedDate(LocalDate savedDate) {
        this.savedDate = savedDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
