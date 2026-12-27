package com.example.savingmoney.dto;

public class TotalSavingsResponse {

    private Long total;

    public TotalSavingsResponse() {
    }

    public TotalSavingsResponse(Long total) {
        this.total = total;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }
}
