package com.example.savingmoney.dto;

public class AddSavingsRequest {

    private Integer amount;
    private String bucketLabel;

    public AddSavingsRequest() {
    }

    public AddSavingsRequest(Integer amount, String bucketLabel) {
        this.amount = amount;
        this.bucketLabel = bucketLabel;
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
}
