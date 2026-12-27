package com.example.savingmoney.dto;

public class AddSavingsResponse {

    private boolean success;
    private String message;
    private Integer amount;
    private Long total;

    public AddSavingsResponse() {
    }

    public AddSavingsResponse(boolean success, String message, Integer amount, Long total) {
        this.success = success;
        this.message = message;
        this.amount = amount;
        this.total = total;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Integer getAmount() {
        return amount;
    }

    public void setAmount(Integer amount) {
        this.amount = amount;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}
