package com.example.savingmoney.dto;

public class DeleteSavingsResponse {

    private boolean success;
    private String message;
    private Long deletedId;
    private Integer deletedAmount;
    private Long total;

    public DeleteSavingsResponse() {
    }

    public DeleteSavingsResponse(boolean success, String message, Long deletedId, Integer deletedAmount, Long total) {
        this.success = success;
        this.message = message;
        this.deletedId = deletedId;
        this.deletedAmount = deletedAmount;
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

    public Long getDeletedId() {
        return deletedId;
    }

    public void setDeletedId(Long deletedId) {
        this.deletedId = deletedId;
    }

    public Integer getDeletedAmount() {
        return deletedAmount;
    }

    public void setDeletedAmount(Integer deletedAmount) {
        this.deletedAmount = deletedAmount;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}
