package com.baddary.mysales.dto;

import java.time.LocalDate;

public class StockDTO {
    private Long id;
    private Long productId;
    private LocalDate expireDate;
    private double quantitySU;
    private String batch;
    private double priceSU;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public LocalDate getExpireDate() {
        return expireDate;
    }

    public void setExpireDate(LocalDate expire) {
        this.expireDate = expire;
    }

    public double getQuantitySU() {
        return quantitySU;
    }

    public void setQuantitySU(double quantitySU) {
        this.quantitySU = quantitySU;
    }

    public String getBatch() {
        return batch;
    }

    public void setBatch(String batch) {
        this.batch = batch;
    }

    public double getPriceSU() {
        return priceSU;
    }

    public void setPriceSU(double priceSU) {
        this.priceSU = priceSU;
    }
}
